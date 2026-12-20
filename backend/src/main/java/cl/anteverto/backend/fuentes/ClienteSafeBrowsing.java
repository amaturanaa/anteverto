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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Consulta Google Safe Browsing v5 (GET /v5/urls:search), varias URLs por llamada.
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

    /** Google acepta como máximo 50 URLs por consulta. */
    static final int MAXIMO_URLS_POR_CONSULTA = 50;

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

    /** Una sola URL: es lo mismo que consultar varias con una lista de una. */
    @Override
    public Optional<ResultadoFuente> consultar(String url) {
        return Optional.ofNullable(consultarVarias(List.of(url)).get(url));
    }

    /**
     * Varias URLs en UNA sola llamada a Google (máximo 50 por llamada).
     * Las que ya están en la caché no se vuelven a consultar.
     */
    @Override
    public Map<String, ResultadoFuente> consultarVarias(List<String> urls) {
        Map<String, ResultadoFuente> resultados = new LinkedHashMap<>();
        if (apiKey.isEmpty() || urls == null || urls.isEmpty()) {
            return resultados;
        }

        List<String> pendientes = new ArrayList<>();
        for (String url : urls.stream().distinct().limit(MAXIMO_URLS_POR_CONSULTA).toList()) {
            cache.obtener(url).ifPresentOrElse(r -> resultados.put(url, r), () -> pendientes.add(url));
        }
        if (pendientes.isEmpty()) {
            return resultados;
        }

        // Cada URL va como variable de la plantilla: así se codifica completa y segura
        StringBuilder plantilla = new StringBuilder("/v5/urls:search?alt=json");
        Map<String, String> variables = new HashMap<>();
        for (int i = 0; i < pendientes.size(); i++) {
            plantilla.append("&urls={u").append(i).append('}');
            variables.put("u" + i, pendientes.get(i));
        }

        try {
            RespuestaSafeBrowsing respuesta = cliente.get()
                    .uri(plantilla.toString(), variables)
                    .header("X-Goog-Api-Key", apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(RespuestaSafeBrowsing.class);

            Duration duracion = InterpreteSafeBrowsing.duracionCache(respuesta);
            InterpreteSafeBrowsing.interpretarVarias(respuesta, pendientes).forEach((url, resultado) -> {
                cache.guardar(url, resultado, duracion);
                resultados.put(url, resultado);
            });

        } catch (UnknownContentTypeException e) {
            // Solo el formato y el código: no expone la URL ni la clave
            log.warn("Safe Browsing respondió un formato inesperado: {} (HTTP {})",
                    e.getContentType(), e.getStatusCode().value());
        } catch (RestClientResponseException e) {
            log.warn("Safe Browsing respondió con error HTTP {}", e.getStatusCode().value());
        } catch (RuntimeException e) {
            log.warn("Safe Browsing no disponible: {}", e.getClass().getSimpleName());
        }
        return resultados;
    }
}