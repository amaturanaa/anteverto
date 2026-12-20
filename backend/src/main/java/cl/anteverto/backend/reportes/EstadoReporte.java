package cl.anteverto.backend.reportes;

/**
 * Estado de un dominio reportado.
 * Los reportes NUNCA bloquean un sitio solos: alguien debe revisarlos y confirmarlos.
 */
public enum EstadoReporte {
    PENDIENTE,
    CONFIRMADO,
    DESCARTADO
}