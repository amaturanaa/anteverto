package cl.anteverto.backend.red;

import cl.anteverto.backend.seguridad.UrlInvalidaException;
import cl.anteverto.backend.seguridad.UrlValidada;
import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;

/**
 * Descubre a dónde lleva realmente un link acortado (bit.ly, tinyurl...).
 *
 * Protección contra SSRF (OWASP A10), por diseño:
 *  1. Solo se conecta a ACORTADORES de la lista. El destino final NUNCA se visita:
 *     solo se lee su dirección.
 *  2. Solo HTTPS y puerto 443.
 *  3. Antes de cada conexión revisa que la IP del acortador sea pública.
 *  4. Máximo 5 saltos (evita ciclos infinitos entre acortadores).
 *  5. Cada salto se valida con ValidadorUrl (http/https, sin @, sin parámetros).
 */
@Component
public class ExpansorLinks {

    public static final int MAXIMO_SALTOS = 5;

    private static final Logger log = LoggerFactory.getLogger(ExpansorLinks.class);

    private final ClienteRedirecciones cliente;
    private final RedSegura.Resolutor resolutor;

    @Autowired
    public ExpansorLinks(ClienteRedirecciones cliente) {
        this(cliente, RedSegura.DNS);
    }

    public ExpansorLinks(ClienteRedirecciones cliente, RedSegura.Resolutor resolutor) {
        this.cliente = cliente;
        this.resolutor = resolutor;
    }

    /**
     * @param url una URL ya validada.
     * @return el destino real, o vacío si no es acortado o no se pudo expandir de forma segura.
     */
    public Optional<ResultadoExpansion> expandir(UrlValidada url) {
        if (!Acortadores.esAcortador(url.host())) {
            return Optional.empty();
        }

        UrlValidada actual = url;
        for (int saltos = 1; saltos <= MAXIMO_SALTOS; saltos++) {
            URI uri = URI.create(actual.url());

            if (!"https".equals(uri.getScheme()) || (uri.getPort() != -1 && uri.getPort() != 443)) {
                // A un acortador solo se le pide por HTTPS: se pasa a https
                uri = URI.create("https://" + actual.host() + uri.getRawPath());
            }
            if (!RedSegura.hostEsPublico(actual.host(), resolutor)) {
                log.warn("Expansión bloqueada: el acortador no tiene una IP pública");
                return Optional.empty();
            }

            Optional<String> location = cliente.siguienteSalto(uri);
            if (location.isEmpty()) {
                return Optional.empty();
            }

            UrlValidada siguiente;
            try {
                // El Location puede ser relativo ("/otra"): se completa con el sitio actual
                String absoluto = uri.resolve(location.get().strip()).toString();
                siguiente = ValidadorUrl.validar(absoluto);
            } catch (IllegalArgumentException | UrlInvalidaException e) {
                log.warn("Expansión bloqueada: el acortador redirige a una dirección no válida");
                return Optional.empty();
            }

            if (!Acortadores.esAcortador(siguiente.host())) {
                // Llegamos al destino real: NO nos conectamos a él
                return Optional.of(new ResultadoExpansion(siguiente, saltos));
            }
            actual = siguiente;
        }
        log.warn("Expansión bloqueada: demasiados saltos entre acortadores");
        return Optional.empty();
    }
}