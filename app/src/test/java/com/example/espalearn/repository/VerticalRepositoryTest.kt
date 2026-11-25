package com.example.espalearn.repository

import androidx.datastore.preferences.core.*
import com.example.espalearn.data.local.*
import com.example.espalearn.data.remote.*
import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.Etapa
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.net.SocketTimeoutException
import java.util.UUID

/** Función: probar protocolo/caché/migración sin confundir estos dobles con Room o MySQL reales. */
class VerticalRepositoryTest {
    @get:Rule val temporal = TemporaryFolder()
    private lateinit var scope: CoroutineScope
    private lateinit var prefs: PreferenciasEv3
    private lateinit var api: ApiPrueba
    private lateinit var cache: CachePrueba
    private lateinit var repo: VerticalRepositoryReal
    private lateinit var store: androidx.datastore.core.DataStore<Preferences>

    @Before fun preparar() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        store = PreferenceDataStoreFactory.create(scope = scope) { File(temporal.root, "perfil.preferences_pb") }
        prefs = PreferenciasEv3(store)
        api = ApiPrueba(); cache = CachePrueba()
        repo = VerticalRepositoryReal(api, cache, prefs, setOf("ilustracion_pan", "ilustracion_manzana", "ilustracion_pera"))
    }
    @After fun limpiar() { scope.cancel() }

    // Preparación: el orden viene del servidor y la lectura siguiente reutiliza contenido válido.
    @Test fun `prepara tres cartas y usa cache en la siguiente apertura`() = runTest {
        val primera = repo.preparar()
        val segunda = repo.preparar()
        assertEquals(listOf("pan", "manzana", "pera"), primera.unidades.map { it.id })
        assertEquals(primera, segunda)
        assertEquals(1, api.creaciones)
        assertEquals(1, api.catalogos)
        assertEquals(3, cache.cartas.size)
    }
    @Test fun `cache malformada se reconstruye sin inventar avance`() = runTest {
        repo.preparar()
        cache.cartas[0] = ContenidoEntity("pan", "prueba-3-v1", "{}")
        val lista = repo.preparar()
        assertEquals(3, lista.unidades.size)
        assertEquals(2, api.catalogos)
        assertEquals(0, repo.cargar().progreso.completadasUnicas)
    }
    @Test fun `cache parcial conserva las instantaneas validas del recorrido`() = runTest {
        repo.preparar()
        val pan = cache.cartas.first()
        cache.cartas[0] = ContenidoEntity(pan.palabraId, pan.versionCatalogo,
            pan.contenidoJson.replace("Explicación sintética", "Instantánea previa"))
        cache.cartas[1] = ContenidoEntity("manzana", "prueba-3-v1", "null")
        assertEquals("Instantánea previa", repo.preparar().unidades.first().explicacion)
        assertEquals("Instantánea previa", repo.preparar().unidades.first().explicacion)
        assertEquals(2, api.catalogos)
    }
    @Test fun `error HTTP no se interpreta como ausencia ni crea otro recorrido`() = runTest {
        api.falloActivo = true
        try { repo.preparar(); fail("Se esperaba fallo HTTP") } catch (e: FalloOperacionEv3) { assertEquals(503, (e.cause as HttpException).code()) }
        assertEquals(0, api.creaciones)
    }
    @Test fun `recurso grafico desconocido bloquea preparacion`() = runTest {
        api.imagen = "imagen_inexistente"
        try { repo.preparar(); fail("No debe presentar una imagen incorrecta") } catch (e: FalloOperacionEv3) { assertTrue(e.cause is IllegalArgumentException) }
        assertEquals(0, cache.cartas.size)
    }
    @Test fun `cierre envia etapa wire y conserva identidad para reintentos`() = runTest {
        val preparada = repo.preparar()
        val resultados = preparada.unidades.map { ResultadoPalabra(it.id, null, false) }
        repo.confirmar(preparada, resultados)
        repo.confirmar(preparada, resultados)
        assertEquals("descubrir", api.cierres.first().etapa)
        assertEquals(api.cierres.first(), api.cierres.last())
        assertEquals(preparada.recorrido.palabraIds, api.cierres.first().resultados.map { it.palabraId })
    }

    @Test fun `feedback usa la etapa cerrada y la consulta no vuelve a pedir generacion`() = runTest {
        val preparada = repo.preparar()
        repo.confirmar(preparada, preparada.unidades.map { ResultadoPalabra(it.id, null, false) })
        val id = preparada.recorrido.recorridoId
        assertEquals(OrigenFeedback.GROQ, repo.solicitarFeedback(id, preparada.etapa).origen)
        assertEquals(OrigenFeedback.LOCAL, repo.consultarFeedback(id, preparada.etapa).origen)
        val ruta = Triple(prefs.leer().aprendizId, id, "descubrir")
        assertEquals(listOf(ruta), api.feedbackPost)
        assertEquals(listOf(ruta), api.feedbackGet)
        assertEquals(1, api.cierres.size)
    }

    @Test fun `no etiqueta como IA una respuesta que aun esta generando`() {
        assertThrows(IllegalArgumentException::class.java) {
            FeedbackDto("GENERANDO", OrigenFeedback.GROQ, "Texto dudoso", "feedback-v1").validar()
        }
    }

    @Test fun `204 confirma descarte y conserva identidad marco y clave pendiente no asociada`() = runTest {
        store.edit {
            it[stringPreferencesKey("etapas_completadas")] = "descubrir,con_apoyo,menos_apoyo"
            it[booleanPreferencesKey("marco_aplicado")] = true
        }
        val id = repo.preparar().recorrido.recorridoId
        val identidad = prefs.leer().aprendizId
        val pendiente = prefs.solicitudInicio()
        assertEquals(DescarteRecorrido.AusenciaConfirmada, repo.descartar(id))
        val despues = prefs.leer()
        assertNull(despues.ultimoRecorridoId)
        assertEquals(identidad, despues.aprendizId)
        assertTrue(despues.marcoLegado && despues.marcoAplicado)
        assertEquals(pendiente, prefs.solicitudInicio())
        assertEquals(listOf(id), api.descartes)
        assertTrue(api.consultas.isEmpty())
    }

    @Test fun `timeout tras commit confirma ausencia con GET del mismo ID sin repetir DELETE`() = runTest {
        val id = repo.preparar().recorrido.recorridoId
        api.timeoutDespuesDeBorrar = true
        assertEquals(DescarteRecorrido.AusenciaConfirmada, repo.descartar(id))
        assertNull(prefs.leer().ultimoRecorridoId)
        assertEquals(listOf(id), api.consultas)
        assertEquals(listOf(id), api.descartes)
    }

    @Test fun `timeout antes de borrar conserva un recorrido que responde 200`() = runTest {
        val recorrido = repo.preparar().recorrido
        api.timeoutAntesDeBorrar = true
        assertEquals(DescarteRecorrido.SigueDisponible(recorrido), repo.descartar(recorrido.recorridoId))
        assertEquals(recorrido.recorridoId, prefs.leer().ultimoRecorridoId)
        assertEquals(listOf(recorrido.recorridoId), api.consultas)
        assertEquals(1, api.descartes.size)
    }

    @Test fun `un 404 de ruta no confirma la ausencia ni borra la referencia`() = runTest {
        val id = repo.preparar().recorrido.recorridoId
        api.timeoutDespuesDeBorrar = true
        api.ausenciaSinCodigo = true
        try { repo.descartar(id); fail("Se esperaba resultado incierto") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("No se pudo verificar")) }
        assertEquals(id, prefs.leer().ultimoRecorridoId)
    }

    @Test fun `ausencia confirmada no quita una referencia posterior`() = runTest {
        val id = repo.preparar().recorrido.recorridoId
        val posterior = UUID.randomUUID().toString()
        prefs.recordarRecorrido(posterior)
        assertEquals(DescarteRecorrido.AusenciaConfirmada, repo.descartar(id))
        assertEquals(posterior, prefs.leer().ultimoRecorridoId)
    }

    @Test fun `recargar reconcilia referencia obsoleta sin borrar el perfil ni crear recorrido`() = runTest {
        val id = repo.preparar().recorrido.recorridoId
        api.actual = null
        val identidad = prefs.leer().aprendizId
        assertNull(repo.cargar().recorrido)
        assertEquals(listOf(id), api.consultas)
        assertNull(prefs.leer().ultimoRecorridoId)
        assertEquals(identidad, prefs.leer().aprendizId)
        assertEquals(1, api.creaciones)
    }

    @Test fun `inicio con respuesta perdida recupera exactamente su solicitud sin repetir POST`() = runTest {
        api.perderInicioConfirmado = true
        val recuperado = repo.preparar()
        assertEquals(api.iniciosRegistrados.values.single().recorridoId, recuperado.recorrido.recorridoId)
        assertEquals(api.clavesInicio, api.consultasInicio)
        assertEquals(1, api.creaciones)
        assertNull(prefs.inicioPendiente())
    }

    @Test fun `inicio sin commit conserva clave y solo reintenta por accion explicita`() = runTest {
        api.noRegistrarInicio = true
        try { repo.preparar(); fail("No debe inventar un inicio") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("aún no está confirmado")) }
        val clave = api.clavesInicio.single()
        assertEquals(clave, prefs.inicioPendiente())
        assertNull(repo.cargar().recorrido)
        assertEquals(1, api.creaciones)
        api.noRegistrarInicio = false
        repo.preparar()
        assertEquals(listOf(clave, clave), api.clavesInicio)
        assertNull(prefs.inicioPendiente())
    }

    @Test fun `recargar tras una verificacion fallida recupera inicio registrado sin POST adicional`() = runTest {
        api.perderInicioConfirmado = true
        api.fallarConsultaInicio = true
        try { repo.preparar(); fail("No debe asumir el resultado del POST") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("No se pudo verificar")) }
        assertEquals(api.clavesInicio.single(), prefs.inicioPendiente())
        api.fallarConsultaInicio = false
        assertEquals(api.iniciosRegistrados.values.single().recorridoId, repo.cargar().recorrido?.recorridoId)
        assertEquals(1, api.creaciones)
        assertNull(prefs.inicioPendiente())
    }

    @Test fun `solicitud descartada se retira sin volver a enviar POST`() = runTest {
        api.inicioDescartado = prefs.solicitudInicio()
        try { repo.preparar(); fail("Debe esperar otra accion de Inicio") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("ya no está pendiente")) }
        assertEquals(0, api.creaciones)
        assertNull(prefs.inicioPendiente())
    }

    @Test fun `cierre guardado con respuesta perdida confirma por coincidencia exacta`() = runTest {
        val preparada = repo.preparar()
        val resultados = preparada.unidades.map { ResultadoPalabra(it.id, null, false) }
        api.perderCierreConfirmado = true
        assertEquals(listOf(Etapa.DESCUBRIR), repo.confirmar(preparada, resultados).etapasConfirmadas)
        assertEquals(1, api.cierres.size)
        assertEquals(listOf(preparada.recorrido.recorridoId to "descubrir"), api.consultasCierre)
    }

    @Test fun `cierre sin commit sigue pendiente y el reintento manual conserva el cuerpo`() = runTest {
        val preparada = repo.preparar()
        val resultados = preparada.unidades.map { ResultadoPalabra(it.id, null, false) }
        api.noRegistrarCierre = true
        try { repo.confirmar(preparada, resultados); fail("No debe inventar un cierre") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("aún no está confirmado")) }
        assertEquals(1, api.cierres.size)
        assertTrue(repo.cargar().recorrido!!.etapasConfirmadas.isEmpty())
        api.noRegistrarCierre = false
        repo.confirmar(preparada, resultados)
        assertEquals(2, api.cierres.size)
        assertEquals(api.cierres.first(), api.cierres.last())
    }

    @Test fun `cierre de otro intento no se acepta aunque el servidor muestre la etapa confirmada`() = runTest {
        val preparada = repo.preparar()
        val resultados = preparada.unidades.map { ResultadoPalabra(it.id, null, false) }
        api.perderCierreConfirmado = true
        api.respuestaCierreAjena = true
        try { repo.confirmar(preparada, resultados); fail("No debe atribuirse el cierre ajeno") }
        catch (e: FalloOperacionEv3) { assertTrue(e.mensajePublico.contains("otro cierre")) }
        assertEquals(1, api.cierres.size)
        assertEquals(listOf(Etapa.DESCUBRIR), repo.cargar().recorrido!!.etapasConfirmadas)
    }

    // Legado: mantener identidad/recompensa y no convertir etapas antiguas en cobertura remota.
    @Test fun `marco obtenido pero desactivado se conserva sin sumar palabras`() = runTest {
        store.edit {
            it[stringPreferencesKey("etapas_completadas")] = "descubrir,con_apoyo,menos_apoyo"
            it[booleanPreferencesKey("marco_aplicado")] = false
            it[stringPreferencesKey("perfil_nick")] = "PerfilFicticio"
        }
        val inicial = prefs.leer()
        assertTrue(inicial.marcoLegado)
        assertFalse(inicial.marcoAplicado)
        assertEquals(inicial.aprendizId, prefs.leer().aprendizId)
        assertEquals(0, repo.cargar().progreso.completadasUnicas)
        assertFalse(repo.cargar().progreso.primerRecorridoCompletado)
    }
    @Test fun `solicitud incierta y preferencia se conservan entre lecturas`() = runTest {
        assertEquals(prefs.solicitudInicio(), prefs.solicitudInicio())
        val id = UUID.randomUUID().toString()
        prefs.recordarRecorrido(id)
        prefs.aplicarMarco(true)
        assertEquals(id, prefs.leer().ultimoRecorridoId)
        assertTrue(prefs.leer().marcoAplicado)
    }

    // Dobles explícitos: respuestas sintéticas, no simulación de garantías transaccionales SQL.
    private class CachePrueba : CacheContenido {
        val cartas = mutableListOf<ContenidoEntity>()
        override suspend fun leer(version: String, ids: List<String>) = cartas.filter { it.versionCatalogo == version && it.palabraId in ids }
        override suspend fun guardar(cartas: List<ContenidoEntity>) { this.cartas.clear(); this.cartas.addAll(cartas) }
    }
    private class ApiPrueba : RecorridosApi {
        var actual: RecorridoDto? = null
        var creaciones = 0; var catalogos = 0
        var imagen = "ilustracion_pan"
        val cierres = mutableListOf<CierreDto>()
        val clavesInicio = mutableListOf<String>()
        val consultasInicio = mutableListOf<String>()
        val iniciosRegistrados = mutableMapOf<String, RecorridoDto>()
        val consultasCierre = mutableListOf<Pair<String, String>>()
        var cierreRegistrado: CierreRegistradoDto? = null
        var falloActivo = false
        var perderInicioConfirmado = false
        var noRegistrarInicio = false
        var inicioDescartado: String? = null
        var fallarConsultaInicio = false
        var perderCierreConfirmado = false
        var noRegistrarCierre = false
        var respuestaCierreAjena = false
        val descartes = mutableListOf<String>()
        val consultas = mutableListOf<String>()
        var timeoutAntesDeBorrar = false
        var timeoutDespuesDeBorrar = false
        var ausenciaSinCodigo = false
        val feedbackPost = mutableListOf<Triple<String, String, String>>()
        val feedbackGet = mutableListOf<Triple<String, String, String>>()
        override suspend fun activo(aprendiz: String): Response<RecorridoDto> =
            if (falloActivo) Response.error(503, "{}".toResponseBody()) else actual?.let { Response.success(it) } ?: Response.success<RecorridoDto>(204, null)
        override suspend fun obtener(aprendiz: String, id: String): RecorridoDto {
            consultas.add(id)
            return actual?.takeIf { it.recorridoId == id } ?: throw HttpException(Response.error<RecorridoDto>(404,
                (if (ausenciaSinCodigo) "{}" else """{"codigo":"RECORRIDO_NO_ENCONTRADO"}""").toResponseBody()))
        }
        override suspend fun descartar(aprendiz: String, id: String): Response<Unit> {
            descartes.add(id)
            if (timeoutAntesDeBorrar) throw SocketTimeoutException()
            if (actual?.recorridoId != id) return Response.error(404, "{}".toResponseBody())
            actual = null
            if (timeoutDespuesDeBorrar) throw SocketTimeoutException()
            return Response.success<Unit>(204, null)
        }
        override suspend fun progreso(aprendiz: String, version: String) = ProgresoDto(0, 3, false)
        override suspend fun crear(aprendiz: String, entrada: InicioDto): RecorridoDto {
            creaciones++
            clavesInicio.add(entrada.solicitudId)
            if (noRegistrarInicio) throw SocketTimeoutException()
            val creado = RecorridoDto(UUID.randomUUID().toString(), entrada.versionCatalogo, TipoRecorrido.NORMAL,
                EstadoRecorrido.ACTIVO, listOf("pan", "manzana", "pera"), emptyList())
            actual = creado
            iniciosRegistrados[entrada.solicitudId] = creado
            if (perderInicioConfirmado) throw SocketTimeoutException()
            return creado
        }
        override suspend fun consultarInicio(aprendiz: String, solicitud: String): RecorridoDto {
            consultasInicio.add(solicitud)
            if (fallarConsultaInicio) throw SocketTimeoutException()
            if (solicitud == inicioDescartado) throw http(409, "SOLICITUD_DESCARTADA")
            return iniciosRegistrados[solicitud] ?: throw http(404, "INICIO_NO_REGISTRADO")
        }
        override suspend fun catalogo(version: String): CatalogoDto {
            catalogos++
            return CatalogoDto(version, listOf("pan", "manzana", "pera").map { id ->
                CartaDto(id, version, id, "Apoyo sintético", "Explicación sintética", if (id == "pan") imagen else "ilustracion_$id",
                    listOf(OpcionUnidadDto("${id}_a", id), OpcionUnidadDto("${id}_b", "Otra")), "${id}_a")
            })
        }
        override suspend fun cerrar(aprendiz: String, id: String, etapa: String, entrada: CierreDto): RecorridoDto {
            cierres.add(entrada)
            if (noRegistrarCierre) throw SocketTimeoutException()
            val actualizado = requireNotNull(actual).copy(etapasConfirmadas = listOf(etapa))
            actual = actualizado
            cierreRegistrado = CierreRegistradoDto(
                if (respuestaCierreAjena) UUID.randomUUID().toString() else entrada.solicitudId,
                entrada.versionCatalogo, etapa,
                entrada.resultados.map { ResultadoRegistradoDto(it.palabraId, it.opcionElegidaId, it.ayudaUsada) })
            if (perderCierreConfirmado) throw SocketTimeoutException()
            return actualizado
        }
        override suspend fun consultarCierre(aprendiz: String, id: String, etapa: String): ConfirmacionDto {
            consultasCierre.add(id to etapa)
            return ConfirmacionDto(cierreRegistrado ?: throw http(404, "CIERRE_NO_REGISTRADO"), actual)
        }
        private fun http(estado: Int, codigo: String) = HttpException(Response.error<Unit>(estado,
            """{"codigo":"$codigo"}""".toResponseBody()))
        override suspend fun solicitarFeedback(aprendiz: String, id: String, etapa: String): FeedbackDto {
            feedbackPost.add(Triple(aprendiz, id, etapa))
            return FeedbackDto("DISPONIBLE", OrigenFeedback.GROQ, "Una pista", "feedback-v1")
        }
        override suspend fun consultarFeedback(aprendiz: String, id: String, etapa: String): FeedbackDto {
            feedbackGet.add(Triple(aprendiz, id, etapa))
            return FeedbackDto("GENERANDO", OrigenFeedback.LOCAL, "Refuerzo editorial", "feedback-v1")
        }
    }
}
