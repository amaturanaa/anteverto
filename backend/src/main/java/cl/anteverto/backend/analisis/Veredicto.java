package cl.anteverto.backend.analisis;

public enum Veredicto {
    /** Ninguna fuente externa conoce este link como peligroso. */
    SIN_AMENAZAS_CONOCIDAS,
    /** Al menos una fuente externa lo reporta como peligroso. */
    AMENAZA_CONOCIDA,
    /** No se pudo consultar ninguna fuente (la app usa solo su análisis local). */
    NO_REVISADO
}