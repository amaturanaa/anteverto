package cl.anteverto.app.analisis

import java.text.Normalizer

/**
 * Cada regla suma puntos de riesgo. Mientras más puntos, más peligroso es el link.
 * (La clasificación final en Seguro / Sospechoso / Peligroso se hace en la siguiente tarjeta.)
 */
enum class Regla(val puntos: Int) {
    // ---------- Reglas sobre el link ----------
    USA_IP(4),
    TRUCO_ARROBA(4),
    LETRAS_DE_OTRO_ALFABETO(3),
    LINK_ACORTADO(2),
    EXTENSION_SOSPECHOSA(2),
    SITIO_DE_APUESTAS(2),
    SIN_HTTPS(1),
    MUCHOS_SUBDOMINIOS(1),
    LINK_MUY_LARGO(1),
    PALABRAS_DE_ESTAFA_EN_LINK(1),

    // ---------- Reglas sobre el texto del mensaje ----------
    PIDE_DATOS_PERSONALES(2),
    APUESTAS_EN_MENSAJE(2),
    URGENCIA(1),
    COBRO_O_DEUDA(1),
    PREMIO_O_BENEFICIO(1)
}

/**
 * Una señal de riesgo encontrada.
 *
 * @param regla  La regla que se cumplió.
 * @param motivo Explicación simple para mostrar al usuario.
 */
data class SenalRiesgo(
    val regla: Regla,
    val motivo: String
) {
    val puntos: Int get() = regla.puntos
}

/**
 * Revisa un link (y opcionalmente el texto del mensaje) buscando señales típicas de estafa.
 */
object ReglasRiesgo {

    /** Acortadores de links: esconden el destino real. */
    private val acortadores = setOf(
        "bit.ly", "tinyurl.com", "cutt.ly", "t.co", "goo.gl", "is.gd", "ow.ly", "rebrand.ly",
        "shorturl.at", "tiny.cc", "rb.gy", "acortar.link", "bit.do", "s.id", "t.ly", "lnkd.in",
        "shorturl.asia", "short.gy", "v.gd"
    )

    /** Extensiones baratas o gratuitas que se usan mucho en estafas. */
    private val extensionesSospechosas = setOf(
        "top", "xyz", "site", "online", "shop", "store", "live", "click", "link", "icu", "buzz",
        "vip", "win", "bet", "club", "cyou", "rest", "lat", "support", "help", "today", "world", "life"
    )

    /** Palabras que suelen aparecer en links de estafa. */
    private val palabrasDeEstafaEnLink = listOf(
        "login", "verificar", "verifica", "actualizar", "actualiza", "seguridad", "desbloquear",
        "clave", "pago", "pagar", "premio", "bono", "reembolso", "devolucion", "multa", "deuda", "tasas"
    )

    /** Palabras de sitios de apuestas (los casinos online no tienen autorización de la SCJ en Chile). */
    private val palabrasApuestasLink = listOf("casino", "apuesta", "slots", "jackpot", "tragamonedas", "giros")

    private val palabrasApuestasTexto = listOf(
        "casino", "apuesta", "giros gratis", "bono de bienvenida", "tragamonedas", "slots", "jackpot"
    )

    private val palabrasUrgencia = listOf(
        "urgente", "hoy mismo", "inmediatamente", "de inmediato", "24 horas", "ultimo aviso",
        "sera devuelto", "bloquead*", "suspendid*", "caduc*", "por vencer", "vence hoy", "evit*"
    )

    private val palabrasPideDatos = listOf(
        "clave", "contrasena", "codigo", "tarjeta", "datos bancarios", "cuenta rut",
        "coordenadas", "pin", "cvv", "actualiza tus datos", "actualizar sus datos", "verifica tus datos"
    )

    private val palabrasCobro = listOf("pagar", "pague", "multa*", "deuda*", "tasa", "tasas", "impago", "cobro*", "pendiente*")

    private val palabrasPremio = listOf("ganaste", "ganador", "premio", "sorteo", "bono", "regalo", "puntos", "gratis", "beneficio")

    // ---------------------------------------------------------------------

