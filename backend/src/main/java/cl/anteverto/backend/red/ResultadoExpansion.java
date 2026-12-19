package cl.anteverto.backend.red;

import cl.anteverto.backend.seguridad.UrlValidada;

/**
 * @param destino el sitio real al que lleva el link acortado (ya validado y sin parámetros).
 * @param saltos  cuántos acortadores hubo en el camino.
 */
public record ResultadoExpansion(UrlValidada destino, int saltos) {
}