package cl.anteverto.app.remoto

import cl.anteverto.app.analisis.ExtractorUrl
import cl.anteverto.app.analisis.MotorAnalisis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreparadorUrlsTest {

    @Test
    fun alServidorNoLeLleganLosParametros() {
        val u = ExtractorUrl.analizar("https://pago-falso.xyz/cliente?rut=11111111-1&token=abc#datos")!!
        assertEquals("https://pago-falso.xyz/cliente", PreparadorUrls.paraServidor(u))
    }

    @Test
    fun unLinkSinEsquemaSeEnviaConHttps() {
        val u = ExtractorUrl.analizar("bit.ly/abc")!!
        assertEquals("https://bit.ly/abc", PreparadorUrls.paraServidor(u))
    }

    @Test
    fun losSitiosOficialesNoSeEnvian() {
        val r = MotorAnalisis.analizarMensaje("Revisa en https://www.sii.cl y en https://bit.ly/abc")
        assertEquals(listOf("https://bit.ly/abc"), PreparadorUrls.urlsARevisar(r))
    }

    @Test
    fun nuncaSeEnviaElMensaje() {
        val r = MotorAnalisis.analizarMensaje("Su RUT 11.111.111-1 tiene una deuda. Pague en https://bit.ly/abc")
        val enviadas = PreparadorUrls.urlsARevisar(r)
        assertTrue(enviadas.none { it.contains("RUT") || it.contains("11.111.111") })
    }

    @Test
    fun seEnvianComoMaximoCincoLinks() {
        val texto = (1..10).joinToString(" ") { "https://sitio$it.xyz/a" }
        assertEquals(PreparadorUrls.MAXIMO_LINKS, PreparadorUrls.urlsARevisar(MotorAnalisis.analizarMensaje(texto)).size)
    }

    @Test
    fun unMensajeSinLinksNoEnviaNada() {
        assertFalse(PreparadorUrls.urlsARevisar(MotorAnalisis.analizarMensaje("Hola, ¿cómo estás?")).isNotEmpty())
    }
}