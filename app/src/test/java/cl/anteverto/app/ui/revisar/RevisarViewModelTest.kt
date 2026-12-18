package cl.anteverto.app.ui.revisar

import cl.anteverto.app.analisis.NivelRiesgo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RevisarViewModelTest {

    @Test
    fun revisarSinTextoMuestraUnAviso() {
        val vm = RevisarViewModel()
        vm.revisar()
        assertNotNull(vm.aviso)
        assertNull(vm.resultado)
    }

    @Test
    fun revisarUnSmsDeEstafaDaPeligroso() {
        val vm = RevisarViewModel()
        vm.cambiarTexto("Tiene una multa pendiente por TAG. Pague en pasastesintag-cl.xyz/pago")
        vm.revisar()
        assertEquals(NivelRiesgo.PELIGROSO, vm.resultado!!.nivel)
        assertNull(vm.aviso)
    }

    @Test
    fun cambiarElTextoBorraElResultadoAnterior() {
        val vm = RevisarViewModel()
        vm.cambiarTexto("https://www.bancoestado.cl")
        vm.revisar()
        assertNotNull(vm.resultado)
        vm.cambiarTexto("otro texto")
        assertNull(vm.resultado)
    }

    @Test
    fun pegarSinNadaCopiadoMuestraUnAviso() {
        val vm = RevisarViewModel()
        vm.pegar(null)
        assertNotNull(vm.aviso)
        vm.pegar("   ")
        assertNotNull(vm.aviso)
    }

    @Test
    fun pegarPoneElTextoCopiado() {
        val vm = RevisarViewModel()
        vm.pegar("https://bit.ly/abc")
        assertEquals("https://bit.ly/abc", vm.texto)
    }

    @Test
    fun limpiarDejaTodoVacio() {
        val vm = RevisarViewModel()
        vm.cambiarTexto("algo")
        vm.revisar()
        vm.limpiar()
        assertEquals("", vm.texto)
        assertNull(vm.resultado)
        assertNull(vm.aviso)
    }
}