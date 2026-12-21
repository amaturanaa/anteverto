package cl.anteverto.backend.limite;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IpClienteTest {

    private static final String PROXY = "10.200.0.1";

    @Test
    void sinProxyNuncaSeConfiaEnElEncabezado() {
        // En el PC: aunque alguien mande X-Forwarded-For, se usa la IP de la conexión
        assertEquals("1.1.1.1", IpCliente.elegir("1.1.1.1", List.of("9.9.9.9"), false));
    }

    @Test
    void detrasDelProxySeUsaLaIpQueAgregoRender() {
        assertEquals("200.1.1.1", IpCliente.elegir(PROXY, List.of("200.1.1.1"), true));
    }

    @Test
    void seIgnoraLoQueInventoElCliente() {
        // El cliente inventa "1.2.3.4"; Render agrega la real al final
        assertEquals("200.1.1.1", IpCliente.elegir(PROXY, List.of("1.2.3.4, 200.1.1.1"), true));
        // Aunque mande el encabezado dos veces, se usa el último valor de todos
        assertEquals("200.1.1.1", IpCliente.elegir(PROXY, List.of("1.2.3.4", "5.6.7.8, 200.1.1.1"), true));
    }

    @Test
    void aceptaIpv6() {
        assertEquals("2001:db8::1", IpCliente.elegir(PROXY, List.of("2001:db8::1"), true));
    }

    @Test
    void siElEncabezadoFaltaOEsRaroSeUsaLaConexion() {
        assertEquals(PROXY, IpCliente.elegir(PROXY, List.of(), true));
        assertEquals(PROXY, IpCliente.elegir(PROXY, List.of(" , "), true));
        assertEquals(PROXY, IpCliente.elegir(PROXY, List.of("hola<script>"), true));
        assertEquals(PROXY, IpCliente.elegir(PROXY, List.of("x".repeat(100)), true));
    }
}