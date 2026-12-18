package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListaBlancaTest {

    @Test
    fun encuentraUnDominioOficial() {
        val resultado = ListaBlanca.buscar("bancoestado.cl")
        assertNotNull(resultado)
        assertEquals("BancoEstado", resultado!!.nombre)
        assertEquals(Categoria.BANCO, resultado.categoria)
    }

    @Test
    fun aceptaMayusculasYWww() {
        assertTrue(ListaBlanca.esOficial("WWW.BancoEstado.CL"))
        assertTrue(ListaBlanca.esOficial("  correos.cl  "))
    }

    @Test
    fun encuentraDominiosDeGobiernoConGobCl() {
        assertEquals("ChileAtiende", ListaBlanca.buscar("chileatiende.gob.cl")?.nombre)
        assertEquals(Categoria.BENEFICIOS_SOCIALES, ListaBlanca.buscar("ips.gob.cl")?.categoria)
    }

    @Test
    fun incluyeLasInstitucionesMasSuplantadasEnChile() {
        assertTrue(ListaBlanca.esOficial("aduana.cl"))
        assertTrue(ListaBlanca.esOficial("pasastesintag.cl"))
        assertTrue(ListaBlanca.esOficial("fonasa.cl"))
        assertTrue(ListaBlanca.esOficial("cmfchile.cl"))
        assertTrue(ListaBlanca.esOficial("scj.gob.cl"))
        assertTrue(ListaBlanca.esOficial("aportefamiliar.cl"))
    }

    @Test
    fun losCasinosEstanEnSuCategoria() {
        val casinos = ListaBlanca.porCategoria(Categoria.JUEGOS_DE_AZAR).map { it.dominio }
        assertTrue("enjoy.cl" in casinos)
        assertTrue("marinadelsol.cl" in casinos)
        assertTrue("dreams.cl" in casinos)
    }

    @Test
    fun noReconoceDominiosFalsos() {
        assertNull(ListaBlanca.buscar("bancoestado-seguro.com"))
        assertFalse(ListaBlanca.esOficial("bancoestad0.cl"))
        assertFalse(ListaBlanca.esOficial("verificar.xyz"))
        assertFalse(ListaBlanca.esOficial("monticello-casino-online.com"))
        assertFalse(ListaBlanca.esOficial("pagatag-chile.top"))
    }

    @Test
    fun noHayDominiosRepetidos() {
        val dominios = ListaBlanca.dominios.map { it.dominio }
        assertEquals(dominios.size, dominios.toSet().size)
    }

    @Test
    fun todosLosDominiosEstanEnMinusculasYSinWww() {
        ListaBlanca.dominios.forEach {
            assertEquals(it.dominio.lowercase(), it.dominio)
            assertFalse(it.dominio.startsWith("www."))
        }
    }

    @Test
    fun todasLasPalabrasClaveEstanEnMinusculas() {
        ListaBlanca.dominios.flatMap { it.palabrasClave }.forEach {
            assertEquals(it.lowercase(), it)
        }
    }
}