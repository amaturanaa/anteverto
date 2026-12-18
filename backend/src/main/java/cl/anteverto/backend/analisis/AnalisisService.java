package cl.anteverto.backend.analisis;

import cl.anteverto.backend.seguridad.UrlValidada;
import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalisisService {

    public RespuestaAnalisis analizar(String urlRecibida) {
        UrlValidada url = ValidadorUrl.validar(urlRecibida);

        // Las fuentes externas (Google Safe Browsing) se conectan en la siguiente tarjeta
        return new RespuestaAnalisis(
                url.url(),
                url.host(),
                Veredicto.NO_REVISADO,
                List.of(),
                List.of("Todavía no hay fuentes externas conectadas.")
        );
    }
}