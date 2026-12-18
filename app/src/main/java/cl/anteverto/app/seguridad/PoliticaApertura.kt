package cl.anteverto.app.seguridad

import cl.anteverto.app.analisis.NivelRiesgo
import cl.anteverto.app.analisis.ReglasRiesgo
import cl.anteverto.app.analisis.ResultadoLink
import cl.anteverto.app.analisis.UrlAnalizada
import java.net.URI

/** Lo que la app decide hacer cuando la persona quiere abrir un link. */
sealed interface DecisionApertura {

    /**
     * Se puede abrir, pero siempre después de confirmar.
     * @param url               El link reconstruido y validado (nunca el texto original).
     * @param sitio             El sitio real, para mostrarlo grande en la confirmación.
     * @param dobleConfirmacion true si el link es sospechoso: hay que confirmar dos veces.
     * @param advertencia       Advertencia extra para sitios sospechosos o no oficiales.
     */
    data class Permitida(
        val url: String,
        val sitio: String,
        val dobleConfirmacion: Boolean,
        val advertencia: String?
    ) : DecisionApertura

    /** No se puede abrir desde la app. [motivo] explica por qué, en lenguaje simple. */
    data class Bloqueada(val motivo: String) : DecisionApertura
}

/**
 * Reglas de seguridad para abrir un link desde Anteverto.
 *
 * Basado en OWASP MASVS (MASVS-CODE-4: validar toda entrada no confiable;
 * MASVS-PLATFORM-1: usar los Intents de forma segura):
 *  1. Lista blanca de esquemas: solo http y https (nunca javascript:, intent:, file:, content:...).
 *  2. El link se RECONSTRUYE con el host ya analizado; nunca se abre el texto tal cual llegó.
 *  3. Peligroso = bloqueado siempre. Si el mensaje completo es peligroso, se bloquean todos sus links
 *     (los estafadores a veces ponen un link real junto al falso para dar confianza).
 *  4. Acortadores, IP, truco del @ y letras de otros alfabetos = bloqueado: no se puede saber a dónde llevan.
 *  5. Sitio oficial = se abre siempre con https.
 *  6. Sitio no oficial sin señales = se avisa que no es oficial.
 *  7. Sospechoso = doble confirmación y advertencia.
 */
object PoliticaApertura {

    /** Largo máximo de un link que aceptamos abrir (límite práctico de los navegadores). */
    const val LARGO_MAXIMO = 2048

    private val esquemasPermitidos = setOf("http", "https")

    fun decidir(link: ResultadoLink, nivelMensaje: NivelRiesgo): DecisionApertura {
        val u = link.url

        if (link.nivel == NivelRiesgo.PELIGROSO || nivelMensaje == NivelRiesgo.PELIGROSO) {
            return DecisionApertura.Bloqueada(
                "Este mensaje es peligroso. Por tu seguridad, Anteverto no abre sus links."
            )
        }
        if (ReglasRiesgo.esAcortado(u.dominioRegistrable)) {
            return DecisionApertura.Bloqueada(
                "Es un link acortado: no sabemos a qué sitio te lleva realmente, por eso no lo abrimos."
            )
        }
        if (u.esIp || u.tieneArroba || u.tienePunycode) {
            return DecisionApertura.Bloqueada(
                "Este link esconde a qué sitio te lleva, por eso no lo abrimos."
            )
        }

        val forzarHttps = link.esOficial && link.nivel == NivelRiesgo.SEGURO
        val url = construirUrlSegura(u, forzarHttps)
            ?: return DecisionApertura.Bloqueada(
                "No pudimos leer bien este link, por eso no lo abrimos."
            )

        return if (link.nivel == NivelRiesgo.SEGURO) {
            DecisionApertura.Permitida(
                url = url,
                sitio = u.host,
                dobleConfirmacion = false,
                advertencia = if (link.esOficial) null else
                    "No encontramos señales de estafa, pero no es un sitio oficial que conozcamos."
            )
        } else {
            DecisionApertura.Permitida(
                url = url,
                sitio = u.host,
                dobleConfirmacion = true,
                advertencia = "Este sitio NO es oficial y tiene señales sospechosas. " +
                        "Nunca escribas tus claves, tu RUT ni datos de tarjetas."
            )
        }
    }

    /**
     * Arma el link de nuevo desde sus partes ya revisadas.
     * @return null si algo no cuadra (esquema raro, caracteres inválidos, host distinto, muy largo).
     */
    fun construirUrlSegura(u: UrlAnalizada, forzarHttps: Boolean): String? {
        val original = u.original.trim()
        if (original.isEmpty() || original.length > LARGO_MAXIMO) return null

        // Links como "www.sii.cl" no traen esquema: se asume https
        val esquemaOriginal = if (original.contains("://")) {
            original.substringBefore("://").lowercase()
        } else {
            "https"
        }
        if (esquemaOriginal !in esquemasPermitidos) return null

        if (u.host.isEmpty() || u.host.any { it.isWhitespace() }) return null
        if (u.ruta.any { it.isWhitespace() || it.isISOControl() }) return null
        if (u.ruta.isNotEmpty() && u.ruta.first() !in "/?#") return null

        val esquema = if (forzarHttps) "https" else esquemaOriginal
        val reconstruida = "$esquema://${u.host}${u.ruta}"

        // Revisión final: Java tiene que leer el mismo host que analizamos
        val uri = runCatching { URI(reconstruida) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in esquemasPermitidos) return null
        if (uri.rawUserInfo != null) return null
        if (uri.host?.lowercase() != u.host) return null
        if (reconstruida.length > LARGO_MAXIMO) return null

        return reconstruida
    }
}