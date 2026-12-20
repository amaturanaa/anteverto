package cl.anteverto.backend.reportes;

import cl.anteverto.backend.limite.LimitadorPeticiones;
import cl.anteverto.backend.seguridad.UrlInvalidaException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Pruebas sin base de datos: el repositorio es simulado con Mockito. */
class ReporteServiceTest {

    private final RepositorioReportes repositorio = mock(RepositorioReportes.class);

    private ReporteService servicio(int porMinuto) {
        return new ReporteService(repositorio,
                new LimitadorPeticiones(porMinuto, Duration.ofMinutes(1), 100, Clock.systemUTC()));
    }

    @Test
    void guardaSoloElDominioSinWwwNiRutaNiParametros() {
        var resultado = servicio(5).reportar("https://www.tgrcl.cc/pago/devolucion?rut=12345678-9", "1.1.1.1");

        assertEquals(ResultadoReporte.RECIBIDO, resultado);
        verify(repositorio).registrar("tgrcl.cc");
    }

    @Test
    void rechazaAcortadores() {
        var error = assertThrows(UrlInvalidaException.class,
                () -> servicio(5).reportar("https://bit.ly/abc123", "1.1.1.1"));

        assertEquals("Este es un link acortado. Reporta el sitio al que lleva.", error.getMessage());
        verify(repositorio, never()).registrar(anyString());
    }

    @Test
    void rechazaEsquemasPeligrosos() {
        assertThrows(UrlInvalidaException.class,
                () -> servicio(5).reportar("javascript:alert(1)", "1.1.1.1"));
        verify(repositorio, never()).registrar(anyString());
    }

    @Test
    void aplicaElLimitePorIp() {
        var s = servicio(2);

        assertEquals(ResultadoReporte.RECIBIDO, s.reportar("https://estafa-uno.cl", "2.2.2.2"));
        assertEquals(ResultadoReporte.RECIBIDO, s.reportar("https://estafa-dos.cl", "2.2.2.2"));
        assertEquals(ResultadoReporte.LIMITE_ALCANZADO, s.reportar("https://estafa-tres.cl", "2.2.2.2"));

        // Otra IP no se ve afectada
        assertEquals(ResultadoReporte.RECIBIDO, s.reportar("https://estafa-tres.cl", "3.3.3.3"));
        verify(repositorio, times(3)).registrar(anyString());
    }

    @Test
    void sinWwwSoloQuitaElPrefijo() {
        assertEquals("sii.cl", ReporteService.sinWww("www.sii.cl"));
        assertEquals("wwwsii.cl", ReporteService.sinWww("wwwsii.cl"));
    }
}