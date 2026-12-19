package cl.anteverto.backend.red;

import java.util.Locale;
import java.util.Set;

/**
 * Acortadores de links que el backend puede expandir.
 * Seguridad (SSRF): el servidor SOLO se conecta a estos sitios, nunca a cualquier dirección.
 */
public final class Acortadores {

    private static final Set<String> DOMINIOS = Set.of(
            "bit.ly", "tinyurl.com", "cutt.ly", "t.co", "goo.gl", "is.gd", "ow.ly", "rebrand.ly",
            "shorturl.at", "tiny.cc", "rb.gy", "acortar.link", "bit.do", "s.id", "t.ly", "lnkd.in",
            "shorturl.asia", "short.gy", "v.gd"
    );

    private Acortadores() {
    }

    /** true si el sitio es un acortador conocido (o un subdominio, como www.bit.ly). */
    public static boolean esAcortador(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        for (String dominio : DOMINIOS) {
            if (h.equals(dominio) || h.endsWith("." + dominio)) {
                return true;
            }
        }
        return false;
    }
}