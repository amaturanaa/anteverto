package cl.anteverto.backend.analisis;

import cl.anteverto.backend.fuentes.FuenteAmenazas;
import cl.anteverto.backend.fuentes.ResultadoFuente;
import cl.anteverto.backend.red.Acortadores;
import cl.anteverto.backend.red.ExpansorLinks;
import cl.anteverto.backend.red.ResultadoExpansion;
import cl.anteverto.backend.seguridad.UrlValidada;
import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Revisa una URL con fuentes externas.
 *  - Si es un link acortado, primero descubre a dónde lleva (sin visitar el destino).
 *  - Consulta a Google el link y, si era acortado, también su destino real.
 *
 * Importante: SIN_AMENAZAS_CONOCIDAS no significa "seguro"; significa que Google no la conoce.
 * La app combina esto con su propio análisis y se queda con el resultado más grave.
 */
@Service
public class AnalisisService {

    private final FuenteAmenazas fuente;
    private final ExpansorLinks expansor;

    public AnalisisService(FuenteAmenazas fuente, ExpansorLinks expansor) {
        this.fuente = fuente;
        this.expansor = expansor;
    }

    public RespuestaAnalisis analizar(String urlRecibida) {
        UrlValidada url = ValidadorUrl.validar(urlRecibida);
        List<String> motivos = new ArrayList<>();

        // 1. Si es acortado, ver a dónde lleva
        boolean esAcortado = Acortadores.esAcortador(url.host());
        Optional<ResultadoExpansion> expansion = esAcortado ? expansor.expandir(url) : Optional.empty();
        String destinoReal = expansion.map(e -> e.destino().url()).orElse(null);

        if (expansion.isPresent()) {
            motivos.add("Este link acortado en realidad lleva a: " + expansion.get().destino().host());
        } else if (esAcortado) {
            motivos.add("Es un link acortado y no pudimos ver a qué sitio lleva.");
        }

        // 2. Consultar a Google el link y su destino real
        List<UrlValidada> aRevisar = new ArrayList<>();
        aRevisar.add(url);
        expansion.ifPresent(e -> aRevisar.add(e.destino()));

        // Todas en UNA sola consulta (Google acepta hasta 50 URLs por llamada):
        // la mitad de llamadas y de cuota cuando el link es acortado.
        List<String> urls = aRevisar.stream().map(UrlValidada::url).toList();
        Map<String, ResultadoFuente> respuestas = fuente.consultarVarias(urls);

        boolean alguienRespondio = !respuestas.isEmpty();
        boolean hayAmenaza = false;
        Set<String> motivosFuente = new LinkedHashSet<>();
        for (ResultadoFuente r : respuestas.values()) {
            if (r.esAmenaza()) {
                hayAmenaza = true;
                motivosFuente.addAll(r.motivos());
            }
        }

        // 3. Veredicto (fallar de forma segura: sin respuesta, nunca "sin amenazas")
        if (!alguienRespondio) {
            motivos.add("No se pudo consultar a Google. La app usa su revisión propia.");
            return new RespuestaAnalisis(url.url(), url.host(), destinoReal, Veredicto.NO_REVISADO, List.of(), motivos);
        }
        if (hayAmenaza) {
            motivos.addAll(motivosFuente);
            return new RespuestaAnalisis(url.url(), url.host(), destinoReal, Veredicto.AMENAZA_CONOCIDA,
                    List.of(fuente.nombre()), motivos);
        }
        if (esAcortado && expansion.isEmpty()) {
            // Sin saber el destino, no podemos decir que no hay amenazas
            return new RespuestaAnalisis(url.url(), url.host(), null, Veredicto.NO_REVISADO,
                    List.of(fuente.nombre()), motivos);
        }
        motivos.add("Google no tiene este sitio registrado como peligroso.");
        return new RespuestaAnalisis(url.url(), url.host(), destinoReal, Veredicto.SIN_AMENAZAS_CONOCIDAS,
                List.of(fuente.nombre()), motivos);
    }
}