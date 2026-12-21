package cl.anteverto.app.analisis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorImitacionesTest {

    /** Atajo: analiza el link y busca imitaciones. */
    private fun detectar(link: String): Imitacion? =
        DetectorImitaciones.detectar(ExtractorUrl.analizar(link)!!)

    // ---------- Sitios oficiales: nunca deben marcarse ----------

    @Test
    fun losSitiosOficialesNoSonImitaciones() {
        assertNull(detectar("https://www.bancoestado.cl"))
        assertNull(detectar("https://personas.bancoestado.cl/login"))
        assertNull(detectar("https://www.chileatiende.gob.cl/fichas"))
        assertNull(detectar("https://www.pasastesintag.cl"))
        assertNull(detectar("https://www.aduana.cl"))
    }

    @Test
    fun todaLaListaBlancaPasaSinFalsosPositivos() {
        ListaBlanca.dominios.forEach {
            assertNull(detectar("https://www.${it.dominio}/inicio"))
        }
    }

    @Test
    fun sitiosNormalesQueNoImitanANadie() {
        assertNull(detectar("https://www.google.com"))
        assertNull(detectar("https://www.instagram.com"))   // contiene "tag", pero no como palabra
        assertNull(detectar("https://www.intel.com"))        // parecido a "entel", pero muy corto
        assertNull(detectar("https://www.dreamstime.com"))   // contiene "dreams", pero no como palabra
        assertNull(detectar("https://www.biobiochile.cl/noticias"))
        assertNull(detectar("https://www.duoc.cl"))
        assertNull(detectar("https://www.cnnchile.com"))     // termina en "chile" igual que cmfchile.cl
        assertNull(detectar("https://www.claro.cl"))         // Claro & Cía., abogados (no es la telefónica)
    }

    // ---------- Imitaciones reales ----------

    @Test
    fun detectaNumerosEnVezDeLetras() {
        val resultado = detectar("https://bancoestad0.cl")!!
        assertEquals("bancoestado.cl", resultado.marca.dominio)
        assertEquals(TipoImitacion.CARACTERES_ENGANOSOS, resultado.tipo)
    }

    @Test
    fun detectaLetrasRusas() {
        val resultado = detectar("https://bancoеstado.cl")!!   // la "е" es rusa
        assertEquals("BancoEstado", resultado.marca.nombre)
        assertEquals(TipoImitacion.CARACTERES_ENGANOSOS, resultado.tipo)
    }

    @Test
    fun detectaMismaMarcaConOtraExtension() {
        val resultado = detectar("https://www.bancoestado.com/clave")!!
        assertEquals(TipoImitacion.OTRA_EXTENSION, resultado.tipo)
    }

    @Test
    fun detectaLaMarcaDentroDeOtroDominio() {
        assertEquals(TipoImitacion.MARCA_EN_DOMINIO, detectar("https://bancoestado-seguro.top")!!.tipo)
        assertEquals(TipoImitacion.MARCA_EN_DOMINIO, detectar("https://bancoestado.cl.verificar.xyz/login")!!.tipo)
        assertEquals("Pasaste sin TAG", detectar("pasastesintag-cl.xyz/pago")!!.marca.nombre)
        assertEquals("Correos de Chile", detectar("https://correoschile-pago.top/tasas")!!.marca.nombre)
        assertEquals("Servicio Nacional de Aduanas", detectar("https://aduana-chile.online/pago")!!.marca.nombre)
    }

    @Test
    fun detectaSiglaPegadaACl() {
        // Caso real: SMS falso de la TGR con el link tgrcl.cc
        val tgr = detectar("https://www.tgrcl.cc/cl")!!
        assertEquals("tgr.cl", tgr.marca.dominio)
        assertEquals(TipoImitacion.MARCA_EN_DOMINIO, tgr.tipo)
        assertEquals(TipoImitacion.MARCA_EN_DOMINIO, detectar("https://siichile.com")!!.tipo)
        assertEquals(TipoImitacion.MARCA_EN_DOMINIO, detectar("https://cltgr.top/pago")!!.tipo)
    }

    @Test
    fun detectaMarcaConGuionesYNumeros() {
        // "banco-estad0" → con guion y un cero
        val resultado = detectar("https://banco-estad0-clientes.site")!!
        assertEquals("BancoEstado", resultado.marca.nombre)
        assertEquals(TipoImitacion.CARACTERES_ENGANOSOS, resultado.tipo)
    }

    @Test
    fun detectaPalabrasCortasSoloComoPalabraCompleta() {
        assertEquals("Pasaste sin TAG", detectar("https://pago-tag.top")!!.marca.nombre)
        assertEquals("Bci", detectar("https://bci-clientes.xyz")!!.marca.nombre)
    }

    @Test
    fun detectaCasinosFalsos() {
        assertEquals("Dreams", detectar("https://monticello-casino-online.com")!!.marca.nombre)
        assertEquals("Enjoy", detectar("https://enjoy-casino.bet/bono")!!.marca.nombre)
    }

    @Test
    fun detectaDominiosCasiIguales() {
        val resultado = detectar("https://santanter.cl")!!
        assertEquals("Banco Santander", resultado.marca.nombre)
        assertEquals(TipoImitacion.DOMINIO_PARECIDO, resultado.tipo)
        assertEquals(TipoImitacion.DOMINIO_PARECIDO, detectar("https://chilexpres.cl")!!.tipo)
    }

    @Test
    fun detectaCopiasDeMarcasQueTerminanEnChile() {
        // Una letra distinta antes de "chile": sigue siendo una copia
        assertEquals("pdichile.cl", detectar("https://pdlchile.cl")!!.marca.dominio)
        assertEquals("cmfchile.cl", detectar("https://cmfchlle.cl")!!.marca.dominio)
        assertEquals("bancochile.cl", detectar("https://bancochle.cl")!!.marca.dominio)
    }

    @Test
    fun detectaLaMarcaEnLaRutaDeUnaIp() {
        val resultado = detectar("http://45.12.8.199/bancoestado/login")!!
        assertEquals("BancoEstado", resultado.marca.nombre)
        assertEquals(TipoImitacion.MARCA_EN_RUTA, resultado.tipo)
    }

    @Test
    fun elMensajeNombraAlSitioOficial() {
        val mensaje = detectar("https://bancoestado-seguro.top")!!.mensaje()
        assertTrue(mensaje.contains("BancoEstado"))
        assertTrue(mensaje.contains("bancoestado.cl"))
    }

    // ---------- Herramientas ----------

    @Test
    fun calculaLaDistanciaDeLevenshtein() {
        assertEquals(0, DetectorImitaciones.distanciaLevenshtein("sii", "sii"))
        assertEquals(1, DetectorImitaciones.distanciaLevenshtein("santanter", "santander"))
        assertEquals(1, DetectorImitaciones.distanciaLevenshtein("chilexpres", "chilexpress"))
        assertEquals(3, DetectorImitaciones.distanciaLevenshtein("", "abc"))
    }

    @Test
    fun normalizaNumerosYLetrasRaras() {
        assertEquals("bancoestado", DetectorImitaciones.normalizar("B4nc0estad0"))
        assertEquals("movistar", DetectorImitaciones.normalizar("rnovistar"))
    }
}