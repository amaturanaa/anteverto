package cl.anteverto.app.analisis

import java.net.IDN

/** Las formas en que un link puede imitar a una institución oficial. */
enum class TipoImitacion {
    /** Cambia letras por números o símbolos: bancoestad0.cl, b4ncoestado.com, bancoеstado.cl (letra rusa). */
    CARACTERES_ENGANOSOS,

    /** Mismo nombre, pero otra terminación: bancoestado.com en vez de bancoestado.cl. */
    OTRA_EXTENSION,

    /** Usa el nombre de la marca dentro de otro dominio: bancoestado-seguro.top, bancoestado.cl.verificar.xyz. */
    MARCA_EN_DOMINIO,

    /** Un dominio casi igual, con una o dos letras distintas: santanter.cl, chilexpres.cl. */
    DOMINIO_PARECIDO,

    /** El nombre de la marca aparece solo en la ruta: http://45.12.8.199/bancoestado/login. */
    MARCA_EN_RUTA
}

/**
 * Resultado cuando un link imita a una institución.
 *
 * @param marca La institución oficial que está siendo imitada.
 * @param tipo  Cómo la imita.
 */
data class Imitacion(
    val marca: DominioOficial,
    val tipo: TipoImitacion
) {
    /** Explicación simple para mostrar al usuario. */
    fun mensaje(): String = when (tipo) {
        TipoImitacion.CARACTERES_ENGANOSOS ->
            "Este link cambia letras por números o símbolos para parecerse a ${marca.nombre}. El sitio oficial es ${marca.dominio}."
        TipoImitacion.OTRA_EXTENSION ->
            "Tiene el nombre de ${marca.nombre}, pero termina distinto. El sitio oficial es ${marca.dominio}."
        TipoImitacion.MARCA_EN_DOMINIO ->
            "Usa el nombre de ${marca.nombre}, pero no es su sitio oficial. El sitio oficial es ${marca.dominio}."
        TipoImitacion.DOMINIO_PARECIDO ->
            "Se parece mucho al sitio de ${marca.nombre}, pero no es el mismo. El sitio oficial es ${marca.dominio}."
        TipoImitacion.MARCA_EN_RUTA ->
            "Menciona a ${marca.nombre} dentro del link, pero el sitio no es de ${marca.nombre}."
    }
}

/**
 * Detecta si un link imita a alguna institución de la lista blanca.
 */
object DetectorImitaciones {

    /**
     * Palabras clave de 6 letras o más que también aparecen en sitios comunes
     * (ej. "dreamstime.com", "correosdemexico.com"). Solo cuentan si aparecen
     * como palabra completa, separada por puntos o guiones.
     */
    private val palabrasQueSoloCuentanCompletas = setOf("dreams", "correos")

    /** Largo mínimo de un nombre para compararlo letra a letra (evita que "intel" parezca "entel"). */
    private const val LARGO_MINIMO_PARECIDO = 6

    /** Letras de otros alfabetos y números que se usan para imitar letras normales. */
    private val equivalencias: Map<Char, Char> = mapOf(
        // Números y símbolos
        '0' to 'o', '1' to 'l', '3' to 'e', '4' to 'a', '5' to 's', '7' to 't', '@' to 'a', '$' to 's',
        // Letras cirílicas (rusas) que se ven iguales a las latinas
        'а' to 'a', 'е' to 'e', 'о' to 'o', 'р' to 'p', 'с' to 'c', 'у' to 'y', 'х' to 'x',
        'і' to 'i', 'ј' to 'j', 'ѕ' to 's', 'ԁ' to 'd', 'ɡ' to 'g', 'ӏ' to 'l', 'һ' to 'h', 'ո' to 'n'
    )

