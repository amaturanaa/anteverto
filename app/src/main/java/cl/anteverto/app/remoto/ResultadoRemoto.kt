package cl.anteverto.app.remoto

/** Lo que responde el servidor de Anteverto (que consulta a Google Safe Browsing). */
enum class VeredictoRemoto {
    /** Google conoce el sitio como peligroso. */
    AMENAZA_CONOCIDA,
    /** Google no lo tiene registrado (no significa "seguro"). */
    SIN_AMENAZAS_CONOCIDAS,
    /** El servidor no pudo revisarlo. */
    NO_REVISADO;

    companion object {
        /** Cualquier valor raro o desconocido cuenta como NO_REVISADO (nunca como "sin amenazas"). */
        fun desde(texto: String?): VeredictoRemoto =
            entries.firstOrNull { it.name == texto } ?: NO_REVISADO
    }
}

/**
 * @param veredicto   lo que dijo Google.
 * @param destinoReal si era un link acortado, a dónde lleva realmente.
 * @param motivos     explicaciones en lenguaje simple que manda el servidor.
 */
data class ResultadoRemoto(
    val veredicto: VeredictoRemoto,
    val destinoReal: String?,
    val motivos: List<String>
)

/** Algo que puede revisar una URL en línea. En las pruebas se reemplaza por uno falso. */
fun interface VerificadorRemoto {
    /** @return el resultado, o null si no hay internet o el servidor falló. */
    suspend fun verificar(url: String): ResultadoRemoto?
}