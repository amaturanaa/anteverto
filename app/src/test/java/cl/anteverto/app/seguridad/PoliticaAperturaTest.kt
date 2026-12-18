package cl.anteverto.app.seguridad

import cl.anteverto.app.analisis.ExtractorUrl
import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.NivelRiesgo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoliticaAperturaTest {

    private fun decidir(mensaje: String): DecisionApertura {
        val r = MotorAnalisis.analizarMensaje(mensaje)
        return PoliticaApertura.decidir(r.links.first(), r.nivel)
    }

    // ---------- Seguros ----------

    @Test
    fun unSitioOficialSePuedeAbrirSinDobleConfirmacion() {
        val d = decidir("Revisa en https://www.sii.cl/servicios")
        assertTrue(d is DecisionApertura.Permitida)
        d as DecisionApertura.Permitida
        assertFalse(d.dobleConfirmacion)
        assertEquals("www.sii.cl", d.sitio)
        assertEquals("https://www.sii.cl/servicios", d.url)
    }

    @Test
    fun unSitioOficialSinHttpsSeAbreConHttps() {
        val d = decidir("Entra a http://www.tgr.cl") as DecisionApertura.Permitida
        assertTrue(d.url.startsWith("https://"))
    }

    @Test
    fun unSitioOficialEscritoSinEsquemaSeAbreConHttps() {
        val d = decidir("Revisa en www.bancoestado.cl") as DecisionApertura.Permitida
        assertEquals("https://www.bancoestado.cl", d.url)
    }

    // ---------- Peligrosos ----------

    @Test
    fun unLinkPeligrosoNuncaSeAbre() {
        assertTrue(decidir("BancoEstado: cuenta bloqueada. https://bancoestado.cl.verificar.xyz/login") is DecisionApertura.Bloqueada)
    }

    @Test
    fun enUnMensajePeligrosoNiElLinkOficialSeAbre() {
        val r = MotorAnalisis.analizarMensaje(
            "BancoEstado: su cuenta fue bloqueada. Desbloquee en https://bancoestado-seguro.top/login o visite https://www.bancoestado.cl"
        )
        assertEquals(NivelRiesgo.PELIGROSO, r.nivel)
        r.links.forEach { assertTrue(PoliticaApertura.decidir(it, r.nivel) is DecisionApertura.Bloqueada) }
    }

    @Test
    fun losSmsRealesDeEstafaNoSeAbren() {
        assertTrue(decidir("Blue Express: No pudimos confirmar tu direccion. https://bit.ly/4s2HwAu") is DecisionApertura.Bloqueada)
        assertTrue(decidir("TGR:Su vehiculo tiene infracciones. Informacion en https://bit.ly/4wZYEb3?rrvy") is DecisionApertura.Bloqueada)
    }

    // ---------- Links que esconden el destino ----------

    @Test
    fun unAcortadorNoSeAbreAunqueElMensajeParezcaInofensivo() {
        assertTrue(decidir("mira esto https://bit.ly/abc123") is DecisionApertura.Bloqueada)
        assertTrue(decidir("mira esto tinyurl.com/xyz") is DecisionApertura.Bloqueada)
    }

    @Test
    fun unaIpNoSeAbre() {
        assertTrue(decidir("hola http://45.12.8.9/pagina") is DecisionApertura.Bloqueada)
    }

    // ---------- Sospechosos ----------

    @Test
    fun unSitioSospechosoPideDobleConfirmacion() {
        val d = decidir("Mira esta receta http://recetas-abuela.xyz/pan") as DecisionApertura.Permitida
        assertTrue(d.dobleConfirmacion)
        assertNotNull(d.advertencia)
        assertEquals("http://recetas-abuela.xyz/pan", d.url)   // a un sitio no oficial no se le cambia el esquema
    }

    @Test
    fun unSitioNoOficialSinSenalesAvisaQueNoEsOficial() {
        val d = decidir("Mira esta receta http://recetas-de-la-abuela.com/pan") as DecisionApertura.Permitida
        assertFalse(d.dobleConfirmacion)
        assertNotNull(d.advertencia)
    }

    @Test
    fun unSitioOficialNoMuestraAdvertencia() {
        val d = decidir("Revisa en https://www.sii.cl") as DecisionApertura.Permitida
        assertNull(d.advertencia)
    }

    // ---------- Reconstrucción del link ----------

    @Test
    fun noSeAceptanEsquemasPeligrosos() {
        val base = ExtractorUrl.analizar("https://www.sii.cl/x")!!
        listOf("javascript://www.sii.cl/x", "intent://www.sii.cl/x", "file://www.sii.cl/x", "content://www.sii.cl/x")
            .forEach { assertNull(PoliticaApertura.construirUrlSegura(base.copy(original = it), forzarHttps = false)) }
    }

    @Test
    fun unLinkDemasiadoLargoNoSeAbre() {
        val largo = "https://www.sii.cl/" + "a".repeat(3000)
        val u = ExtractorUrl.analizar(largo)!!
        assertNull(PoliticaApertura.construirUrlSegura(u, forzarHttps = true))
    }

    @Test
    fun unaRutaConEspaciosOCaracteresRarosNoSeAbre() {
        val base = ExtractorUrl.analizar("https://www.sii.cl/x")!!
        assertNull(PoliticaApertura.construirUrlSegura(base.copy(ruta = "/hola mundo"), forzarHttps = true))
        assertNull(PoliticaApertura.construirUrlSegura(base.copy(ruta = "/a\u0000b"), forzarHttps = true))
        assertNull(PoliticaApertura.construirUrlSegura(base.copy(ruta = "evil.com"), forzarHttps = true))
    }
}