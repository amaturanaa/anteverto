package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorAnalisisTest {

    private fun nivelDe(link: String): NivelRiesgo = MotorAnalisis.analizarLink(link)!!.nivel

    // ---------- Estafas reales en Chile (basadas en alertas 2025-2026) ----------

    @Test
    fun smsDeCorreosConTasasDeAduanaEsPeligroso() {
        val sms = "Correos Chile: su paquete sigue retenido en aduanas por impago de las tasas (1290CLP). " +
                "Puede pagarlas en https://correoschile-tasas.top/pago"
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertEquals(NivelRiesgo.PELIGROSO, resultado.nivel)
        assertEquals("Correos de Chile", resultado.links.first().imitacion!!.marca.nombre)
    }

    @Test
    fun smsDeMultaTagEsPeligroso() {
        val sms = "Tiene una multa pendiente por circular sin TAG. Pague hoy en pasastesintag-cl.xyz/pago"
        assertEquals(NivelRiesgo.PELIGROSO, MotorAnalisis.analizarMensaje(sms).nivel)
    }

    @Test
    fun smsDePuntosPorCaducarEsPeligroso() {
        val sms = "Entel: Tus puntos (69.860) están por caducar, canjéalos en https://entel-puntos.shop"
        assertEquals(NivelRiesgo.PELIGROSO, MotorAnalisis.analizarMensaje(sms).nivel)
    }

    @Test
    fun smsDeBonoFalsoEsPeligroso() {
        val sms = "Gobierno de Chile entrega nuevo bono mujeres de 100.000 pesos. Postula en https://chile.bonomujer.org"
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertTrue(resultado.nivel != NivelRiesgo.SEGURO)
    }

    @Test
    fun casinoOnlineFalsoEsPeligroso() {
        val sms = "Monticello te regala 100 giros gratis. Juega en https://monticello-casino.bet"
        assertEquals(NivelRiesgo.PELIGROSO, MotorAnalisis.analizarMensaje(sms).nivel)
    }

    @Test
    fun ipEsPeligrosa() {
        assertEquals(NivelRiesgo.PELIGROSO, nivelDe("http://45.12.8.199/login"))
    }

    @Test
    fun trucoDeLaArrobaConMarcaEsPeligroso() {
        // Aunque empieza con "bancoestado.cl", el sitio real es malo.top
        val resultado = MotorAnalisis.analizarLink("https://bancoestado.cl@malo.top/clave")!!
        assertFalse(resultado.esOficial)
        assertEquals(NivelRiesgo.PELIGROSO, resultado.nivel)
    }

    // ---------- Sitios oficiales ----------

    @Test
    fun sitioOficialEsSeguro() {
        val resultado = MotorAnalisis.analizarLink("https://www.bancoestado.cl/personas")!!
        assertTrue(resultado.esOficial)
        assertEquals(NivelRiesgo.SEGURO, resultado.nivel)
        assertTrue(resultado.titulo.contains("BancoEstado"))
    }

    @Test
    fun ningunSitioOficialSaleComoPeligroso() {
        ListaBlanca.dominios.forEach {
            val resultado = MotorAnalisis.analizarLink("https://www.${it.dominio}")!!
            assertEquals(NivelRiesgo.SEGURO, resultado.nivel)
            assertTrue(resultado.esOficial)
        }
    }

    @Test
    fun linkOficialDentroDeUnSmsEsSeguro() {
        val sms = "Revisa tu Aporte Familiar en https://www.aportefamiliar.cl"
        assertEquals(NivelRiesgo.SEGURO, MotorAnalisis.analizarMensaje(sms).nivel)
    }

    // ---------- Casos intermedios ----------

    @Test
    fun linkAcortadoEsSospechoso() {
        assertEquals(NivelRiesgo.SOSPECHOSO, nivelDe("https://bit.ly/3xYz9"))
    }

    @Test
    fun sitioDesconocidoSinSenalesEsSeguroPeroConConsejo() {
        val resultado = MotorAnalisis.analizarLink("https://www.google.com")!!
        assertEquals(NivelRiesgo.SEGURO, resultado.nivel)
        assertFalse(resultado.esOficial)
        assertTrue(resultado.consejo.contains("No conocemos este sitio"))
    }

    @Test
    fun unTextoEstafadorHaceSospechosoUnLinkDesconocido() {
        val sms = "URGENTE: su cuenta fue bloqueada. Ingrese su clave en https://www.ejemplo.com"
        assertEquals(NivelRiesgo.SOSPECHOSO, MotorAnalisis.analizarMensaje(sms).nivel)
    }

    @Test
    fun losMotivosEmpiezanPorLaImitacion() {
        val resultado = MotorAnalisis.analizarLink("https://bancoestado-seguro.top/login")!!
        assertTrue(resultado.motivos.first().contains("BancoEstado"))
        assertTrue(resultado.motivos.size > 1)
    }

    // ---------- Mensajes sin links ----------

    @Test
    fun mensajeEstafadorSinLinksEsSospechoso() {
        val sms = "BancoEstado: su cuenta fue BLOQUEADA. Responda con su clave y código urgente."
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertFalse(resultado.tieneLinks)
        assertEquals(NivelRiesgo.SOSPECHOSO, resultado.nivel)
    }

    @Test
    fun mensajeNormalSinLinksEsSeguro() {
        val resultado = MotorAnalisis.analizarMensaje("Hola mamá, llego a las 8. ¿Compro pan?")
        assertFalse(resultado.tieneLinks)
        assertEquals(NivelRiesgo.SEGURO, resultado.nivel)
    }

    @Test
    fun elMensajeTomaElNivelDelPeorLink() {
        val sms = "Entra a https://www.bancoestado.cl o a https://bancoestad0.cl"
        val resultado = MotorAnalisis.analizarMensaje(sms)
        assertEquals(2, resultado.links.size)
        assertEquals(NivelRiesgo.PELIGROSO, resultado.nivel)
    }

    @Test
    fun linkInvalidoDevuelveNull() {
        assertNull(MotorAnalisis.analizarLink("https://"))
    }
}