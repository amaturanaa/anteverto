package cl.anteverto.app.remoto

/** Qué pasó con la revisión en línea (Google Safe Browsing a través del servidor). */
enum class EstadoEnLinea {
    /** No hacía falta: no hay links, o todos son sitios oficiales. */
    NO_APLICA,
    /** Consultando al servidor. */
    REVISANDO,
    /** El servidor respondió. */
    LISTO,
    /** Sin internet o el servidor no respondió: queda solo la revisión del celular. */
    NO_DISPONIBLE
}