    /** Revisa la estructura del link. */
    fun evaluarUrl(url: UrlAnalizada): List<SenalRiesgo> {
        val senales = mutableListOf<SenalRiesgo>()
        val extension = url.host.substringAfterLast('.')
        val texto = sinTildes((url.host + url.ruta).lowercase())

        if (url.esIp) {
            senales += SenalRiesgo(Regla.USA_IP, "El link usa un número (IP) en vez de un nombre. Los sitios reales casi nunca hacen eso.")
        }
        if (url.tieneArroba) {
            senales += SenalRiesgo(Regla.TRUCO_ARROBA, "El link usa un \"@\" para esconder a qué sitio te lleva realmente.")
        }
        if (url.tienePunycode) {
            senales += SenalRiesgo(Regla.LETRAS_DE_OTRO_ALFABETO, "El link usa letras de otros alfabetos que se ven iguales a las nuestras.")
        }
        if (url.dominioRegistrable in acortadores) {
            senales += SenalRiesgo(Regla.LINK_ACORTADO, "Es un link acortado: no se puede ver a qué sitio te lleva.")
        }
        if (!url.esIp && extension in extensionesSospechosas) {
            senales += SenalRiesgo(Regla.EXTENSION_SOSPECHOSA, "Termina en \".$extension\", una terminación muy usada en estafas.")
        }
        if (palabrasApuestasLink.any { texto.contains(it) } || extension == "bet") {
            senales += SenalRiesgo(Regla.SITIO_DE_APUESTAS, "Parece un sitio de apuestas o casino online. En Chile no tienen autorización de la Superintendencia de Casinos.")
        }
        if (!url.esHttps) {
            senales += SenalRiesgo(Regla.SIN_HTTPS, "El link no usa conexión segura (https).")
        }
        if (url.cantidadSubdominios >= 3) {
            senales += SenalRiesgo(Regla.MUCHOS_SUBDOMINIOS, "El link tiene demasiadas partes antes del nombre del sitio, algo típico para confundir.")
        }
        if (url.original.length > 100) {
            senales += SenalRiesgo(Regla.LINK_MUY_LARGO, "El link es demasiado largo.")
        }
        if (palabrasDeEstafaEnLink.any { texto.contains(it) }) {
            senales += SenalRiesgo(Regla.PALABRAS_DE_ESTAFA_EN_LINK, "El link tiene palabras como \"pago\", \"clave\" o \"verificar\", muy usadas en estafas.")
        }
        return senales
    }

    /** Revisa el texto del mensaje (SMS, correo o WhatsApp). Cada regla cuenta una sola vez. */
    fun evaluarTexto(mensaje: String): List<SenalRiesgo> {
        val texto = sinTildes(mensaje.lowercase())
        val senales = mutableListOf<SenalRiesgo>()

        if (contieneAlguna(texto, palabrasPideDatos)) {
            senales += SenalRiesgo(Regla.PIDE_DATOS_PERSONALES, "El mensaje pide claves, códigos o datos de tarjeta. Ninguna institución seria los pide por mensaje.")
        }
        if (contieneAlguna(texto, palabrasApuestasTexto)) {
            senales += SenalRiesgo(Regla.APUESTAS_EN_MENSAJE, "El mensaje ofrece apuestas o casino online.")
        }
        if (contieneAlguna(texto, palabrasUrgencia)) {
            senales += SenalRiesgo(Regla.URGENCIA, "El mensaje te apura para que actúes rápido, sin pensar.")
        }
        if (contieneAlguna(texto, palabrasCobro)) {
            senales += SenalRiesgo(Regla.COBRO_O_DEUDA, "El mensaje habla de una multa, deuda o pago pendiente.")
        }
        if (contieneAlguna(texto, palabrasPremio)) {
            senales += SenalRiesgo(Regla.PREMIO_O_BENEFICIO, "El mensaje ofrece premios, bonos o puntos.")
        }
        return senales
    }

    /**
     * Busca palabras completas o frases. Así "pin" no se confunde con "pintura".
     * Si la palabra termina en "*", basta con que empiece así: "bloquead*" sirve para
     * "bloqueada", "bloqueado" y "bloqueadas".
     */
    private fun contieneAlguna(texto: String, palabras: List<String>): Boolean =
        palabras.any { palabra ->
            val patron = if (palabra.endsWith("*")) {
                "\\b" + Regex.escape(palabra.dropLast(1))
            } else {
                "\\b" + Regex.escape(palabra) + "\\b"
            }
            Regex(patron).containsMatchIn(texto)
        }

    /** "contraseña" → "contrasena", "último" → "ultimo". */
    fun sinTildes(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}