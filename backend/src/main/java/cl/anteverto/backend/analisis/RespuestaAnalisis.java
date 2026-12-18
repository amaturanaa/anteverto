package cl.anteverto.backend.analisis;

import java.util.List;

/**
 * @param url       la URL ya limpia (sin parámetros).
 * @param host      el sitio.
 * @param veredicto lo que dicen las fuentes externas.
 * @param fuentes   qué fuentes se consultaron (ej. "Google Safe Browsing").
 * @param motivos   explicaciones en lenguaje simple.
 */
public record RespuestaAnalisis(
        String url,
        String host,
        Veredicto veredicto,
        List<String> fuentes,
        List<String> motivos
) {
}