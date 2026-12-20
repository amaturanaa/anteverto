package cl.anteverto.backend.reportes;

import cl.anteverto.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba con un PostgreSQL real (Testcontainers): la tabla la crea Flyway igual que en producción.
 * @Transactional: cada prueba deshace sus cambios al terminar.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class RepositorioReportesTest {

    @Autowired
    private RepositorioReportes repositorio;

    @Test
    void unDominioNuevoQuedaPendienteConUnReporte() {
        repositorio.registrar("nuevo-estafa.cl");

        var fila = repositorio.findByDominio("nuevo-estafa.cl").orElseThrow();
        assertEquals(1, fila.getVeces());
        assertEquals(EstadoReporte.PENDIENTE, fila.getEstado());
    }

    @Test
    void reportarDeNuevoSumaEnLaMismaFila() {
        repositorio.registrar("repetido-estafa.cl");
        repositorio.registrar("repetido-estafa.cl");
        repositorio.registrar("repetido-estafa.cl");

        var fila = repositorio.findByDominio("repetido-estafa.cl").orElseThrow();
        assertEquals(3, fila.getVeces());
        assertTrue(!fila.getUltimaVez().isBefore(fila.getPrimeraVez()));
        assertEquals(1, repositorio.findAll().stream()
                .filter(d -> d.getDominio().equals("repetido-estafa.cl")).count());
    }

    @Test
    void unTextoConSqlSeGuardaComoTextoYNoSeEjecuta() {
        String malicioso = "x.cl'); DROP TABLE dominio_reportado; --";
        repositorio.registrar(malicioso);

        assertEquals(1, repositorio.findByDominio(malicioso).orElseThrow().getVeces());
    }
}