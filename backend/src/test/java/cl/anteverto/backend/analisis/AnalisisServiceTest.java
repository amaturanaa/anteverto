package cl.anteverto.backend.analisis;

import cl.anteverto.backend.fuentes.FuenteAmenazas;
import cl.anteverto.backend.fuentes.ResultadoFuente;
import cl.anteverto.backend.red.ClienteRedirecciones;
import cl.anteverto.backend.red.ExpansorLinks;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalisisServiceTest {

    /** Fuente falsa: dice que es amenaza si la URL contiene "malo", o responde vacío si está "caída". */
    static class FuenteFalsa implements FuenteAmenazas {
        final boolean caida;
        final List<String> consultadas = new ArrayList<>();
        int llamadas = 0;

        FuenteFalsa(boolean caida) {
            this.caida = caida;
        }

        @Override public String nombre() { return "Fuente de prueba"; }

        /** Cuenta cuántas veces se llama a la fuente (cada llamada = una consulta a Google). */
        @Override public Map<String, ResultadoFuente> consultarVarias(List<String> urls) {
            llamadas++;
            return FuenteAmenazas.super.consultarVarias(urls);
        }

        @Override public Optional<ResultadoFuente> consultar(String url) {
            consultadas.add(url);
            if (caida) {
                return Optional.empty();
            }
            boolean malo = url.contains("malo");
            return Optional.of(new ResultadoFuente(malo, malo ? List.of("phishing") : List.of()));
        }
    }

    /** Expansor con un acortador falso: bit.ly/x lleva a malo.top. */
    private static ExpansorLinks expansor() {
        Map<String, String> mapa = Map.of("https://bit.ly/x", "https://malo.top/pago?rut=11111111-1");
        ClienteRedirecciones cliente = uri -> Optional.ofNullable(mapa.get(uri.toString()));
        return new ExpansorLinks(cliente, h -> new InetAddress[]{InetAddress.getByName("8.8.8.8")});
    }

    private static AnalisisService servicio(FuenteFalsa fuente) {
        return new AnalisisService(fuente, expansor());
    }

    @Test
    void siLaFuenteLoConoceEsAmenazaConocida() {
        RespuestaAnalisis r = servicio(new FuenteFalsa(false)).analizar("https://malo.xyz/login");
        assertEquals(Veredicto.AMENAZA_CONOCIDA, r.veredicto());
        assertEquals(List.of("Fuente de prueba"), r.fuentes());
    }

    @Test
    void siLaFuenteNoLoConoceEsSinAmenazasConocidas() {
        RespuestaAnalisis r = servicio(new FuenteFalsa(false)).analizar("https://www.sii.cl");
        assertEquals(Veredicto.SIN_AMENAZAS_CONOCIDAS, r.veredicto());
        assertNull(r.destinoReal());
    }

    // Fallar de forma segura: si Google no responde, NUNCA se dice que es seguro
    @Test
    void siLaFuenteFallaEsNoRevisado() {
        assertEquals(Veredicto.NO_REVISADO, servicio(new FuenteFalsa(true)).analizar("https://www.sii.cl").veredicto());
    }

    // Privacidad: a Google solo le llega la URL limpia, sin parámetros
    @Test
    void aGoogleNoLeLleganLosParametros() {
        var fuente = new FuenteFalsa(false);
        servicio(fuente).analizar("https://pago-falso.cl/cliente?rut=11111111-1&token=abc");
        assertEquals(List.of("https://pago-falso.cl/cliente"), fuente.consultadas);
    }

    // ---------- Links acortados ----------

    @Test
    void unAcortadoMuestraSuDestinoRealYSeRevisaElDestino() {
        var fuente = new FuenteFalsa(false);
        RespuestaAnalisis r = servicio(fuente).analizar("https://bit.ly/x");
        assertEquals("https://malo.top/pago", r.destinoReal());
        assertEquals(Veredicto.AMENAZA_CONOCIDA, r.veredicto());
        assertTrue(fuente.consultadas.contains("https://malo.top/pago"));
        assertTrue(r.motivos().get(0).contains("malo.top"));
    }

    // Sin saber a dónde lleva, no se puede decir "sin amenazas"
    @Test
    void unAcortadoQueNoSePudoExpandirEsNoRevisado() {
        RespuestaAnalisis r = servicio(new FuenteFalsa(false)).analizar("https://bit.ly/desconocido");
        assertEquals(Veredicto.NO_REVISADO, r.veredicto());
        assertNull(r.destinoReal());
    }

    // Rendimiento: el link acortado y su destino van en UNA sola consulta
    @Test
    void unAcortadoSeRevisaConUnaSolaConsulta() {
        var fuente = new FuenteFalsa(false);
        servicio(fuente).analizar("https://bit.ly/x");
        assertEquals(1, fuente.llamadas);
        assertEquals(List.of("https://bit.ly/x", "https://malo.top/pago"), fuente.consultadas);
    }
}