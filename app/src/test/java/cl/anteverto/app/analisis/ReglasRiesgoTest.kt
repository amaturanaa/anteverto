package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasRiesgoTest {

    /** Atajo: devuelve solo las reglas que se cumplieron para un link. */
    private fun reglasDe(link: String): Set<Regla> =
        ReglasRiesgo.evaluarUrl(ExtractorUrl.analizar(link)!!).map { it.regla }.toSet()

    private fun reglasDelTexto(texto: String): Set<Regla> =
        ReglasRiesgo.evaluarTexto(texto).map { it.regla }.toSet()

    // ---------- Links normales: sin señales ----------

    @Test
    fun unSitioOficialConHttpsNoTieneSenales() {
        assertTrue(reglasDe("https://www.bancoestado.cl").isEmpty())
        assertTrue(reglasDe("https://www.google.com/maps").isEmpty())
    }

    // ---------- Reglas del link ----------

    @Test
    fun detectaIp() {
        assertTrue(Regla.USA_IP in reglasDe("http://45.12.8.199/inicio"))
    }

    @Test
    fun detectaElTrucoDeLaArroba() {
        assertTrue(Regla.TRUCO_ARROBA in reglasDe("https://bancoestado.cl@malo.top"))
    }

    @Test
    fun detectaLetrasDeOtroAlfabeto() {
        assertTrue(Regla.LETRAS_DE_OTRO_ALFABETO in reglasDe("https://bancoеstado.cl"))
    }

    @Test
    fun detectaLinksAcortados() {
        assertTrue(Regla.LINK_ACORTADO in reglasDe("https://bit.ly/3xYz9"))
        assertTrue(Regla.LINK_ACORTADO in reglasDe("tinyurl.com/abc"))
    }

    @Test
    fun detectaExtensionesSospechosas() {
        assertTrue(Regla.EXTENSION_SOSPECHOSA in reglasDe("https://pagos-chile.top"))
        assertTrue(Regla.EXTENSION_SOSPECHOSA in reglasDe("https://beneficios.xyz"))
        assertFalse(Regla.EXTENSION_SOSPECHOSA in reglasDe("https://www.duoc.cl"))
    }

    @Test
    fun detectaSitiosDeApuestas() {
        assertTrue(Regla.SITIO_DE_APUESTAS in reglasDe("https://mega-casino-chile.com"))
        assertTrue(Regla.SITIO_DE_APUESTAS in reglasDe("https://ganamos.bet/registro"))
    }

    @Test
    fun detectaQueNoUsaHttps() {
        assertTrue(Regla.SIN_HTTPS in reglasDe("http://pagina.cl"))
        assertTrue(Regla.SIN_HTTPS in reglasDe("pagina.cl"))
    }

    @Test
    fun detectaMuchosSubdominios() {
        assertTrue(Regla.MUCHOS_SUBDOMINIOS in reglasDe("https://bancoestado.cl.clientes.login.verificar.xyz"))
    }

    @Test
    fun detectaLinksMuyLargos() {
        val largo = "https://ejemplo.com/" + "a".repeat(100)
        assertTrue(Regla.LINK_MUY_LARGO in reglasDe(largo))
    }

    @Test
    fun detectaPalabrasDeEstafaEnElLink() {
        assertTrue(Regla.PALABRAS_DE_ESTAFA_EN_LINK in reglasDe("https://cl-servicios.com/verificar-clave"))
        assertTrue(Regla.PALABRAS_DE_ESTAFA_EN_LINK in reglasDe("https://chile-tag.com/pago-multa"))
    }

    // ---------- Reglas del texto ----------

    @Test
    fun analizaUnSmsDeTagFalso() {
        val sms = "Tiene una multa pendiente por circular sin TAG. Pague hoy mismo para evitar recargos."
        val reglas = reglasDelTexto(sms)
        assertTrue(Regla.COBRO_O_DEUDA in reglas)
        assertTrue(Regla.URGENCIA in reglas)
    }

    @Test
    fun analizaUnSmsQuePideDatos() {
        val sms = "BancoEstado: su cuenta fue BLOQUEADA. Ingrese su clave y código para desbloquearla."
        val reglas = reglasDelTexto(sms)
        assertTrue(Regla.PIDE_DATOS_PERSONALES in reglas)
        assertTrue(Regla.URGENCIA in reglas)
    }

    @Test
    fun analizaUnSmsDePuntosPorCaducar() {
        val reglas = reglasDelTexto("Entel: Tus puntos (69.860) están por caducar, canjéalos por regalos.")
        assertTrue(Regla.PREMIO_O_BENEFICIO in reglas)
        assertTrue(Regla.URGENCIA in reglas)
    }

    @Test
    fun analizaUnSmsDeCasino() {
        val reglas = reglasDelTexto("¡Recibe 100 giros gratis y bono de bienvenida en el mejor casino!")
        assertTrue(Regla.APUESTAS_EN_MENSAJE in reglas)
    }

    @Test
    fun unMensajeNormalNoTieneSenales() {
        assertTrue(reglasDelTexto("Hola mamá, llego a las 8. ¿Compro pan?").isEmpty())
        assertTrue(reglasDelTexto("Me compré una pintura para la pieza").isEmpty())   // "pin" no es "pintura"
    }

    @Test
    fun cadaReglaCuentaUnaSolaVez() {
        val senales = ReglasRiesgo.evaluarTexto("Pague la multa. Pague la deuda. Pague el cobro.")
        assertEquals(1, senales.count { it.regla == Regla.COBRO_O_DEUDA })
    }

    @Test
    fun quitaTildes() {
        assertEquals("contrasena ultimo", ReglasRiesgo.sinTildes("contraseña último"))
    }
}