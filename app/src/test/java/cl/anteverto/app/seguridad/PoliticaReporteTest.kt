package cl.anteverto.app.seguridad

import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.remoto.EstadoReporte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PoliticaReporteTest {

    private fun primerLink(mensaje: String): ResultadoLink =
        MotorAnalisis.analizarMensaje(mensaje).links.first()

    @Test
    fun unLinkPeligrosoSeReportaSinParametros() {
        val link = primerLink("Tiene una multa pendiente por TAG. Pague en pasastesintag-cl.xyz/pago?rut=11111111-1")
        assertEquals("https://pasastesintag-cl.xyz/pago", PoliticaReporte.urlAReportar(link))
    }

    @Test
    fun unSitioOficialNoSeReporta() {
        assertNull(PoliticaReporte.urlAReportar(primerLink("Revisa en https://www.sii.cl")))
    }

    @Test
    fun unAcortadorSinDestinoNoSeReporta() {
        assertNull(PoliticaReporte.urlAReportar(primerLink("Su paquete está retenido: https://bit.ly/abc123")))
    }

    @Test
    fun unAcortadorConDestinoReportaElDestino() {
        val link = primerLink("Su paquete está retenido: https://bit.ly/abc123")
            .copy(destinoReal = "https://www.tgrcl.cc/devolucion?id=99")
        assertEquals("https://www.tgrcl.cc/devolucion", PoliticaReporte.urlAReportar(link))
    }

    @Test
    fun unAcortadorQueLlevaAUnSitioOficialNoSeReporta() {
        val link = primerLink("Mira esto: https://tinyurl.com/c8bsmbtf")
            .copy(destinoReal = "https://www.sii.cl/")
        assertNull(PoliticaReporte.urlAReportar(link))
    }

    @Test
    fun sitioVisibleMuestraElNombreSinWww() {
        assertEquals("tgrcl.cc", PoliticaReporte.sitioVisible("https://www.tgrcl.cc/devolucion"))
    }

    @Test
    fun laPaginaDeGoogleLlevaElLinkCodificado() {
        assertEquals(
            "https://safebrowsing.google.com/safebrowsing/report_phish/?hl=es&url=https%3A%2F%2Ftgrcl.cc%2Fpago",
            PoliticaReporte.paginaGoogle("https://tgrcl.cc/pago")
        )
    }

    @Test
    fun losCodigosDelServidorSeTraducenBien() {
        assertEquals(EstadoReporte.ENVIADO, EstadoReporte.desdeCodigo(202))
        assertEquals(EstadoReporte.DEMASIADOS, EstadoReporte.desdeCodigo(429))
        assertEquals(EstadoReporte.ERROR, EstadoReporte.desdeCodigo(400))
        assertEquals(EstadoReporte.ERROR, EstadoReporte.desdeCodigo(500))
    }
}