package cl.anteverto.backend.fuentes;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Traduce la respuesta de Google a algo que entiende una persona mayor. */
public final class InterpreteSafeBrowsing {

    /** Google indica no guardar un resultado más de 24 horas. */
    static final Duration CACHE_MAXIMA = Duration.ofHours(24);

    private InterpreteSafeBrowsing() {
    }

    public static ResultadoFuente interpretar(RespuestaSafeBrowsing respuesta) {
        if (respuesta == null || respuesta.threats() == null || respuesta.threats().isEmpty()) {
            return new ResultadoFuente(false, List.of());
        }
        List<String> motivos = respuesta.threats().stream()
                .filter(Objects::nonNull)
                .filter(t -> t.threatTypes() != null)
                .flatMap(t -> t.threatTypes().stream())
                .map(InterpreteSafeBrowsing::motivo)
                .distinct()
                .toList();
        if (motivos.isEmpty()) {
            motivos = List.of(motivo(""));
        }
        return new ResultadoFuente(true, motivos);
    }

    /**
     * Reparte la respuesta de UNA consulta con varias URLs: a cada URL pedida, sus amenazas.
     *
     * Seguridad (fallar hacia lo seguro): si Google devuelve una amenaza cuya URL no calza
     * exactamente con ninguna de las pedidas, se aplica a TODAS. Las URLs de una misma
     * consulta son del mismo mensaje (ej. un bit.ly y su destino), así que es preferible
     * marcar de más que dejar pasar una estafa.
     */
    public static Map<String, ResultadoFuente> interpretarVarias(RespuestaSafeBrowsing respuesta, List<String> urls) {
        Map<String, List<RespuestaSafeBrowsing.UrlAmenaza>> porUrl = new LinkedHashMap<>();
        for (String url : urls) {
            porUrl.put(url, new ArrayList<>());
        }
        if (respuesta != null && respuesta.threats() != null) {
            for (RespuestaSafeBrowsing.UrlAmenaza amenaza : respuesta.threats()) {
                if (amenaza == null) {
                    continue;
                }
                List<RespuestaSafeBrowsing.UrlAmenaza> destino = porUrl.get(amenaza.url());
                if (destino != null) {
                    destino.add(amenaza);
                } else {
                    porUrl.values().forEach(lista -> lista.add(amenaza));
                }
            }
        }
        Map<String, ResultadoFuente> resultados = new LinkedHashMap<>();
        porUrl.forEach((url, amenazas) ->
                resultados.put(url, interpretar(new RespuestaSafeBrowsing(amenazas, null))));
        return resultados;
    }

    /** Lee "300s" o "3.5s". Si viene mal, no se guarda (Duration.ZERO). */
    public static Duration duracionCache(RespuestaSafeBrowsing respuesta) {
        if (respuesta == null || respuesta.cacheDuration() == null) {
            return Duration.ZERO;
        }
        String texto = respuesta.cacheDuration().strip();
        if (!texto.endsWith("s")) {
            return Duration.ZERO;
        }
        try {
            double segundos = Double.parseDouble(texto.substring(0, texto.length() - 1));
            if (Double.isNaN(segundos) || segundos <= 0) {
                return Duration.ZERO;
            }
            if (segundos >= CACHE_MAXIMA.toSeconds()) {
                return CACHE_MAXIMA;
            }
            return Duration.ofMillis((long) (segundos * 1000));
        } catch (NumberFormatException e) {
            return Duration.ZERO;
        }
    }

    static String motivo(String tipo) {
        return switch (tipo == null ? "" : tipo) {
            case "SOCIAL_ENGINEERING" -> "Google lo tiene registrado como un sitio de engaño (phishing).";
            case "MALWARE" -> "Google lo tiene registrado como un sitio que instala virus.";
            case "UNWANTED_SOFTWARE" -> "Google lo tiene registrado como un sitio con programas no deseados.";
            case "POTENTIALLY_HARMFUL_APPLICATION" -> "Google lo tiene registrado como un sitio con aplicaciones dañinas.";
            default -> "Google lo tiene registrado como un sitio peligroso.";
        };
    }
}