package cl.anteverto.backend.fuentes;

import java.util.List;

/**
 * Lo que respondió una fuente externa.
 * @param esAmenaza true si la fuente conoce el link como peligroso.
 * @param motivos   explicaciones en lenguaje simple.
 */
public record ResultadoFuente(boolean esAmenaza, List<String> motivos) {
}