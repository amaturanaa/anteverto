package cl.anteverto.backend.analisis;

import cl.anteverto.backend.fuentes.FuenteAmenazas;
import cl.anteverto.backend.fuentes.ResultadoFuente;
import cl.anteverto.backend.seguridad.UrlValidada;
import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Revisa una URL con fuentes externas.
 * Importante: SIN_AMENAZAS_CONOCIDAS no significa "seguro"; significa que Google no la conoce.
 * La app combina esto con su propio análisis y se queda con el resultado más grave.
 */
@Service
public class AnalisisService {

    private final FuenteAmenazas fuente;

    public AnalisisService(FuenteAmenazas fuente) {
        this.fuente = fuente;
    }

    public RespuestaAnalisis analizar(String urlRecibida) {
        UrlValidada url = ValidadorUrl.validar(urlRecibida);
        Optional<ResultadoFuente> resultado = fuente.consultar(url.url());

        if (resultado.isEmpty()) {
            return new RespuestaAnalisis(url.url(), url.host(), Veredicto.NO_REVISADO, List.of(),
                    List.of("No se pudo consultar a Google. La app usa su revisión propia."));
        }
        if (resultado.get().esAmenaza()) {
            return new RespuestaAnalisis(url.url(), url.host(), Veredicto.AMENAZA_CONOCIDA,
                    List.of(fuente.nombre()), resultado.get().motivos());
        }
        return new RespuestaAnalisis(url.url(), url.host(), Veredicto.SIN_AMENAZAS_CONOCIDAS,
                List.of(fuente.nombre()),
                List.of("Google no tiene este sitio registrado como peligroso."));
    }
}