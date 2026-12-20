package cl.anteverto.backend.reportes;

/**
 * Respuesta al reportar. Seguridad: no dice cuántas veces se ha reportado el sitio
 * ni su estado, para no entregar información de la base a cualquiera.
 */
public record RespuestaReporte(String mensaje) {
}