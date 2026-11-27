package com.example.espalearn.repository

import com.example.espalearn.data.local.*
import com.example.espalearn.data.remote.*
import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.*
import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.util.UUID
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Función: describir la vertical inyectable sin que ViewModels conozcan Retrofit, Room o DataStore. */
interface VerticalRepository {
    suspend fun preferencias(): PreferenciasUsuarioEv3
    suspend fun cargar(): EstadoVertical
    suspend fun preparar(tipo: TipoRecorrido = TipoRecorrido.NORMAL): SesionPreparada
    suspend fun confirmar(preparada: SesionPreparada, resultados: List<ResultadoPalabra>): RecorridoEv3
    suspend fun descartar(recorridoId: String): DescarteRecorrido
    suspend fun solicitarFeedback(recorridoId: String, etapa: Etapa): FraseFeedbackEv3
    suspend fun consultarFeedback(recorridoId: String, etapa: Etapa): FraseFeedbackEv3
    suspend fun aplicarMarco(aplicado: Boolean)
}
data class EstadoVertical(val recorrido: RecorridoEv3?, val progreso: ProgresoEv3, val mapa: MapaRecorridos? = null)
data class SesionPreparada(val recorrido: RecorridoEv3, val etapa: Etapa, val unidades: List<Unidad>)

sealed interface DescarteRecorrido {
    data object AusenciaConfirmada : DescarteRecorrido
    data class SigueDisponible(val recorrido: RecorridoEv3) : DescarteRecorrido
}

