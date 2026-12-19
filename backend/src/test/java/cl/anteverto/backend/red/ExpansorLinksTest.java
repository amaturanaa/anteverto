package cl.anteverto.backend.red;

import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpansorLinksTest {

    private static final RedSegura.Resolutor IP_PUBLICA = h -> new InetAddress[]{InetAddress.getByName("8.8.8.8")};
    private static final RedSegura.Resolutor IP_INTERNA = h -> new InetAddress[]{InetAddress.getByName("10.0.0.5")};

    /** Acortador falso: responde según un mapa y anota a qué direcciones se conectó. */
    static class ClienteFalso implements ClienteRedirecciones {
        final Map<String, String> redirecciones;
        final List<String> visitados = new ArrayList<>();

        ClienteFalso(Map<String, String> redirecciones) {
            this.redirecciones = redirecciones;
        }

        @Override
        public Optional<String> siguienteSalto(java.net.URI uri) {
            visitados.add(uri.toString());
            return Optional.ofNullable(redirecciones.get(uri.toString()));
        }
    }

    private Optional<ResultadoExpansion> expandir(ClienteFalso cliente, RedSegura.Resolutor resolutor, String url) {
        return new ExpansorLinks(cliente, resolutor).expandir(ValidadorUrl.validar(url));
    }

    @Test
    void descubreElDestinoRealSinVisitarlo() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/abc", "https://pago-falso.xyz/login"));
        var r = expandir(cliente, IP_PUBLICA, "https://bit.ly/abc");
        assertEquals("pago-falso.xyz", r.get().destino().host());
        assertEquals(List.of("https://bit.ly/abc"), cliente.visitados); // nunca se conectó a pago-falso.xyz
    }

    @Test
    void alDestinoLeQuitaLosParametros() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/abc", "https://pago-falso.xyz/login?rut=11111111-1"));
        assertEquals("https://pago-falso.xyz/login", expandir(cliente, IP_PUBLICA, "https://bit.ly/abc").get().destino().url());
    }

    @Test
    void sigueUnaCadenaDeAcortadores() {
        var cliente = new ClienteFalso(Map.of(
                "https://bit.ly/a", "https://tinyurl.com/b",
                "https://tinyurl.com/b", "https://malo.top/x"));
        var r = expandir(cliente, IP_PUBLICA, "https://bit.ly/a").get();
        assertEquals("malo.top", r.destino().host());
        assertEquals(2, r.saltos());
    }

    @Test
    void cortaLosCiclosInfinitos() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/a", "https://bit.ly/a"));
        assertTrue(expandir(cliente, IP_PUBLICA, "https://bit.ly/a").isEmpty());
        assertTrue(cliente.visitados.size() <= ExpansorLinks.MAXIMO_SALTOS);
    }

    // SSRF: si el acortador apunta a una IP interna, no se conecta
    @Test
    void noSeConectaSiElAcortadorTieneUnaIpInterna() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/a", "https://destino.cl/"));
        assertTrue(expandir(cliente, IP_INTERNA, "https://bit.ly/a").isEmpty());
        assertTrue(cliente.visitados.isEmpty());
    }

    // SSRF: un destino interno solo se informa, nunca se visita
    @Test
    void unDestinoInternoNuncaSeVisita() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/a", "http://169.254.169.254/latest/meta-data"));
        expandir(cliente, IP_PUBLICA, "https://bit.ly/a");
        assertEquals(List.of("https://bit.ly/a"), cliente.visitados);
    }

    @Test
    void rechazaRedireccionesPeligrosas() {
        for (String malo : new String[]{"javascript:alert(1)", "file:///etc/passwd", "https://user@malo.top/"}) {
            var cliente = new ClienteFalso(Map.of("https://bit.ly/a", malo));
            assertTrue(expandir(cliente, IP_PUBLICA, "https://bit.ly/a").isEmpty(), malo);
        }
    }

    @Test
    void entiendeRedireccionesRelativas() {
        var cliente = new ClienteFalso(Map.of(
                "https://bit.ly/a", "/b",
                "https://bit.ly/b", "https://destino.cl/"));
        assertEquals("destino.cl", expandir(cliente, IP_PUBLICA, "https://bit.ly/a").get().destino().host());
    }

    @Test
    void aUnAcortadorSoloSeLePidePorHttps() {
        var cliente = new ClienteFalso(Map.of("https://bit.ly/a", "https://destino.cl/"));
        expandir(cliente, IP_PUBLICA, "http://bit.ly/a");
        assertEquals(List.of("https://bit.ly/a"), cliente.visitados);
    }

    @Test
    void unLinkQueNoEsAcortadoNoSeToca() {
        var cliente = new ClienteFalso(Map.of());
        assertTrue(expandir(cliente, IP_PUBLICA, "https://www.sii.cl").isEmpty());
        assertTrue(cliente.visitados.isEmpty());
    }

    @Test
    void siElAcortadorNoRedirigeNoHayDestino() {
        var cliente = new ClienteFalso(Map.of());
        assertFalse(expandir(cliente, IP_PUBLICA, "https://bit.ly/nada").isPresent());
    }
}