    /**
     * Revisa un link ya separado en partes.
     * @return la imitación encontrada, o null si el link es oficial o no imita a nadie.
     */
    fun detectar(url: UrlAnalizada): Imitacion? {
        // Si es un sitio oficial (o un subdominio de uno, ej. personas.bancoestado.cl), no hay imitación.
        if (!url.esIp && ListaBlanca.esOficial(url.dominioRegistrable)) return null

        val hostTexto = if (url.esIp) "" else hostLegible(url.host)
        val hostNormalizado = normalizar(hostTexto)

        // Partes del host separadas por puntos y guiones: "bancoestado-seguro.top" → [bancoestado, seguro, top]
        val partes = hostTexto.split('.', '-').filter { it.isNotEmpty() }
        val partesNormalizadas = partes.map { normalizar(it) }

        // Todo junto, sin puntos ni guiones: "banco-estado.cl.top" → "bancoestadocltop"
        val compacto = partes.joinToString("")
        val compactoNormalizado = partesNormalizadas.joinToString("")

        // El nombre principal del dominio: "bancoestad0" en "bancoestad0.cl"
        val nombre = url.dominioRegistrable.substringBefore('.')
        val nombreNormalizado = normalizar(hostLegible(nombre)).replace("-", "")

        val encontradas = mutableListOf<Imitacion>()

        for (oficial in ListaBlanca.dominios) {
            val nombreOficial = oficial.dominio.substringBefore('.')

            if (!url.esIp) {
                // 1) Mismo nombre, otra extensión: bancoestado.com
                if (nombre == nombreOficial) {
                    encontradas += Imitacion(oficial, TipoImitacion.OTRA_EXTENSION)
                    continue
                }

                // 2) Igual al oficial solo después de cambiar números/letras raras: bancoestad0.cl
                if (nombreNormalizado == nombreOficial && hostTexto != hostNormalizado) {
                    encontradas += Imitacion(oficial, TipoImitacion.CARACTERES_ENGANOSOS)
                    continue
                }

                // 3) La marca aparece dentro del host
                val marcaEnTexto = oficial.palabrasClave.any { aparece(it, compacto, partes) }
                if (marcaEnTexto) {
                    encontradas += Imitacion(oficial, TipoImitacion.MARCA_EN_DOMINIO)
                    continue
                }
                val marcaEscondida = oficial.palabrasClave.any { aparece(it, compactoNormalizado, partesNormalizadas) }
                if (marcaEscondida) {
                    encontradas += Imitacion(oficial, TipoImitacion.CARACTERES_ENGANOSOS)
                    continue
                }

                // 4) Casi igual, letra por letra: santanter.cl
                if (nombreOficial.length >= LARGO_MINIMO_PARECIDO) {
                    val maximo = if (nombreOficial.length >= 8) 2 else 1
                    val distancia = distanciaLevenshtein(nombreNormalizado, nombreOficial)
                    if (distancia in 1..maximo) {
                        encontradas += Imitacion(oficial, TipoImitacion.DOMINIO_PARECIDO)
                        continue
                    }
                }
            }

            // 5) La marca aparece solo en la ruta del link
            val ruta = url.ruta.lowercase()
            if (oficial.palabrasClave.any { it.length >= LARGO_MINIMO_PARECIDO && ruta.contains(it) }) {
                encontradas += Imitacion(oficial, TipoImitacion.MARCA_EN_RUTA)
            }
        }

        // Si hay varias, devolvemos la más grave (el orden del enum es de más a menos grave)
        return encontradas.minByOrNull { it.tipo.ordinal }
    }

    /**
     * Decide si una palabra clave aparece en el host.
     * Las palabras largas (6+ letras) se buscan dentro del texto; las cortas ("bci", "wom", "tag")
     * solo cuentan si son una parte completa, para no confundir "tag" con "instagram".
     */
    private fun aparece(palabra: String, compacto: String, partes: List<String>): Boolean =
        if (palabra.length >= 6 && palabra !in palabrasQueSoloCuentanCompletas) {
            compacto.contains(palabra)
        } else {
            palabra in partes
        }

    /** Convierte "xn--bancostado-..." de vuelta a sus letras reales para poder compararlas. */
    private fun hostLegible(host: String): String =
        try {
            IDN.toUnicode(host).lowercase()
        } catch (e: IllegalArgumentException) {
            host.lowercase()
        }

    /** Reemplaza números y letras de otros alfabetos por la letra que imitan: "b4nc0" → "banco". */
    fun normalizar(texto: String): String =
        texto.lowercase()
            .map { equivalencias[it] ?: it }
            .joinToString("")
            .replace("rn", "m")
            .replace("vv", "w")

    /**
     * Distancia de Levenshtein: cuántas letras hay que agregar, quitar o cambiar
     * para convertir un texto en otro.
     * "santanter" → "santander" = 1 (se cambia la t por d).
     */
    fun distanciaLevenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var anterior = IntArray(b.length + 1) { it }
        var actual = IntArray(b.length + 1)

        for (i in 1..a.length) {
            actual[0] = i
            for (j in 1..b.length) {
                val costo = if (a[i - 1] == b[j - 1]) 0 else 1
                actual[j] = minOf(
                    actual[j - 1] + 1,       // agregar
                    anterior[j] + 1,         // quitar
                    anterior[j - 1] + costo  // cambiar
                )
            }
            val temporal = anterior
            anterior = actual
            actual = temporal
        }
        return anterior[b.length]
    }
}