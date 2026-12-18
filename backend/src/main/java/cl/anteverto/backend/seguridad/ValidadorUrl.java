package cl.anteverto.backend.seguridad;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida y limpia la URL que envía la app (OWASP: validar toda entrada).
 *
 * Reglas:
 *  1. Solo http y https (se rechaza javascript:, file:, intent:, mailto:, etc.).
 *  2. Sin usuario ni contraseña en el link (truco del @).
 *  3. Máximo 2048 caracteres, sin espacios ni caracteres de control.
 *  4. Minimización de datos: se descartan los ?parámetros y el #fragmento,
 *     porque ahí suelen ir RUT, tokens o números de cliente.
 */
public final class ValidadorUrl {

    public static final int LARGO_MAXIMO = 2048;
    private static final Set<String> ESQUEMAS_PERMITIDOS = Set.of("http", "https");

    /** Un esquema al inicio, como "https:" o "javascript:". */
    private static final Pattern ESQUEMA = Pattern.compile("^([a-zA-Z][a-zA-Z0-9+.-]*):");

    private ValidadorUrl() {
    }

    public static UrlValidada validar(String entrada) {
        if (entrada == null || entrada.isBlank()) {
            throw new UrlInvalidaException("Falta la URL.");
        }
        String texto = entrada.strip();
        if (texto.length() > LARGO_MAXIMO) {
            throw new UrlInvalidaException("La URL es demasiado larga.");
        }
        if (texto.chars().anyMatch(c -> Character.isWhitespace(c) || Character.isISOControl(c))) {
            throw new UrlInvalidaException("La URL tiene caracteres no permitidos.");
        }

        // ¿Trae esquema? Un sitio sin esquema siempre tiene un punto antes de ":" (ej. "sii.cl:443"),
        // un esquema nunca lo tiene (ej. "javascript:").
        Matcher m = ESQUEMA.matcher(texto);
        if (m.find() && !m.group(1).contains(".")) {
            String esquemaEscrito = m.group(1).toLowerCase(Locale.ROOT);
            if (!ESQUEMAS_PERMITIDOS.contains(esquemaEscrito)) {
                throw new UrlInvalidaException("Solo se aceptan links http o https.");
            }
            if (!texto.regionMatches(m.end(), "//", 0, 2)) {
                throw new UrlInvalidaException("La URL no es válida.");
            }
        } else {
            texto = "https://" + texto;
        }

        URI uri;
        try {
            uri = new URI(texto);
        } catch (URISyntaxException e) {
            throw new UrlInvalidaException("La URL no es válida.");
        }

        String esquema = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!ESQUEMAS_PERMITIDOS.contains(esquema)) {
            throw new UrlInvalidaException("Solo se aceptan links http o https.");
        }
        if (uri.getRawUserInfo() != null) {
            throw new UrlInvalidaException("La URL no puede traer usuario ni contraseña.");
        }

        // La app envía el sitio en ASCII (letras de otros alfabetos ya convertidas a xn--)
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new UrlInvalidaException("La URL no tiene un sitio válido.");
        }
        String hostAscii;
        try {
            hostAscii = IDN.toASCII(host).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            throw new UrlInvalidaException("La URL no tiene un sitio válido.");
        }
        if (!hostAscii.contains(".")) {
            throw new UrlInvalidaException("La URL no tiene un sitio válido.");
        }

        String ruta = (uri.getRawPath() == null || uri.getRawPath().isEmpty()) ? "/" : uri.getRawPath();

        // Se arma de nuevo SIN ?parámetros ni #fragmento
        return new UrlValidada(esquema + "://" + hostAscii + ruta, hostAscii);
    }
}