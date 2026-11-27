package com.espalearn.recorridos.repository;

import com.espalearn.recorridos.model.Recorrido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

/** Función: recuperar sólo recorridos pertenecientes a la identidad demo solicitada. */
public interface RecorridoRepository extends JpaRepository<Recorrido, String> {
    // Lecturas: no hay acceso público por ID sin comprobar también su propietario.
    Optional<Recorrido> findByAprendizIdAndEstado(String aprendizId, Recorrido.Estado estado);
    Optional<Recorrido> findByIdAndAprendizId(String id, String aprendizId);
    boolean existsByAprendizIdAndEstadoAndTipo(String aprendizId, Recorrido.Estado estado, Recorrido.Tipo tipo);

    // Historial: orden estable y selecciones reales dentro de la transacción de lectura del mapa.
    // Las dos listas tienen @OrderColumn; no son bolsas sin identidad de posición.
    @EntityGraph(attributePaths = {"palabras", "etapasConfirmadas"})
    List<Recorrido> findByAprendizIdOrderByOrdenMapaAscIdAsc(String aprendizId);

    @org.springframework.data.jpa.repository.Query("select coalesce(max(r.ordenMapa), 0) from Recorrido r where r.aprendizId = :aprendiz")
    int ultimoOrdenMapa(@org.springframework.data.repository.query.Param("aprendiz") String aprendiz);

    // Cobertura: contar palabras únicas sólo de recorridos normales completados, no etapas.
    @org.springframework.data.jpa.repository.Query(value = """
            SELECT COUNT(DISTINCT p.palabra_id) FROM recorrido_palabras rp
            JOIN recorridos r ON r.id = rp.recorrido_id
            JOIN palabras p ON p.id = rp.palabra_id
            WHERE r.aprendiz_id = :aprendiz AND r.estado = 'COMPLETADO' AND r.tipo = 'NORMAL'
              AND EXISTS (SELECT 1 FROM palabras actual
                          WHERE actual.version_catalogo = :version AND actual.palabra_id = p.palabra_id)
            """, nativeQuery = true)
    int completadasUnicas(@org.springframework.data.repository.query.Param("aprendiz") String aprendiz,
                          @org.springframework.data.repository.query.Param("version") String version);
}
