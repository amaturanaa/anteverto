package cl.anteverto.backend.seguridad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorUrlTest {

    @Test
    void aceptaUnLinkHttpsNormal() {
        UrlValidada u = ValidadorUrl.validar("https://www.sii.cl/servicios");
        assertEquals("https://www.sii.cl/servicios", u.url());
        assertEquals("www.sii.cl", u.host());
    }

    @Test
    void quitaLosParametrosYElFragmento() {
        UrlValidada u = ValidadorUrl.validar("https://pago-falso.xyz/cliente?rut=11111111-1&token=abc#datos");
        assertEquals("https://pago-falso.xyz/cliente", u.url());
    }

    @Test
    void agregaHttpsSiNoTraeEsquema() {
        assertEquals("https://www.tgr.cl/", ValidadorUrl.validar("www.tgr.cl").url());
    }

    @Test
    void unSitioConPuertoNoSeConfundeConUnEsquema() {
        assertEquals("www.sii.cl", ValidadorUrl.validar("www.sii.cl:443/x").host());
    }

    @Test
    void pasaElSitioAMinusculas() {
        assertEquals("www.bancoestado.cl", ValidadorUrl.validar("https://WWW.BancoEstado.CL").host());
    }

    @Test
    void rechazaEsquemasPeligrosos() {
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("javascript:alert(1)"));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("JavaScript:alert(1)"));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("file:///etc/passwd"));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("ftp://sitio.cl/archivo"));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("intent://sitio.cl"));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("mailto:alguien@sitio.cl"));
    }

    // Se bloquea por la regla correcta, no por accidente
    @Test
    void javascriptSeRechazaPorSerUnEsquemaNoPermitido() {
        UrlInvalidaException e = assertThrows(UrlInvalidaException.class,
                () -> ValidadorUrl.validar("javascript:alert(1)"));
        assertEquals("Solo se aceptan links http o https.", e.getMessage());
    }

    @Test
    void rechazaElTrucoDelArroba() {
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("https://bancoestado.cl@malo.top/login"));
    }

    @Test
    void rechazaVaciaNulaYConEspacios() {
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar(null));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("   "));
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("https://sitio.cl/hola mundo"));
    }

    @Test
    void rechazaUnaUrlDemasiadoLarga() {
        String larga = "https://sitio.cl/" + "a".repeat(3000);
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar(larga));
    }

    @Test
    void rechazaUnSitioSinPunto() {
        assertThrows(UrlInvalidaException.class, () -> ValidadorUrl.validar("http://localhost/admin"));
    }
}