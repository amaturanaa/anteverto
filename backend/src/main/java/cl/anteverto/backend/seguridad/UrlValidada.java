package cl.anteverto.backend.seguridad;

/**
 * Una URL que ya pasó la validación.
 * @param url  esquema + sitio + ruta, SIN parámetros ni fragmento.
 * @param host el sitio, en minúsculas y en ASCII.
 */
public record UrlValidada(String url, String host) {
}