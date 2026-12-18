package cl.anteverto.app.analisis

import java.net.IDN

/**
 * Información de un link ya separado en sus partes.
 *
 * @param original           El link tal como venía en el mensaje.
 * @param host               El nombre del sitio completo, en minúsculas (ej. "bancoestado.cl.verificar.xyz").
 * @param dominioRegistrable El dominio que realmente manda (ej. "verificar.xyz").
 *                           Es el que se compara con la lista blanca.
 * @param ruta               Lo que viene después del host (ej. "/login?id=3").
 * @param esHttps            true si usa conexión segura (https://).
 * @param tieneArroba        true si trae un "@" antes del host, un truco para esconder el sitio real.
 * @param esIp               true si usa un número IP en vez de un nombre (ej. 45.12.8.9).
 * @param tienePunycode      true si usa letras de otros alfabetos que imitan a las nuestras (xn--).
 * @param cantidadSubdominios Cuántas partes hay antes del dominio registrable.
 */
data class UrlAnalizada(
    val original: String,
    val host: String,
    val dominioRegistrable: String,
    val ruta: String,
    val esHttps: Boolean,
    val tieneArroba: Boolean,
    val esIp: Boolean,
    val tienePunycode: Boolean,
    val cantidadSubdominios: Int
)

/**
 * Extrae los links de un texto (por ejemplo un SMS completo) y separa
 * cada link en sus partes para poder analizarlo.
 */
object ExtractorUrl {

    /**
     * Extensiones que aceptamos para links escritos sin "http://" ni "www."
     * (ej. "bancoestado-cl.top/login"). Sin esta lista, cualquier texto con
     * un punto ("Sr.Juan", "3.30") parecería un link.
     */
    private val extensionesConocidas = listOf(
        "cl", "com", "net", "org", "info", "biz", "io", "co", "me", "app", "dev",
        "ly", "gl", "to", "cc", "tv", "xyz", "top", "site", "online", "shop", "store",
        "live", "click", "link", "icu", "buzz", "vip", "win", "bet", "club", "life",
        "world", "today", "support", "help", "cyou", "rest", "lat", "es", "ar", "pe", "mx", "br"
    )

    /** Dominios de segundo nivel: aquí el dominio real tiene 3 partes (ej. chileatiende.gob.cl). */
    private val sufijosDobles = setOf(
        "gob.cl", "gov.cl", "mil.cl",
        "com.ar", "gob.ar", "com.br", "gov.br", "com.mx", "gob.mx",
        "com.pe", "gob.pe", "com.co", "gov.co", "co.uk", "com.au"
    )

    private val regexUrl: Regex = run {
        val label = "[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
        val extensiones = extensionesConocidas.sortedByDescending { it.length }.joinToString("|")
        Regex(
            // 1) con http:// o https://
            "https?://[^\\s<>\"'«»]+" +
                    // 2) empieza con www.
                    "|www\\.[^\\s<>\"'«»]+" +
                    // 3) sin nada al inicio, pero terminando en una extensión conocida
                    "|(?<![@\\w.-])(?:$label\\.)+(?:$extensiones)(?![\\w-])(?:[/?#][^\\s<>\"'«»]*)?",
            RegexOption.IGNORE_CASE
        )
    }

    private val regexIp = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    /** Signos que suelen quedar pegados al final de un link en un mensaje. */
    private const val SIGNOS_FINALES = ".,;:!?)]}'\"»"

    /**
     * Saca todos los links de un texto, sin repetir.
     * Ej: "Su paquete está retenido, pague en https://correos-cl.top/pago." → ["https://correos-cl.top/pago"]
     */
    fun extraerUrls(texto: String): List<String> =
        regexUrl.findAll(texto)
            .map { it.value.trimEnd { c -> c in SIGNOS_FINALES } }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

    /** Extrae los links de un texto y analiza cada uno. Los que no se pueden leer se descartan. */
    fun extraerYAnalizar(texto: String): List<UrlAnalizada> =
        extraerUrls(texto).mapNotNull { analizar(it) }

    /**
     * Separa un link en sus partes.
     * @return null si el link no tiene un host válido.
     */
    fun analizar(url: String): UrlAnalizada? {
        val limpia = url.trim().trimEnd { it in SIGNOS_FINALES }
        if (limpia.isEmpty()) return null

        val tieneEsquema = limpia.contains("://")
        val esHttps = limpia.startsWith("https://", ignoreCase = true)
        val sinEsquema = if (tieneEsquema) limpia.substringAfter("://") else limpia

        // La "autoridad" es todo lo que está antes de la primera / ? o #
        val finAutoridad = sinEsquema.indexOfFirst { it == '/' || it == '?' || it == '#' }
        val autoridad = if (finAutoridad == -1) sinEsquema else sinEsquema.substring(0, finAutoridad)
        val ruta = if (finAutoridad == -1) "" else sinEsquema.substring(finAutoridad)

        // Truco del @: en "https://bancoestado.cl@malo.top" el sitio real es malo.top
        val tieneArroba = autoridad.contains('@')
        val hostConPuerto = autoridad.substringAfterLast('@')
        val hostOriginal = hostConPuerto.substringBefore(':').trimEnd('.')
        if (hostOriginal.isEmpty() || !hostOriginal.contains('.')) return null

        // Letras de otros alfabetos (ej. "bancoеstado.cl" con una "е" rusa) se convierten a xn--
        val hostAscii = try {
            IDN.toASCII(hostOriginal).lowercase()
        } catch (e: IllegalArgumentException) {
            return null
        }

        val esIp = regexIp.matches(hostAscii)
        val dominio = if (esIp) hostAscii else dominioRegistrable(hostAscii)
        val subdominios = if (esIp) 0 else hostAscii.removePrefix("www.").split('.').size - dominio.split('.').size

        return UrlAnalizada(
            original = url,
            host = hostAscii,
            dominioRegistrable = dominio,
            ruta = ruta,
            esHttps = esHttps,
            tieneArroba = tieneArroba,
            esIp = esIp,
            tienePunycode = hostAscii.contains("xn--"),
            cantidadSubdominios = subdominios
        )
    }

    /**
     * Devuelve el dominio que realmente manda, que son las últimas 2 partes
     * (o 3 si termina en algo como gob.cl).
     *
     * "bancoestado.cl.verificar.xyz" → "verificar.xyz"
     * "www.chileatiende.gob.cl"      → "chileatiende.gob.cl"
     */
    fun dominioRegistrable(host: String): String {
        val partes = host.lowercase().trimEnd('.').split('.')
        if (partes.size <= 2) return partes.joinToString(".")
        val ultimasDos = partes.takeLast(2).joinToString(".")
        return if (ultimasDos in sufijosDobles) partes.takeLast(3).joinToString(".") else ultimasDos
    }
}