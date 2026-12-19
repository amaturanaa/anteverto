package cl.anteverto.backend.fuentes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.UnknownContentTypeException;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/**
 * Consulta Google Safe Browsing v5 (GET /v5/urls:search).
 *
 * Seguridad:
 *  - La clave viene de la variable de entorno SAFE_BROWSING_API_KEY (nunca en el código).
 *  - La clave viaja en el encabezado X-Goog-Api-Key, no en la URL (no queda en logs).
 *  - Timeouts cortos y sin seguir redirecciones.
 *  - Si algo falla, devuelve vacío: el veredicto será NO_REVISADO, nunca "seguro".
 *  - En los logs solo va el tipo de error o el código HTTP, nunca la URL ni la clave.
 */
@Component
public class ClienteSafeBrowsing implements FuenteAmenazas {

    private static final Logger log = LoggerFactory.getLogger(ClienteSafeBrowsing.class);

    private final RestClient cliente;
    private final String apiKey;
    private final CacheResultados cache = new CacheResultados(10_000, Clock.systemUTC());

    public ClienteSafeBrowsing(
            @Value("${anteverto.safebrowsing.api-key:}") String apiKey,
            @Value("${anteverto.safebrowsing.url-base:https://safebrowsing.googleapis.com}") String urlBase) {

        this.apiKey = apiKey == null ? "" : apiKey.strip();

        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofSeconds(3));

        this.cliente = RestClient.builder()
                .baseUrl(urlBase)
                .requestFactory(fabrica)
                .build();

        if (this.apiKey.isEmpty()) {
            log.warn("Safe Browsing desactivado: falta la variable SAFE_BROWSING_API_KEY");
        }
    }

    @Override
    public String nombre() {
        return "Google Safe Browsing";
    }

    @Override
    public Optional<ResultadoFuente> consultar(String url) {
        if (apiKey.isEmpty()) {
            return Optional.empty();
        }
        Optional<ResultadoFuente> guardado = cache.obtener(url);
        if (guardado.isPresent()) {
            return guardado;
        }
        try {
            RespuestaSafeBrowsing respuesta = cliente.get()
                    .uri("/v5/urls:search?urls={url}&alt=json", url)
                    .header("X-Goog-Api-Key", apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(RespuestaSafeBrowsing.class);

            ResultadoFuente resultado = InterpreteSafeBrowsing.interpretar(respuesta);
            cache.guardar(url, resultado, InterpreteSafeBrowsing.duracionCache(respuesta));
            return Optional.of(resultado);

        } catch (UnknownContentTypeException e) {
            // Solo el formato y el código: no expone la URL ni la clave
            log.warn("Safe Browsing respondió un formato inesperado: {} (HTTP {})",
                    e.getContentType(), e.getStatusCode().value());
            return Optional.empty();
        } catch (RestClientResponseException e) {
            log.warn("Safe Browsing respondió con error HTTP {}", e.getStatusCode().value());
            return Optional.empty();
        } catch (RuntimeException e) {
            log.warn("Safe Browsing no disponible: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}