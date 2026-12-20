package cl.anteverto.backend.reportes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RepositorioReportes extends JpaRepository<DominioReportado, Long> {

    /**
     * Guarda el reporte en UNA sola instrucción:
     *  - si el dominio es nuevo, lo crea con veces = 1;
     *  - si ya existía, suma 1 y actualiza la fecha.
     *
     * Rendimiento: no hay "leer y después guardar", así que dos reportes al mismo
     * tiempo no se pisan.
     * Seguridad (OWASP A03, inyección SQL): el dominio va como parámetro (:dominio),
     * nunca pegado al texto del SQL.
     */
    @Modifying(clearAutomatically = true)
    @Query(value = """
            INSERT INTO dominio_reportado (dominio)
            VALUES (:dominio)
            ON CONFLICT (dominio)
            DO UPDATE SET veces = dominio_reportado.veces + 1,
                          ultima_vez = now()
            """, nativeQuery = true)
    int registrar(@Param("dominio") String dominio);

    Optional<DominioReportado> findByDominio(String dominio);
}