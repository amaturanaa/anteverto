package cl.anteverto.app.datos

import cl.anteverto.app.analisis.MotorAnalisis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ConvertidorHistorialTest {

    @Test
    fun unaEstafaSeGuardaComoPeligrosaConSuSitio() {
        val r = MotorAnalisis.analizarMensaje(
            "Blue Express: No pudimos confirmar tu direccion. Actualiza tus datos. https://bit.ly/4s2HwAu"
        )
        val e = ConvertidorHistorial.aEntrada(r, 1000L)
        assertEquals("PELIGROSO", e.nivel)
        assertEquals("bit.ly", e.sitio)
        assertEquals(1000L, e.fecha)
    }

    @Test
    fun unLinkOficialSeGuardaComoSeguro() {
        val e = ConvertidorHistorial.aEntrada(
            MotorAnalisis.analizarMensaje("TGR: revisa tus pagos en https://www.tgr.cl"), 0L
        )
        assertEquals("SEGURO", e.nivel)
        assertEquals("tgr.cl", e.sitio)
    }

    @Test
    fun unMensajeSinLinksSeGuardaSinSitio() {
        val e = ConvertidorHistorial.aEntrada(MotorAnalisis.analizarMensaje("Hola, ¿cómo estás?"), 0L)
        assertEquals(ConvertidorHistorial.SIN_LINK, e.sitio)
        assertEquals(0, e.cantidadLinks)
    }

    // Privacidad: nunca se guarda el link completo (podría traer códigos personales)
    @Test
    fun noSeGuardaElLinkCompleto() {
        val e = ConvertidorHistorial.aEntrada(
            MotorAnalisis.analizarMensaje("Pague aquí https://pago-falso.xyz/cliente/912345678?token=abc"), 0L
        )
        assertFalse(e.sitio.contains("/"))
        assertFalse(e.sitio.contains("912345678"))
        assertFalse(e.sitio.contains("token"))
    }
}