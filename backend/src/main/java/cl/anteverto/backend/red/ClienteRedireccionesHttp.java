package cl.anteverto.backend.red;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;

/**
 * Pide UNA vez el link acortado y lee a dónde redirige.
 * Seguridad:
 *  - Nunca sigue redirecciones solo (eso lo decide ExpansorLinks, salto por salto).
 *  - Descarta el contenido de la respuesta (no se descarga la página).
 *  - Timeouts cortos y sin cookies.
 */
@Component
public class ClienteRedireccionesHttp implements ClienteRedirecciones {

    private static final Set<Integer> CODIGOS_REDIRECCION = Set.of(301, 302, 303, 307, 308);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public Optional<String> siguienteSalto(URI uri) {
        HttpRequest pedido = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(3))
                .header("User-Agent", "Anteverto/1.0 (revision de links)")
                .GET()
                .build();
        try {
            HttpResponse<Void> respuesta = http.send(pedido, HttpResponse.BodyHandlers.discarding());
            if (!CODIGOS_REDIRECCION.contains(respuesta.statusCode())) {
                return Optional.empty();
            }
            return respuesta.headers().firstValue("location");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}