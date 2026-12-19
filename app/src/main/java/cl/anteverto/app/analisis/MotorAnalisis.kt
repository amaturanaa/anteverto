package cl.anteverto.app.analisis

/** El veredicto final que ve el usuario. */
enum class NivelRiesgo {
    SEGURO,
    SOSPECHOSO,
    PELIGROSO
}

/**
 * Resultado del análisis de un link.
 *
 * @param url        El link separado en sus partes.
 * @param nivel      Seguro, sospechoso o peligroso.
 * @param puntos     Suma de los puntos de riesgo.
 * @param esOficial  true si es un sitio de la lista blanca.
 * @param imitacion  La institución que imita, si imita a alguna.
 * @param titulo     Frase corta y grande para la pantalla (ej. "Peligroso: no abras este link").
 * @param motivos    Explicaciones simples, de la más importante a la menos importante.
 * @param consejo    Qué debe hacer la persona.
 * @param destinoReal     Si era un link acortado, a dónde lleva realmente (lo informa el servidor).
 * @param revisadoEnLinea true si también se revisó con Google Safe Browsing a través del servidor.
 */
data class ResultadoLink(
    val url: UrlAnalizada,
    val nivel: NivelRiesgo,
    val puntos: Int,
    val esOficial: Boolean,
    val imitacion: Imitacion?,
    val titulo: String,
    val motivos: List<String>,
    val consejo: String,
    val destinoReal: String? = null,
    val revisadoEnLinea: Boolean = false
)

/**
 * Resultado del análisis de un mensaje completo (SMS, correo o WhatsApp).
 *
 * @param links         El resultado de cada link encontrado.
 * @param senalesTexto  Señales de riesgo encontradas en el texto.
 * @param nivel         El nivel más grave entre todos los links (o del texto, si no hay links).
 * @param titulo        Frase corta para la pantalla.
 * @param consejo       Qué debe hacer la persona.
 */
data class ResultadoMensaje(
    val links: List<ResultadoLink>,
    val senalesTexto: List<SenalRiesgo>,
    val nivel: NivelRiesgo,
    val titulo: String,
    val consejo: String
) {
    val tieneLinks: Boolean get() = links.isNotEmpty()
}

/**
 * Punto de entrada del motor de análisis: junta la lista blanca, el detector
 * de imitaciones y las reglas de riesgo para dar un veredicto.
 * Las pantallas solo necesitan usar este objeto.
 */
object MotorAnalisis {

    /** Desde cuántos puntos un link es sospechoso o peligroso. */
    const val PUNTOS_SOSPECHOSO = 2
    const val PUNTOS_PELIGROSO = 5

    /** Desde cuántos puntos un mensaje SIN links se considera sospechoso. */
    const val PUNTOS_TEXTO_SOSPECHOSO = 3

    /** Puntos según cómo imita a una institución. */
    private fun puntosDe(tipo: TipoImitacion): Int = when (tipo) {
        TipoImitacion.CARACTERES_ENGANOSOS -> 6
        TipoImitacion.OTRA_EXTENSION -> 5
        TipoImitacion.MARCA_EN_DOMINIO -> 5
        TipoImitacion.DOMINIO_PARECIDO -> 4
        TipoImitacion.MARCA_EN_RUTA -> 3
    }

    /**
     * Analiza un mensaje completo: extrae sus links y revisa cada uno junto con el texto.
     * Ej: un SMS de "su paquete está retenido en aduanas, pague en ..."
     */
    fun analizarMensaje(texto: String): ResultadoMensaje {
        val urls = ExtractorUrl.extraerUrls(texto)

        // El texto se revisa SIN los links, para no confundir palabras del link ("pago") con las del mensaje
        val textoSinLinks = urls.fold(texto) { acumulado, url -> acumulado.replace(url, " ") }
        val senalesTexto = ReglasRiesgo.evaluarTexto(textoSinLinks)
        val marcaEnTexto = DetectorImitaciones.marcaMencionadaEnTexto(textoSinLinks)

        val links = urls.mapNotNull { analizarLink(it, senalesTexto, marcaEnTexto) }

        if (links.isEmpty()) {
            val puntosTexto = senalesTexto.sumOf { it.puntos }
            return if (puntosTexto >= PUNTOS_TEXTO_SOSPECHOSO) {
                ResultadoMensaje(
                    links = emptyList(),
                    senalesTexto = senalesTexto,
                    nivel = NivelRiesgo.SOSPECHOSO,
                    titulo = "Sospechoso: este mensaje parece una estafa",
                    consejo = "No respondas ni llames a números del mensaje. Si crees que es real, contacta tú mismo a la institución por sus canales oficiales."
                )
            } else {
                ResultadoMensaje(
                    links = emptyList(),
                    senalesTexto = senalesTexto,
                    nivel = NivelRiesgo.SEGURO,
                    titulo = "No encontramos links en este mensaje",
                    consejo = "No encontramos señales de peligro. Igual, nunca entregues claves ni códigos por mensaje."
                )
            }
        }

        // El mensaje es tan peligroso como su link más peligroso
        val peor = links.maxByOrNull { it.nivel.ordinal }!!
        return ResultadoMensaje(
            links = links,
            senalesTexto = senalesTexto,
            nivel = peor.nivel,
            titulo = peor.titulo,
            consejo = peor.consejo
        )
    }

