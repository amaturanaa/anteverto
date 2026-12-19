package cl.anteverto.backend.analisis;

import cl.anteverto.backend.fuentes.FuenteAmenazas;
import cl.anteverto.backend.fuentes.ResultadoFuente;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalisisServiceTest {

    /** Fuente falsa: responde lo que le digamos y recuerda qué URL recibió. */
    static class FuenteFalsa implements FuenteAmenazas {
        Optional<ResultadoFuente> respuesta;
        String urlRecibida;

        FuenteFalsa(Optional<ResultadoFuente> respuesta) {
            this.respuesta = respuesta;
        }

        @Override public String nombre() { return "Fuente de prueba"; }

        @Override public Optional<ResultadoFuente> consultar(String url) {
            urlRecibida = url;
            return respuesta;
        }
    }

    @Test
    void siLaFuenteLoConoceEsAmenazaConocida() {
        var fuente = new FuenteFalsa(Optional.of(new ResultadoFuente(true, List.of("phishing"))));
        RespuestaAnalisis r = new AnalisisService(fuente).analizar("https://malo.xyz/login");
        assertEquals(Veredicto.AMENAZA_CONOCIDA, r.veredicto());
        assertEquals(List.of("Fuente de prueba"), r.fuentes());
    }

    @Test
    void siLaFuenteNoLoConoceEsSinAmenazasConocidas() {
        var fuente = new FuenteFalsa(Optional.of(new ResultadoFuente(false, List.of())));
        assertEquals(Veredicto.SIN_AMENAZAS_CONOCIDAS,
                new AnalisisService(fuente).analizar("https://www.sii.cl").veredicto());
    }

    // Fallar de forma segura: si Google no responde, NUNCA se dice que es seguro
    @Test
    void siLaFuenteFallaEsNoRevisado() {
        var fuente = new FuenteFalsa(Optional.empty());
        assertEquals(Veredicto.NO_REVISADO,
                new AnalisisService(fuente).analizar("https://www.sii.cl").veredicto());
    }

    // Privacidad: a Google solo le llega la URL limpia, sin parámetros
    @Test
    void aGoogleNoLeLleganLosParametros() {
        var fuente = new FuenteFalsa(Optional.of(new ResultadoFuente(false, List.of())));
        new AnalisisService(fuente).analizar("https://pago-falso.xyz/cliente?rut=11111111-1&token=abc");
        assertEquals("https://pago-falso.xyz/cliente", fuente.urlRecibida);
        assertTrue(!fuente.urlRecibida.contains("rut"));
    }
}