/** Función: coordinar avance remoto y contenido local sin crear una segunda autoridad de progreso. */
class VerticalRepositoryReal(
    private val api: RecorridosApi,
    private val cache: CacheContenido,
    private val prefs: PreferenciasEv3,
    private val imagenesDisponibles: Set<String>,
    private val version: String = "prueba-3-v1",
    private val gson: Gson = Gson()
) : VerticalRepository {
    // Identidad/preferencias: la migración no convierte etapas EV2 en palabras completadas EV3.
    override suspend fun preferencias() = operacion { prefs.leer() }
    override suspend fun aplicarMarco(aplicado: Boolean) = operacion { prefs.aplicarMarco(aplicado) }

    override suspend fun cargar(): EstadoVertical = operacion {
        val info = preferencias()
        // Reconciliar la clave exacta antes de leer la instantánea; no enviar un POST por cargar Inicio.
        prefs.inicioConTipo()?.let { consultarInicio(info.aprendizId, it.solicitudId, it.tipo) }
        val mapa = try { api.mapa(info.aprendizId, version).validar() }
        catch (error: HttpException) {
            if (error.code() == 404) throw FalloOperacionEv3("El servidor no ofrece el mapa. Comprueba que el backend esté actualizado.", error)
            throw error
        }
        require(mapa.versionCatalogo == version)
        require((mapa.bloques.mapNotNull { it.asignacion } + listOfNotNull(mapa.repasoActivo))
            .flatMap { it.palabras }.all { it.imagenClave in imagenesDisponibles })
        val recorrido = mapa.activo?.recorrido ?: prefs.leer().ultimoRecorridoId?.let { id ->
            // Consultar un nodo histórico no cambia la referencia del último recorrido.
            mapa.bloques.mapNotNull { it.asignacion?.recorrido }.find { it.recorridoId == id }
                ?: obtenerSiDisponible(info.aprendizId, id, permitirCompletadoHistorico = true)
                    .also { if (it == null) prefs.olvidarSiCoincide(id) }
        }
        // Tras un descarte externo confirmado, el último ID puede ya no existir.
        // Resumen sigue accesible mediante un completado REAL del mapa, sin escribir otra referencia.
        val consultable = recorrido ?: mapa.bloques.lastOrNull {
            it.estado == EstadoBloqueMapa.COMPLETADO
        }?.asignacion?.recorrido
        return@operacion EstadoVertical(consultable, mapa.progreso, mapa)
    }

    // Preparación: recuperar antes de crear; la caché sólo es válida por ID y versión completos.
    override suspend fun preparar(tipo: TipoRecorrido): SesionPreparada = operacion {
        val info = preferencias()
        val pendiente = prefs.inicioConTipo()
        val recorrido = if (pendiente != null) {
            if (pendiente.tipo != tipo) {
                throw FalloOperacionEv3("Hay un inicio pendiente de otro tipo. Actualiza desde Inicio antes de continuar.")
            }
            consultarInicio(info.aprendizId, pendiente.solicitudId, pendiente.tipo) ?: run {
                if (prefs.inicioConTipo() != pendiente) {
                    throw FalloOperacionEv3("La solicitud anterior ya no está pendiente. Actualiza desde Inicio.")
                }
                iniciar(info.aprendizId, pendiente.solicitudId, pendiente.tipo)
            }
        } else {
            leerActivo(info.aprendizId)?.also {
                require(it.versionCatalogo == version)
                // Retomar nunca crea otro recorrido ni cambia el tipo de uno ya activo.
                prefs.recordarRecorrido(it.recorridoId)
            }
                ?: iniciar(info.aprendizId, prefs.solicitudInicio(tipo), tipo)
        }
        if (recorrido.estado != EstadoRecorrido.ACTIVO) {
            throw FalloOperacionEv3("El recorrido de la solicitud ya se completó. Actualiza desde Inicio.")
        }
        require(recorrido.versionCatalogo == version)
        val etapa = requireNotNull(recorrido.etapaPendiente)
        val guardadas = cache.leer(version, recorrido.palabraIds).mapNotNull { entidad ->
            // Corrupción de contenido: reconstruible desde servidor; un fallo SQL no se oculta aquí.
            try {
                val dto = requireNotNull(gson.fromJson(entidad.contenidoJson, CartaDto::class.java))
                val carta = dto.validar()
                if (carta.palabraId != entidad.palabraId || carta.versionCatalogo != entidad.versionCatalogo) null
                else carta.takeIf { it.imagenClave in imagenesDisponibles }
            } catch (_: IllegalArgumentException) { null }
            catch (_: JsonParseException) { null }
        }.associateBy { it.palabraId }
        val contenido = if (recorrido.palabraIds.all { guardadas[it]?.versionCatalogo == version }) {
            recorrido.palabraIds.map { guardadas.getValue(it) }
        } else {
            val respuesta = api.catalogo(version)
            require(respuesta.versionCatalogo == version)
            val dtos = requireNotNull(respuesta.palabras)
            val cartas = dtos.map { it.validar() }
            require(cartas.all { it.versionCatalogo == version })
            require(cartas.map { it.palabraId }.distinct().size == cartas.size)
            val porId = cartas.associateBy { it.palabraId }
            // Una caché parcial no autoriza cambiar las instantáneas válidas del mismo recorrido.
            val seleccion = recorrido.palabraIds.map { guardadas[it] ?: requireNotNull(porId[it]) }
            require(seleccion.all { it.imagenClave in imagenesDisponibles })
            cache.guardar(seleccion.map { ContenidoEntity(it.palabraId, version, gson.toJson(it)) })
            seleccion
        }
        return@operacion SesionPreparada(recorrido, etapa, contenido.map { carta ->
            Unidad(carta.palabraId, TemaUnidad.ALIMENTOS, carta.textoEspanol, carta.apoyoTurco,
                carta.imagenClave, carta.opciones.map { OpcionUnidad(it.id, it.textoEspanol) },
                carta.respuestaEsperadaId, carta.explicacion)
        })
    }

    private suspend fun iniciar(aprendiz: String, solicitud: String, tipo: TipoRecorrido): RecorridoEv3 {
        val recorrido = try { api.crear(aprendiz, InicioDto(solicitud, tipo.name, version)).validar() }
        catch (error: Exception) {
            if (error is HttpException && error.code() == 409 && codigoRemoto(error) == "SOLICITUD_DESCARTADA") {
                prefs.resolverInicio(solicitud, null)
                throw FalloOperacionEv3("Ese inicio fue descartado. Actualiza desde Inicio antes de comenzar otro.")
            }
            if (!resultadoIncierto(error)) throw error
            return verificarResultado("inicio") { consultarInicio(aprendiz, solicitud, tipo) }
        }
        require(recorrido.versionCatalogo == version && recorrido.tipo == tipo)
        prefs.resolverInicio(solicitud, recorrido.recorridoId)
        return recorrido
    }

    private suspend fun consultarInicio(aprendiz: String, solicitud: String, tipo: TipoRecorrido): RecorridoEv3? {
        val registro = try { api.consultarInicio(aprendiz, solicitud).validar() }
        catch (error: HttpException) {
            val codigo = codigoRemoto(error)
            if (error.code() == 404 && codigo == "INICIO_NO_REGISTRADO") return null
            if (error.code() == 409 && codigo == "SOLICITUD_DESCARTADA") {
                prefs.resolverInicio(solicitud, null)
                return null
            }
            throw error
        }
        require(registro.versionCatalogo == version && registro.tipo == tipo)
        prefs.resolverInicio(solicitud, registro.recorridoId)
        return registro
    }

    private suspend fun <T : Any> verificarResultado(operacion: String, consultar: suspend () -> T?): T {
        val verificado = try { consultar() }
        catch (error: CancellationException) { throw error }
        catch (error: FalloOperacionEv3) { throw error }
        catch (error: Exception) {
            throw FalloOperacionEv3("No se pudo verificar el $operacion. Puedes reintentar la misma solicitud.", error)
        }
        return verificado ?: throw FalloOperacionEv3("El $operacion aún no está confirmado. Puedes reintentar la misma solicitud.")
    }

    private fun resultadoIncierto(error: Exception): Boolean = error is IOException || error is JsonParseException ||
        (error is HttpException && (error.code() == 408 || error.code() >= 500))

    // Confirmación: identidad fija por recorrido/etapa; sólo devolver éxito tras respuesta validada.
    override suspend fun confirmar(preparada: SesionPreparada, resultados: List<ResultadoPalabra>): RecorridoEv3 = operacion {
        val info = preferencias()
        val recorrido = preparada.recorrido
        val solicitud = UUID.nameUUIDFromBytes("${info.aprendizId}/${recorrido.recorridoId}/${preparada.etapa.id}".toByteArray(Charsets.UTF_8)).toString()
        val cierre = CierreEtapaEv3(solicitud, version, preparada.etapa, resultados)
        require(resultados.map { it.palabraId } == recorrido.palabraIds)
        val cuerpo = CierreDto(cierre.solicitudId, cierre.versionCatalogo, cierre.etapa.id, cierre.resultados)
        val confirmado = try { api.cerrar(info.aprendizId, recorrido.recorridoId, preparada.etapa.id, cuerpo).validar() }
        catch (error: Exception) {
            if (!resultadoIncierto(error)) throw error
            verificarResultado("cierre") { consultarCierre(info.aprendizId, recorrido.recorridoId, cuerpo) }
        }
        require(confirmado.recorridoId == recorrido.recorridoId && confirmado.versionCatalogo == version && confirmado.tipo == recorrido.tipo)
        require(confirmado.palabraIds == recorrido.palabraIds && preparada.etapa in confirmado.etapasConfirmadas)
        return@operacion confirmado
    }

    private suspend fun consultarCierre(aprendiz: String, recorridoId: String, enviado: CierreDto): RecorridoEv3? {
        val confirmado = try { api.consultarCierre(aprendiz, recorridoId, enviado.etapa) }
        catch (error: HttpException) {
            if (error.code() == 404 && codigoRemoto(error) == "CIERRE_NO_REGISTRADO") return null
            throw error
        }
        if (confirmado.cierre?.coincide(enviado) != true) {
            throw FalloOperacionEv3("La etapa tiene otro cierre guardado. Vuelve a Inicio para actualizar el avance.")
        }
        return requireNotNull(confirmado.recorrido).validar()
    }

    override suspend fun descartar(recorridoId: String): DescarteRecorrido = operacion {
        val aprendiz = preferencias().aprendizId
        val codigo = try { api.descartar(aprendiz, recorridoId).let { respuesta ->
            respuesta.errorBody()?.close()
            respuesta.code()
        } } catch (_: IOException) { null } // La mutación pudo llegar; no reiterar el DELETE.
        if (codigo == 204) {
            prefs.olvidarSiCoincide(recorridoId)
            return@operacion DescarteRecorrido.AusenciaConfirmada
        }
        if (codigo != null && codigo != 404 && codigo != 409 && codigo < 500) {
            throw FalloOperacionEv3("El servidor no confirmó el descarte. El recorrido sigue sin cambios en la app.")
        }

        val actual = try { obtenerSiDisponible(aprendiz, recorridoId) }
        catch (error: CancellationException) { throw error }
        catch (error: Exception) {
            throw FalloOperacionEv3("No se pudo verificar el descarte. Actualiza desde el servidor antes de volver a intentarlo.", error)
        }
        if (actual != null) return@operacion DescarteRecorrido.SigueDisponible(actual)
        prefs.olvidarSiCoincide(recorridoId)
        DescarteRecorrido.AusenciaConfirmada
    }

    private data class ErrorRemoto(val codigo: String?)

    private suspend fun obtenerSiDisponible(aprendiz: String, id: String,
                                           permitirCompletadoHistorico: Boolean = false): RecorridoEv3? = try {
        api.obtener(aprendiz, id).validar().also {
            require(it.recorridoId == id)
            // Resumen conserva también el último REPASO completado de una versión anterior.
            // No se permite retomar, cerrar ni descartar activos de otra versión por esta excepción.
            require(it.versionCatalogo == version ||
                (permitirCompletadoHistorico && it.estado == EstadoRecorrido.COMPLETADO))
        }
    } catch (error: HttpException) {
        // Sólo el 404 de negocio del GET prueba que este recorrido no está disponible.
        if (error.code() != 404 || codigoRemoto(error) != "RECORRIDO_NO_ENCONTRADO") throw error
        null
    }

    private fun codigoRemoto(error: HttpException): String? = try {
        error.response()?.errorBody()?.use { gson.fromJson(it.charStream(), ErrorRemoto::class.java)?.codigo }
    } catch (_: JsonParseException) { null }
    catch (_: IOException) { null }

    override suspend fun solicitarFeedback(recorridoId: String, etapa: Etapa) = operacion {
        api.solicitarFeedback(preferencias().aprendizId, recorridoId, etapa.id).validar()
    }

    override suspend fun consultarFeedback(recorridoId: String, etapa: Etapa) = operacion {
        api.consultarFeedback(preferencias().aprendizId, recorridoId, etapa.id).validar()
    }

    // Frontera MVVM: traducir tecnología a fallo de dominio; no capturar cancelación como negocio.
    private suspend fun <T> operacion(block: suspend () -> T): T = try { block() }
    catch (error: CancellationException) { throw error }
    catch (error: FalloOperacionEv3) { throw error }
    catch (error: Exception) {
        val mensaje = when (error) {
            is SecurityException -> "Autoriza la conexión local antes de volver a intentarlo."
            is IOException -> "No se pudo leer, guardar o confirmar la operación. Reintenta o consulta el estado desde Inicio."
            is HttpException -> when (error.code()) {
                409 -> "El servidor detectó un conflicto. Actualiza el recorrido antes de continuar."
                404 -> "El recorrido ya no está disponible para esta identidad."
                else -> "El servidor no pudo confirmar la operación. Reintenta."
            }
            else -> "No se pudo preparar o validar el contenido guardado. Reintenta."
        }
        throw FalloOperacionEv3(mensaje, error)
    }

    // Transporte: separar ausencia204 de error HTTP, respuesta vacía o contrato inválido.
    private suspend fun leerActivo(aprendiz: String): RecorridoEv3? {
        val respuesta = api.activo(aprendiz)
        if (respuesta.code() == 204) return null
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
        return requireNotNull(respuesta.body()).validar()
    }
}
