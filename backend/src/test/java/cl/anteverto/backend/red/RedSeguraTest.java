package cl.anteverto.backend.red;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedSeguraTest {

    private static InetAddress ip(String texto) throws UnknownHostException {
        return InetAddress.getByName(texto); // con una IP escrita no se consulta DNS
    }

    @Test
    void lasIpsInternasNoSonPublicas() throws Exception {
        String[] internas = {
                "127.0.0.1",        // el mismo servidor
                "10.1.1.1", "172.16.0.1", "192.168.1.1", // redes privadas
                "169.254.169.254",  // metadatos de la nube (robo de credenciales)
                "100.64.0.1",       // red del proveedor
                "0.0.0.0", "224.0.0.1", "255.255.255.255",
                "::1", "fd00::1", "fe80::1", "::ffff:10.0.0.1"
        };
        for (String i : internas) {
            assertFalse(RedSegura.esIpPublica(ip(i)), i);
        }
    }

    @Test
    void lasIpsDeInternetSonPublicas() throws Exception {
        assertTrue(RedSegura.esIpPublica(ip("8.8.8.8")));
        assertTrue(RedSegura.esIpPublica(ip("67.199.248.10")));
        assertTrue(RedSegura.esIpPublica(ip("2606:4700::1111")));
    }

    @Test
    void siUnaSolaIpEsInternaElSitioNoEsPublico() {
        RedSegura.Resolutor mezclado = h -> new InetAddress[]{ip("8.8.8.8"), ip("10.0.0.1")};
        assertFalse(RedSegura.hostEsPublico("bit.ly", mezclado));
    }

    @Test
    void siNoSePuedeResolverNoEsPublico() {
        RedSegura.Resolutor falla = h -> { throw new UnknownHostException(h); };
        assertFalse(RedSegura.hostEsPublico("bit.ly", falla));
        assertFalse(RedSegura.hostEsPublico("bit.ly", h -> new InetAddress[0]));
    }

    @Test
    void reconoceLosAcortadoresYSusSubdominios() {
        assertTrue(Acortadores.esAcortador("bit.ly"));
        assertTrue(Acortadores.esAcortador("www.bit.ly"));
        assertFalse(Acortadores.esAcortador("notbit.ly"));
        assertFalse(Acortadores.esAcortador("bit.ly.malo.xyz"));
        assertFalse(Acortadores.esAcortador(null));
    }
}