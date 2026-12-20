package cl.anteverto.app.seguridad

import cl.anteverto.app.analisis.ExtractorUrl
import cl.anteverto.app.analisis.ListaBlanca
import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.analisis.ReglasRiesgo
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.remoto.PreparadorUrls
import java.net.URLEncoder

/**
 * Decide si un link se puede reportar y QUÉ se reporta.
 *
 * Reglas:
 *  1. Solo links sospechosos o peligrosos (nunca los seguros ni los oficiales).
 *  2. Si era un link acortado, se reporta el sitio al que lleva, no el acortador.
 *     Si no se sabe a dónde lleva, no se puede reportar.
 *  3. Si el destino es un sitio oficial (ej. TinyURL que lleva a sii.cl), no se reporta.
 *  4. Privacidad: se envía la URL limpia, sin ?parámetros ni #fragmento
 *     (el servidor además guarda solo el dominio).
 */
object PoliticaReporte {

    private const val PAGINA_GOOGLE = "https://safebrowsing.google.com/safebrowsing/report_phish/"

    /** @return la URL limpia que se puede reportar, o null si este link no se reporta. */
    fun urlAReportar(link: ResultadoLink): String? {
        if (link.nivel == NivelRiesgo.SEGURO || link.esOficial) return null

        val objetivo = when {
            link.destinoReal != null -> ExtractorUrl.analizar(link.destinoReal) ?: return null
            else -> link.url
        }
        if (ReglasRiesgo.esAcortado(objetivo.dominioRegistrable) || ReglasRiesgo.esAcortado(objetivo.host)) {
            return null
        }
        if (ListaBlanca.esOficial(objetivo.dominioRegistrable)) return null

        return PreparadorUrls.paraServidor(objetivo)
    }

    /** El nombre del sitio para mostrar en pantalla (ej. "tgrcl.cc"). */
    fun sitioVisible(url: String): String =
        ExtractorUrl.analizar(url)?.host?.removePrefix("www.") ?: url

    /** La página oficial de Google para reportar phishing, con el link ya escrito. */
    fun paginaGoogle(url: String): String =
        PAGINA_GOOGLE + "?hl=es&url=" + URLEncoder.encode(url, "UTF-8")
}