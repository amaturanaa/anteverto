package cl.anteverto.backend.limite;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class FiltroProteccionApiTest {

    private static FiltroProteccionApi filtro(int porIp, int global) {
        return new FiltroProteccionApi(
                new LimitadorPeticiones(porIp, Duration.ofMinutes(1), 1000, Clock.systemUTC()),
                new LimitadorPeticiones(global, Duration.ofMinutes(1), 1, Clock.systemUTC()));
    }

    /** Una solicitud nueva cada vez (el filtro marca las que ya revisó). */
    private static MockHttpServletRequest pedido(String ip, String cuerpo) {
        var r = new MockHttpServletRequest("POST", "/api/v1/analizar");
        r.setRemoteAddr(ip);
        r.setContentType("application/json");
        if (cuerpo != null) {
            r.setContent(cuerpo.getBytes(StandardCharsets.UTF_8));
        }
        return r;
    }

    private static final String CUERPO = "{\"url\":\"https://www.sii.cl\"}";

    @Test
    void unaConsultaNormalPasaYLlevaEncabezadosDeSeguridad() throws Exception {
        var respuesta = new MockHttpServletResponse();
        var cadena = new MockFilterChain();
        filtro(30, 600).doFilter(pedido("1.1.1.1", CUERPO), respuesta, cadena);

        assertNotNull(cadena.getRequest());   // llegó al controlador
        assertEncabezadosDeSeguridad(respuesta);
    }

    // Las respuestas de error también deben ir protegidas
    @Test
    void lasRespuestasDeErrorTambienLlevanEncabezadosDeSeguridad() throws Exception {
        var respuesta = new MockHttpServletResponse();
        var gigante = "{\"url\":\"" + "a".repeat(5000) + "\"}";
        filtro(30, 600).doFilter(pedido("1.1.1.1", gigante), respuesta, new MockFilterChain());

        assertEquals(413, respuesta.getStatus());
        assertEncabezadosDeSeguridad(respuesta);
    }

    private static void assertEncabezadosDeSeguridad(MockHttpServletResponse respuesta) {
        assertEquals("nosniff", respuesta.getHeader("X-Content-Type-Options"));
        assertEquals("no-store", respuesta.getHeader("Cache-Control"));
        assertEquals("default-src 'none'; frame-ancestors 'none'", respuesta.getHeader("Content-Security-Policy"));
        assertEquals("DENY", respuesta.getHeader("X-Frame-Options"));
        assertEquals("no-referrer", respuesta.getHeader("Referrer-Policy"));
    }

    @Test
    void alPasarseDelLimitePorIpResponde429() throws Exception {
        var f = filtro(2, 600);
        f.doFilter(pedido("1.1.1.1", CUERPO), new MockHttpServletResponse(), new MockFilterChain());
        f.doFilter(pedido("1.1.1.1", CUERPO), new MockHttpServletResponse(), new MockFilterChain());

        var respuesta = new MockHttpServletResponse();
        var cadena = new MockFilterChain();
        f.doFilter(pedido("1.1.1.1", CUERPO), respuesta, cadena);

        assertEquals(429, respuesta.getStatus());
        assertEquals("60", respuesta.getHeader("Retry-After"));
        assertNull(cadena.getRequest());      // no llegó al controlador
    }

    @Test
    void otroCelularNoSeVeAfectado() throws Exception {
        var f = filtro(1, 600);
        f.doFilter(pedido("1.1.1.1", CUERPO), new MockHttpServletResponse(), new MockFilterChain());

        var respuesta = new MockHttpServletResponse();
        f.doFilter(pedido("2.2.2.2", CUERPO), respuesta, new MockFilterChain());
        assertEquals(200, respuesta.getStatus());
    }

    // Protege la cuota de Google aunque el ataque venga de muchas IPs
    @Test
    void elLimiteGlobalFrenaAMuchasIpsDistintas() throws Exception {
        var f = filtro(30, 3);
        for (int i = 1; i <= 3; i++) {
            f.doFilter(pedido("10.0.0." + i, CUERPO), new MockHttpServletResponse(), new MockFilterChain());
        }
        var respuesta = new MockHttpServletResponse();
        f.doFilter(pedido("10.0.0.99", CUERPO), respuesta, new MockFilterChain());
        assertEquals(429, respuesta.getStatus());
    }

    @Test
    void unCuerpoGiganteSeRechazaCon413() throws Exception {
        var respuesta = new MockHttpServletResponse();
        var cadena = new MockFilterChain();
        filtro(30, 600).doFilter(pedido("1.1.1.1", "a".repeat(10_000)), respuesta, cadena);

        assertEquals(413, respuesta.getStatus());
        assertNull(cadena.getRequest());
    }

    @Test
    void unCuerpoSinTamanoSeRechazaCon411() throws Exception {
        var respuesta = new MockHttpServletResponse();
        filtro(30, 600).doFilter(pedido("1.1.1.1", null), respuesta, new MockFilterChain());
        assertEquals(411, respuesta.getStatus());
    }

    @Test
    void lasRutasFueraDeLaApiNoSeFiltran() throws Exception {
        var f = filtro(1, 1);
        var r = new MockHttpServletRequest("GET", "/error");
        var cadena = new MockFilterChain();
        f.doFilter(r, new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest());
    }
}