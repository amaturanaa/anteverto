package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SMS de estafa reales recibidos en Chile entre agosto y diciembre de 2026.
 * (Los números de teléfono y de perfil se reemplazaron por números de ejemplo.)
 * Todos usan links acortados (bit.ly), así que el detector de imitaciones no
 * puede verlos: los detecta el texto del mensaje.
 */
class EstafasRealesTest {

    private fun nivelDe(sms: String): NivelRiesgo = MotorAnalisis.analizarMensaje(sms).nivel

    // ---------- Multas y cobros falsos ----------

    @Test
    fun tgrFalsaConInfraccionesEsPeligrosa() {
        val sms = "TGR:Su vehiculo tiene infracciones graves pendientes. Cobro judicial y suspension de " +
                "licencia si no cancela. Informacion en https://bit.ly/4wZYEb3?rrvy"
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertEquals(NivelRiesgo.PELIGROSO, resultado.nivel)
        // Debe explicar que dice ser de la Tesorería pero el link no es tgr.cl
        assertTrue(resultado.links.first().motivos.first().contains("tgr.cl"))
    }

    @Test
    fun multasSinCancelarEsPeligroso() {
        val sms = "Multas sin cancelar asociadas a su vehiculo. El recargo moratorio se aplica desde manana. " +
                "Pague hoy. Info: https://bit.ly/4qJSzy5?m54r"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    @Test
    fun municipalidadFalsaEsPeligrosa() {
        val sms = "Municipalidad: Notificacion urgente. Multas de transito sin pagar en su vehiculo. " +
                "Cobro coactivo inminente. : https://bit.ly/4qNFYtG?1mer"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    // ---------- Encomiendas falsas ----------

    @Test
    fun blueExpressFalsoEsPeligroso() {
        val sms = "Blue Express: No pudimos confirmar tu direccion. Actualiza tus datos para coordinar " +
                "una nueva entrega. https://bit.ly/4s2HwAu"
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertEquals(NivelRiesgo.PELIGROSO, resultado.nivel)
        assertTrue(resultado.links.first().motivos.first().contains("Blue Express"))
    }

    // ---------- Casinos ilegales ----------

    @Test
    fun casinoFortuneHorseEsPeligroso() {
        val sms = "NUEVA PLATAFORMA! Ya tienes CLP$3.000 de saldo y 50 giros en Fortune Horse por 24 horas. " +
                "Completa tu registro aqui: https://bit.ly/4rL7F6L"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    @Test
    fun casinoFortuneTigerEsPeligroso() {
        val sms = "Ya tienes CLP$3.000 de saldo y 50 giros disponibles en FORTUNE TIGER por 24 horas. " +
                "Completa tu registro: https://bit.ly/4j1wR5b"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    // ---------- Dinero "regalado" ----------

    @Test
    fun plataformaQueOtorgaDineroEsPeligrosa() {
        val sms = "ID:91234***678 La plataforma te ha otorgado 285 mil pesos. Puedes optar por reclamarlos " +
                "o intentar conseguir mas recompensas: https://bit.ly/4e9z6BU?Dg"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    @Test
    fun saldoAcreditadoEnPerfilEsPeligroso() {
        val sms = "Se acreditaron CLP$420.149 en el perfil 912345678. Retira o disfruta tu saldo como " +
                "prefieras. https://bit.ly/4tDGAn0"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    @Test
    fun transferenciaFalsaEsPeligrosa() {
        val sms = "El 19:36 se abono una transferencia de CLP$77.722 en tu cuenta 912345678. Puedes retirar " +
                "el dinero desde la app. https://bit.ly/4jykwH7"
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe(sms))
    }

    // ---------- Que no se marquen mensajes reales ----------

    @Test
    fun avisoRealDelBancoSinLinkNoEsPeligroso() {
        // Los bancos sí avisan transferencias por SMS, pero sin links
        val sms = "Se abonó una transferencia de $50.000 en tu cuenta. Saludos."
        assertEquals(NivelRiesgo.SEGURO, nivelDe(sms))
    }

    @Test
    fun palabrasComunesNoSeConfundenConMarcas() {
        assertNull(DetectorImitaciones.marcaMencionadaEnTexto("Claro que sí, nos vemos en París"))
        assertNull(DetectorImitaciones.marcaMencionadaEnTexto("Te mando los correos que me pediste"))
        assertNull(DetectorImitaciones.marcaMencionadaEnTexto("Hola, ¿cómo estás?"))
    }

    @Test
    fun reconoceInstitucionesNombradasEnElTexto() {
        assertEquals("tgr.cl", DetectorImitaciones.marcaMencionadaEnTexto("TGR: tiene deudas")?.dominio)
        assertEquals("blue.cl", DetectorImitaciones.marcaMencionadaEnTexto("Blue Express: tu envío")?.dominio)
        assertEquals("bancoestado.cl", DetectorImitaciones.marcaMencionadaEnTexto("BancoEstado informa")?.dominio)
    }

    @Test
    fun mensajeDeUnaInstitucionConSuLinkOficialEsSeguro() {
        val sms = "TGR: revisa tus pagos pendientes en https://www.tgr.cl"
        assertEquals(NivelRiesgo.SEGURO, nivelDe(sms))
    }
}