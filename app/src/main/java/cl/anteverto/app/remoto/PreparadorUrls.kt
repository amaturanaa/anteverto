package cl.anteverto.app.remoto

import cl.anteverto.app.analisis.ResultadoMensaje
import cl.anteverto.app.analisis.UrlAnalizada
import cl.anteverto.app.seguridad.PoliticaApertura

/**
 * Decide QUÉ se envía al servidor (privacidad, Ley 19.628 / Ley 21.719: minimización de datos).
 *  - Nunca el mensaje: solo los links.
 *  - Sin ?parámetros ni #fragmento (ahí suelen ir RUT, tokens o números de cliente).
 *  - Los sitios oficiales NO se envían: ya sabemos que son seguros.
 *  - Máximo 5 links por mensaje.
 */
object PreparadorUrls {

    const val MAXIMO_LINKS = 5

    /** @return la URL limpia para enviar, o null si no se puede armar de forma segura. */
    fun paraServidor(u: UrlAnalizada): String? {
        val completa = PoliticaApertura.construirUrlSegura(u, forzarHttps = false) ?: return null
        val corte = completa.indexOfFirst { it == '?' || it == '#' }
        return if (corte == -1) completa else completa.substring(0, corte)
    }

    /** Las URLs del mensaje que vale la pena revisar en línea. */
    fun urlsARevisar(resultado: ResultadoMensaje): List<String> =
        resultado.links
            .filter { !it.esOficial }
            .mapNotNull { paraServidor(it.url) }
            .distinct()
            .take(MAXIMO_LINKS)
}