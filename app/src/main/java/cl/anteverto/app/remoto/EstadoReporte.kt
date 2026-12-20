package cl.anteverto.app.remoto

/** En qué va el reporte de un sitio. */
enum class EstadoReporte {
    ENVIANDO,
    ENVIADO,
    /** El servidor respondió 429: la persona envió muchos reportes seguidos. */
    DEMASIADOS,
    /** Sin internet, servidor caído o respuesta rara. Se puede intentar de nuevo. */
    ERROR;

    companion object {
        /** Traduce el código HTTP del servidor. Cualquier código desconocido cuenta como ERROR. */
        fun desdeCodigo(codigo: Int): EstadoReporte = when (codigo) {
            200, 202 -> ENVIADO
            429 -> DEMASIADOS
            else -> ERROR
        }
    }
}

/** Algo que puede enviar un reporte. En las pruebas se reemplaza por uno falso. */
fun interface ReportadorRemoto {
    suspend fun reportar(url: String): EstadoReporte
}