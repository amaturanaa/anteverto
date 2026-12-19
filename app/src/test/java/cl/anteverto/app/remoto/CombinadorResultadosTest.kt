package cl.anteverto.app.remoto

import cl.anteverto.app.analisis.MotorAnalisis
import cl.anteverto.app.analisis.NivelRiesgo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombinadorResultadosTest {

    private fun remoto(v: VeredictoRemoto, destino: String? = null, vararg motivos: String) =
        ResultadoRemoto(v, destino, motivos.toList())

    @Test
    fun siGoogleLoConoceElLinkPasaAPeligroso() {
        val local = MotorAnalisis.analizarMensaje("Mira esta receta https://recetas-de-la-abuela.com/pan")
        assertEquals(NivelRiesgo.SEGURO, local.nivel)

        val r = CombinadorResultados.combinar(local, mapOf(
            "https://recetas-de-la-abuela.com/pan" to remoto(VeredictoRemoto.AMENAZA_CONOCIDA, null, "Google lo tiene registrado como un sitio de engaño (phishing).")
        ))
        assertEquals(NivelRiesgo.PELIGROSO, r.nivel)
        assertEquals(NivelRiesgo.PELIGROSO, r.links.first().nivel)
        assertTrue(r.links.first().motivos.first().contains("phishing"))
        assertTrue(r.links.first().revisadoEnLinea)
    }

    // Regla de oro: lo de internet nunca baja el nivel
    @Test
    fun googleNoPuedeBajarUnPeligroso() {
        val local = MotorAnalisis.analizarMensaje("BancoEstado: cuenta bloqueada. https://bancoestado.cl.verificar.xyz/login")
        val r = CombinadorResultados.combinar(local, mapOf(
            "https://bancoestado.cl.verificar.xyz/login" to remoto(VeredictoRemoto.SIN_AMENAZAS_CONOCIDAS)
        ))
        assertEquals(NivelRiesgo.PELIGROSO, r.nivel)
        assertEquals(NivelRiesgo.PELIGROSO, r.links.first().nivel)
    }

    @Test
    fun elDestinoRealDeUnAcortadoTambienSeRevisa() {
        val local = MotorAnalisis.analizarMensaje("mira esto https://bit.ly/abc")
        val r = CombinadorResultados.combinar(local, mapOf(
            "https://bit.ly/abc" to remoto(VeredictoRemoto.SIN_AMENAZAS_CONOCIDAS, "https://bancoestado-seguro.top/login")
        ))
        val link = r.links.first()
        assertEquals("https://bancoestado-seguro.top/login", link.destinoReal)
        assertEquals(NivelRiesgo.PELIGROSO, link.nivel)   // el destino imita a BancoEstado
        assertEquals(NivelRiesgo.PELIGROSO, r.nivel)
    }

    @Test
    fun sinRespuestaDelServidorQuedaIgual() {
        val local = MotorAnalisis.analizarMensaje("mira esto https://bit.ly/abc")
        assertEquals(local, CombinadorResultados.combinar(local, emptyMap()))
    }

    @Test
    fun noRevisadoNoMarcaComoRevisadoEnLinea() {
        val local = MotorAnalisis.analizarMensaje("mira esto https://bit.ly/abc")
        val r = CombinadorResultados.combinar(local, mapOf("https://bit.ly/abc" to remoto(VeredictoRemoto.NO_REVISADO)))
        assertFalse(r.links.first().revisadoEnLinea)
        assertNull(r.links.first().destinoReal)
    }

    @Test
    fun unVeredictoDesconocidoCuentaComoNoRevisado() {
        assertEquals(VeredictoRemoto.NO_REVISADO, VeredictoRemoto.desde("ALGO_NUEVO"))
        assertEquals(VeredictoRemoto.NO_REVISADO, VeredictoRemoto.desde(null))
        assertEquals(VeredictoRemoto.AMENAZA_CONOCIDA, VeredictoRemoto.desde("AMENAZA_CONOCIDA"))
    }

    @Test
    fun unLinkPeligrosoPorGoogleNoSePuedeAbrir() {
        val local = MotorAnalisis.analizarMensaje("Mira esta receta https://recetas-de-la-abuela.com/pan")
        val r = CombinadorResultados.combinar(local, mapOf(
            "https://recetas-de-la-abuela.com/pan" to remoto(VeredictoRemoto.AMENAZA_CONOCIDA)
        ))
        val decision = cl.anteverto.app.seguridad.PoliticaApertura.decidir(r.links.first(), r.nivel)
        assertTrue(decision is cl.anteverto.app.seguridad.DecisionApertura.Bloqueada)
    }
}