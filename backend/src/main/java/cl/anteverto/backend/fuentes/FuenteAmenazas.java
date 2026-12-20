package cl.anteverto.backend.fuentes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Una fuente externa que conoce sitios peligrosos (hoy: Google Safe Browsing). */
public interface FuenteAmenazas {

    String nombre();

    /**
     * @param url la URL ya validada y sin parámetros.
     * @return el resultado, o vacío si no se pudo consultar (sin clave, sin internet, error).
     */
    Optional<ResultadoFuente> consultar(String url);

    /**
     * Revisa varias URLs. Por defecto, una por una; una fuente que acepte varias
     * en una sola consulta (como Google) debería reemplazar este método.
     *
     * @return el resultado de cada URL que SÍ se pudo revisar (las que fallaron no aparecen).
     */
    default Map<String, ResultadoFuente> consultarVarias(List<String> urls) {
        Map<String, ResultadoFuente> resultados = new LinkedHashMap<>();
        for (String url : urls) {
            consultar(url).ifPresent(r -> resultados.put(url, r));
        }
        return resultados;
    }
}