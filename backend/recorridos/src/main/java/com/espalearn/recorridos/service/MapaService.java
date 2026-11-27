package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.MapaResponse;
import com.espalearn.recorridos.dto.MapaResponse.*;
import com.espalearn.recorridos.model.*;
import com.espalearn.recorridos.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Proyecta el historial confirmado en nodos; consultar no crea identidades, sorteos ni avances. */
@Service
public class MapaService {
    private static final List<String> ETAPAS = List.of("descubrir", "con_apoyo", "menos_apoyo");
    private final PalabraRepository palabras;
    private final RecorridoRepository recorridos;

    public MapaService(PalabraRepository palabras, RecorridoRepository recorridos) {
        this.palabras = palabras;
        this.recorridos = recorridos;
    }

    // Una instantánea coherente aun si otra petición inicia/cierra/descarta durante esta lectura.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public MapaResponse obtener(UUID aprendiz, String version) {
        var catalogo = palabras.findByVersionCatalogoOrderByPalabraId(version);
        if (catalogo.isEmpty() || catalogo.size() % 3 != 0) {
            throw conflicto("CATALOGO_INCOMPATIBLE", "El catálogo del mapa debe contener lotes completos de tres palabras.");
        }
        var idsCatalogo = new HashSet<>(catalogo.stream().map(Palabra::getPalabraId).toList());
        if (idsCatalogo.size() != catalogo.size()) throw incompatible();

        var historial = recorridos.findByAprendizIdOrderByOrdenMapaAscIdAsc(aprendiz.toString());
        var completados = new ArrayList<Recorrido>();
        var cubiertas = new HashSet<String>();
        Recorrido activo = null;
        boolean primerNormal = false;
        int ultimoNormal = 0;
        for (Recorrido recorrido : historial) {
            if (recorrido.getTipo() == Recorrido.Tipo.NORMAL) {
                if (recorrido.getOrdenMapa() == null || recorrido.getOrdenMapa() <= ultimoNormal) throw incompatible();
                ultimoNormal = recorrido.getOrdenMapa();
            } else if (recorrido.getOrdenMapa() != null) throw incompatible();
            if (recorrido.getEstado() == Recorrido.Estado.ACTIVO) {
                if (activo != null) throw incompatible();
                activo = recorrido;
                continue;
            }
            if (recorrido.getTipo() != Recorrido.Tipo.NORMAL) continue; // Los repasos nunca son nodos normales.
            primerNormal = true;
            var ids = recorrido.getPalabras().stream().map(Palabra::getPalabraId).toList();
            long incluidos = ids.stream().filter(idsCatalogo::contains).count();
            if (incluidos == 0) continue; // Historia de un catálogo completamente ajeno: conservarla, no contarla.
            // Reutilizar un trío completo previo es compatible; proyectar sólo parte inventaría un nodo.
            if (incluidos != 3) throw incompatible();
            validarAsignacion(recorrido, idsCatalogo);
            if (ids.stream().anyMatch(cubiertas::contains)) throw incompatible();
            cubiertas.addAll(ids);
            completados.add(recorrido);
        }

        if (activo != null) {
            if (!version.equals(activo.getVersionCatalogo())) {
                throw conflicto("ACTIVO_INCOMPATIBLE", "El recorrido activo pertenece a otra versión. Resuélvelo antes de cambiar el mapa.");
            }
            validarAsignacion(activo, idsCatalogo);
            if (activo.getTipo() == Recorrido.Tipo.NORMAL) {
                if (activo.getOrdenMapa() != ultimoNormal || cubiertas.size() == catalogo.size() || activo.getPalabras().stream()
                        .map(Palabra::getPalabraId).anyMatch(cubiertas::contains)) throw incompatible();
            } else if (cubiertas.size() != catalogo.size()) {
                throw incompatible(); // Un repaso activo no justifica cobertura normal ausente.
            }
        }

        var nodos = new ArrayList<Bloque>();
        int totalNodos = catalogo.size() / 3;
        for (int numero = 1; numero <= totalNodos; numero++) {
            if (numero <= completados.size()) {
                nodos.add(new Bloque(numero, EstadoBloque.COMPLETADO, Asignacion.desde(completados.get(numero - 1))));
            } else if (numero == completados.size() + 1) {
                boolean normalActivo = activo != null && activo.getTipo() == Recorrido.Tipo.NORMAL;
                nodos.add(new Bloque(numero, normalActivo ? EstadoBloque.EN_CURSO : EstadoBloque.DISPONIBLE,
                        normalActivo ? Asignacion.desde(activo) : null));
            } else {
                nodos.add(new Bloque(numero, EstadoBloque.BLOQUEADO, null));
            }
        }
        Asignacion repaso = activo != null && activo.getTipo() == Recorrido.Tipo.REPASO ? Asignacion.desde(activo) : null;
        return new MapaResponse(version, catalogo.size(), cubiertas.size(), primerNormal,
                List.copyOf(nodos), cubiertas.size() == catalogo.size(), repaso);
    }

    private void validarAsignacion(Recorrido recorrido, Set<String> catalogo) {
        var lote = recorrido.getPalabras();
        if (lote.size() != 3 || lote.stream().map(Palabra::getPalabraId).distinct().count() != 3
                || lote.stream().anyMatch(p -> !catalogo.contains(p.getPalabraId()) || !p.contenidoCompleto()
                    || p.getTextoEspanol() == null || p.getTextoEspanol().isBlank())) throw incompatible();
        var etapas = recorrido.getEtapasConfirmadas();
        if (etapas.size() > 3 || !etapas.equals(ETAPAS.subList(0, etapas.size()))
                || (recorrido.getEstado() == Recorrido.Estado.COMPLETADO) != (etapas.size() == 3)) throw incompatible();
    }

    private ReglaNegocioException incompatible() {
        return conflicto("MAPA_INCOMPATIBLE", "El historial no se puede representar en este catálogo sin alterar recorridos. Se requiere una revisión explícita.");
    }
    private ReglaNegocioException conflicto(String codigo, String mensaje) {
        return new ReglaNegocioException(codigo, mensaje, false);
    }
}
