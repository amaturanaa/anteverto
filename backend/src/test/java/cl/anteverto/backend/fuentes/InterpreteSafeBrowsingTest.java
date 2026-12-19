package cl.anteverto.backend.fuentes;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InterpreteSafeBrowsingTest {

    private RespuestaSafeBrowsing conAmenazas(String... tipos) {
        return new RespuestaSafeBrowsing(
                List.of(new RespuestaSafeBrowsing.UrlAmenaza("https://malo.xyz/", List.of(tipos))), "300s");
    }

    @Test
    void sinAmenazasNoEsPeligroso() {
        assertFalse(InterpreteSafeBrowsing.interpretar(new RespuestaSafeBrowsing(List.of(), "300s")).esAmenaza());
        assertFalse(InterpreteSafeBrowsing.interpretar(new RespuestaSafeBrowsing(null, null)).esAmenaza());
        assertFalse(InterpreteSafeBrowsing.interpretar(null).esAmenaza());
    }

    @Test
    void phishingSeExplicaEnLenguajeSimple() {
        ResultadoFuente r = InterpreteSafeBrowsing.interpretar(conAmenazas("SOCIAL_ENGINEERING"));
        assertTrue(r.esAmenaza());
        assertTrue(r.motivos().get(0).contains("phishing"));
    }

    @Test
    void losMotivosRepetidosSeMuestranUnaVez() {
        ResultadoFuente r = InterpreteSafeBrowsing.interpretar(
                conAmenazas("MALWARE", "MALWARE", "SOCIAL_ENGINEERING"));
        assertEquals(2, r.motivos().size());
    }

    @Test
    void unTipoDesconocidoIgualCuentaComoPeligroso() {
        ResultadoFuente r = InterpreteSafeBrowsing.interpretar(conAmenazas("TIPO_NUEVO"));
        assertTrue(r.esAmenaza());
        assertEquals(1, r.motivos().size());
    }

    @Test
    void leeLaDuracionDeLaCache() {
        assertEquals(Duration.ofMinutes(5), InterpreteSafeBrowsing.duracionCache(new RespuestaSafeBrowsing(null, "300s")));
        assertEquals(Duration.ofMillis(3500), InterpreteSafeBrowsing.duracionCache(new RespuestaSafeBrowsing(null, "3.5s")));
    }

    @Test
    void laCacheNuncaPasaDe24Horas() {
        assertEquals(Duration.ofHours(24), InterpreteSafeBrowsing.duracionCache(new RespuestaSafeBrowsing(null, "999999s")));
        assertEquals(Duration.ofHours(24), InterpreteSafeBrowsing.duracionCache(new RespuestaSafeBrowsing(null, "1e400s")));
    }

    @Test
    void unaDuracionRaraNoSeGuarda() {
        for (String rara : new String[]{"abc", "-5s", "NaNs", "300", ""}) {
            assertEquals(Duration.ZERO, InterpreteSafeBrowsing.duracionCache(new RespuestaSafeBrowsing(null, rara)), rara);
        }
    }
}