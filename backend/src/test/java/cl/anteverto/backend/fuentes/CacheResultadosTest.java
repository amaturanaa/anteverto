package cl.anteverto.backend.fuentes;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheResultadosTest {

    /** Reloj que se puede adelantar a mano en las pruebas. */
    static class RelojFalso extends Clock {
        Instant ahora = Instant.parse("2026-12-18T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private final ResultadoFuente peligroso = new ResultadoFuente(true, List.of("phishing"));

    @Test
    void guardaYDevuelveMientrasNoVence() {
        RelojFalso reloj = new RelojFalso();
        CacheResultados cache = new CacheResultados(100, reloj);
        cache.guardar("https://malo.xyz/", peligroso, Duration.ofMinutes(5));

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(4));
        assertTrue(cache.obtener("https://malo.xyz/").isPresent());
    }

    @Test
    void cuandoVenceYaNoLoDevuelve() {
        RelojFalso reloj = new RelojFalso();
        CacheResultados cache = new CacheResultados(100, reloj);
        cache.guardar("https://malo.xyz/", peligroso, Duration.ofMinutes(5));

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(5));
        assertTrue(cache.obtener("https://malo.xyz/").isEmpty());
    }

    @Test
    void unaDuracionCeroNoSeGuarda() {
        CacheResultados cache = new CacheResultados(100, new RelojFalso());
        cache.guardar("https://malo.xyz/", peligroso, Duration.ZERO);
        assertEquals(0, cache.tamano());
    }

    // Seguridad: nadie puede llenar la memoria del servidor
    @Test
    void nuncaPasaDelMaximo() {
        CacheResultados cache = new CacheResultados(10, new RelojFalso());
        for (int i = 0; i < 1000; i++) {
            cache.guardar("https://sitio" + i + ".cl/", peligroso, Duration.ofMinutes(5));
        }
        assertTrue(cache.tamano() <= 10);
    }
}