package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractorUrlTest {

    // ---------- Extraer links de un texto ----------

    @Test
    fun extraeElLinkDeUnSmsReal() {
        val sms = "Correos Chile: su paquete sigue retenido en aduanas por impago de las tasas. " +
                "Puede pagarlas en https://correoschile-pago.top/tasas."
        assertEquals(listOf("https://correoschile-pago.top/tasas"), ExtractorUrl.extraerUrls(sms))
    }

    @Test
    fun extraeLinksSinHttp() {
        val sms = "Tiene una multa por circular sin TAG. Pague en pasastesintag-cl.xyz/pago hoy"
        assertEquals(listOf("pasastesintag-cl.xyz/pago"), ExtractorUrl.extraerUrls(sms))
    }

    @Test
    fun extraeLinksConWww() {
        assertEquals(listOf("www.bancoestado.cl"), ExtractorUrl.extraerUrls("Entra a www.bancoestado.cl, por favor"))
    }

    @Test
    fun extraeVariosLinksSinRepetir() {
        val texto = "Mira bit.ly/abc123 y también https://bit.ly/abc123 y bit.ly/abc123"
        assertEquals(listOf("bit.ly/abc123", "https://bit.ly/abc123"), ExtractorUrl.extraerUrls(texto))
    }

    @Test
    fun noConfundeTextoNormalConLinks() {
        assertTrue(ExtractorUrl.extraerUrls("Hola mamá, nos vemos a las 3.30 donde la Sra.Juana").isEmpty())
        assertTrue(ExtractorUrl.extraerUrls("Te transferí $1.500.000 ayer").isEmpty())
    }

    @Test
    fun noTomaElDominioDeUnCorreoElectronico() {
        assertTrue(ExtractorUrl.extraerUrls("Escríbeme a juan@gmail.com").isEmpty())
    }

    // ---------- Separar el link en partes ----------

    @Test
    fun obtieneElDominioRealDetrasDeUnSubdominioEnganoso() {
        val url = ExtractorUrl.analizar("https://bancoestado.cl.verificar.xyz/login")!!
        assertEquals("bancoestado.cl.verificar.xyz", url.host)
        assertEquals("verificar.xyz", url.dominioRegistrable)
        assertEquals("/login", url.ruta)
        assertEquals(2, url.cantidadSubdominios) // "bancoestado" y "cl"
    }

    @Test
    fun respetaLosDominiosGobCl() {
        assertEquals("chileatiende.gob.cl", ExtractorUrl.analizar("https://www.chileatiende.gob.cl/fichas")!!.dominioRegistrable)
        assertEquals("ips.gob.cl", ExtractorUrl.dominioRegistrable("ips.gob.cl"))
    }

    @Test
    fun detectaElTrucoDeLaArroba() {
        val url = ExtractorUrl.analizar("https://bancoestado.cl@malo.top/clave")!!
        assertTrue(url.tieneArroba)
        assertEquals("malo.top", url.dominioRegistrable)
    }

    @Test
    fun detectaIp() {
        val url = ExtractorUrl.analizar("http://45.12.8.199/bancoestado")!!
        assertTrue(url.esIp)
        assertFalse(url.esHttps)
        assertEquals("45.12.8.199", url.dominioRegistrable)
    }

    @Test
    fun detectaLetrasDeOtrosAlfabetos() {
        // La "е" de "bancoеstado" es una letra rusa, no una "e" normal
        val url = ExtractorUrl.analizar("https://bancoеstado.cl")!!
        assertTrue(url.tienePunycode)
        assertTrue(url.dominioRegistrable.startsWith("xn--"))
    }

    @Test
    fun quitaPuertoYMayusculas() {
        val url = ExtractorUrl.analizar("HTTPS://WWW.BancoEstado.CL:443/Personas")!!
        assertTrue(url.esHttps)
        assertEquals("bancoestado.cl", url.dominioRegistrable)
        assertEquals("/Personas", url.ruta)
        assertEquals(0, url.cantidadSubdominios)
    }

    @Test
    fun elDominioRealCoincideConLaListaBlanca() {
        val oficial = ExtractorUrl.analizar("https://www.sii.cl/servicios_online")!!
        val falso = ExtractorUrl.analizar("https://sii.cl-devolucion.com")!!
        assertNotNull(ListaBlanca.buscar(oficial.dominioRegistrable))
        assertNull(ListaBlanca.buscar(falso.dominioRegistrable))
    }

    @Test
    fun descartaLinksInvalidos() {
        assertNull(ExtractorUrl.analizar("https://"))
        assertNull(ExtractorUrl.analizar("   "))
        assertNull(ExtractorUrl.analizar("http://localhost/algo"))
    }
}