    /**
     * Analiza un solo link.
     *
     * @param link         El link a revisar.
     * @param senalesTexto Señales del mensaje donde venía el link (opcional).
     * @param marcaEnTexto Institución que el mensaje dice ser, si dice ser alguna (opcional).
     * @return el resultado, o null si el link no se puede leer.
     */
    fun analizarLink(
        link: String,
        senalesTexto: List<SenalRiesgo> = emptyList(),
        marcaEnTexto: DominioOficial? = null
    ): ResultadoLink? {
        val url = ExtractorUrl.analizar(link) ?: return null

        // 1) ¿Es un sitio oficial? (sin trucos de @, IP ni letras raras)
        val oficial = if (!url.esIp && !url.tieneArroba && !url.tienePunycode) {
            ListaBlanca.buscar(url.dominioRegistrable)
        } else {
            null
        }
        if (oficial != null) {
            return ResultadoLink(
                url = url,
                nivel = NivelRiesgo.SEGURO,
                puntos = 0,
                esOficial = true,
                imitacion = null,
                titulo = "Seguro: es el sitio oficial de ${oficial.nombre}",
                motivos = listOf("Este link lleva a ${oficial.dominio}, el sitio oficial de ${oficial.nombre}."),
                consejo = "Puedes abrirlo. Igual, recuerda que ninguna institución te pide claves ni códigos por mensaje."
            )
        }

        // 2) ¿Imita a alguien? + 3) señales del link y del texto
        val imitacion = DetectorImitaciones.detectar(url)
        val senalesUrl = ReglasRiesgo.evaluarUrl(url)
        val senalesCombinadas = ReglasRiesgo.evaluarCombinadas(url, senalesTexto)

        // El mensaje dice ser de una institución, pero el link no lleva a su sitio oficial
        val senalMarca = marcaEnTexto?.let {
            SenalRiesgo(
                Regla.MARCA_EN_MENSAJE,
                "El mensaje dice ser de ${it.nombre}, pero el link no lleva a su sitio oficial (${it.dominio})."
            )
        }

        val senales = (senalesUrl + senalesCombinadas + senalesTexto + listOfNotNull(senalMarca))
            .sortedByDescending { it.puntos }

        val puntos = senales.sumOf { it.puntos } + (imitacion?.let { puntosDe(it.tipo) } ?: 0)

        // Imitar a una institución (en el nombre del sitio o diciendo ser ella en el mensaje) es siempre peligroso
        val imitaEnElDominio = imitacion != null && imitacion.tipo != TipoImitacion.MARCA_EN_RUTA
        val diceSerUnaInstitucion = senalMarca != null

        val nivel = when {
            imitaEnElDominio || diceSerUnaInstitucion -> NivelRiesgo.PELIGROSO
            puntos >= PUNTOS_PELIGROSO -> NivelRiesgo.PELIGROSO
            puntos >= PUNTOS_SOSPECHOSO -> NivelRiesgo.SOSPECHOSO
            else -> NivelRiesgo.SEGURO
        }

        val motivos = buildList {
            imitacion?.let { add(it.mensaje()) }
            senales.forEach { add(it.motivo) }
        }

        return ResultadoLink(
            url = url,
            nivel = nivel,
            puntos = puntos,
            esOficial = false,
            imitacion = imitacion,
            titulo = tituloPara(nivel),
            motivos = motivos,
            consejo = consejoPara(nivel)
        )
    }

    private fun tituloPara(nivel: NivelRiesgo): String = when (nivel) {
        NivelRiesgo.PELIGROSO -> "Peligroso: no abras este link"
        NivelRiesgo.SOSPECHOSO -> "Sospechoso: ten cuidado"
        NivelRiesgo.SEGURO -> "No encontramos señales de peligro"
    }

    private fun consejoPara(nivel: NivelRiesgo): String = when (nivel) {
        NivelRiesgo.PELIGROSO ->
            "No abras el link ni entregues ningún dato. Borra el mensaje y, si quieres, denúncialo."
        NivelRiesgo.SOSPECHOSO ->
            "Mejor no lo abras. Si crees que es real, entra tú mismo al sitio oficial escribiendo la dirección."
        NivelRiesgo.SEGURO ->
            "No conocemos este sitio, pero no vimos señales de peligro. Si no esperabas este mensaje, no ingreses datos personales."
    }
}