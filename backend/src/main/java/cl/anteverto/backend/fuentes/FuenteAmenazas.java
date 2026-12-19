package cl.anteverto.backend.fuentes;

import java.util.Optional;

/** Una fuente externa que conoce sitios peligrosos (hoy: Google Safe Browsing). */
public interface FuenteAmenazas {

    String nombre();

    /**
     * @param url la URL ya validada y sin parámetros.
     * @return el resultado, o vacío si no se pudo consultar (sin clave, sin internet, error).
     */
    Optional<ResultadoFuente> consultar(String url);
}