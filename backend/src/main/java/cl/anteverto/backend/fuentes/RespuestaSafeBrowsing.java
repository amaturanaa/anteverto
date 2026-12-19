package cl.anteverto.backend.fuentes;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Respuesta de GET /v5/urls:search de Google Safe Browsing. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RespuestaSafeBrowsing(List<UrlAmenaza> threats, String cacheDuration) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UrlAmenaza(String url, List<String> threatTypes) {
    }
}