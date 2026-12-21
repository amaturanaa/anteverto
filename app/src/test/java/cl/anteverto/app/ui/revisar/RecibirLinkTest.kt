package cl.anteverto.app.ui.revisar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de los links que llegan cuando Anteverto es el navegador predeterminado.
 * Regla de seguridad: SOLO un sitio oficial y seguro se abre sin preguntar.
 */
class RecibirLinkTest {

    @Test
    fun unSitioOficialSeAbreSolo() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://www.sii.cl/")
        val link = vm.linkParaAbrirSolo
        assertNotNull(link)
        assertTrue(link!!.startsWith("https://"))
        assertTrue(link.contains("sii.cl"))
    }

    @Test
    fun unSitioOficialTambienMuestraElResultado() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://www.bancoestado.cl")
        assertNotNull(vm.resultado)
    }

    @Test
    fun unaEstafaNoSeAbreSola() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://pasastesintag-cl.xyz/pago")
        assertNull(vm.linkParaAbrirSolo)
        assertNotNull(vm.resultado)
    }

    @Test
    fun unLinkAcortadoNoSeAbreSolo() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://bit.ly/abc123")
        assertNull(vm.linkParaAbrirSolo)
    }

    @Test
    fun unSitioDesconocidoNoSeAbreSolo() {
        // Sin señales de estafa no significa que sea seguro: la persona decide
        val vm = RevisarViewModel()
        vm.recibirLink("https://www.ejemplo-tienda.com/ofertas")
        assertNull(vm.linkParaAbrirSolo)
        assertNotNull(vm.resultado)
    }

    @Test
    fun unLinkVacioMuestraUnAviso() {
        val vm = RevisarViewModel()
        vm.recibirLink("   ")
        assertNotNull(vm.aviso)
        assertNull(vm.linkParaAbrirSolo)
        assertEquals(1, vm.compartidos)
    }

    @Test
    fun despuesDeAbrirloNoSeVuelveAAbrir() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://www.sii.cl/")
        vm.linkAbierto()
        assertNull(vm.linkParaAbrirSolo)
    }

    @Test
    fun siLaPersonaEscribeOtraCosaSeCancelaLaApertura() {
        val vm = RevisarViewModel()
        vm.recibirLink("https://www.sii.cl/")
        vm.cambiarTexto("otro texto")
        assertNull(vm.linkParaAbrirSolo)
    }
}