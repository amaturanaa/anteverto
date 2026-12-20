package cl.anteverto.backend.reportes;

import cl.anteverto.backend.limite.LimitadorPeticiones;
import cl.anteverto.backend.red.Acortadores;
import cl.anteverto.backend.seguridad.UrlInvalidaException;
import cl.anteverto.backend.seguridad.UrlValidada;
import cl.anteverto.backend.seguridad.ValidadorUrl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

/**
 * Recibe los reportes de links de estafa.
 *
 * Reglas:
 *  1. Máximo de reportes por minuto por cada IP (evita llenar la base con basura).
 *  2. El link pasa por el mismo ValidadorUrl que el análisis.
 *  3. No se aceptan acortadores: bit.ly no es la estafa, es el disfraz.
 *  4. Se guarda solo el dominio, sin "www.".
 *  5. La IP solo se usa para el límite: nunca se guarda ni se escribe en los logs.
 */
@Service
public class ReporteService {

    static final int LARGO_MAXIMO_DOMINIO = 253;

    private final RepositorioReportes repositorio;
    private final LimitadorPeticiones limitePorIp;

    @Autowired
    public ReporteService(RepositorioReportes repositorio,
                          @Value("${anteverto.limite.reportes-por-ip-por-minuto:5}") int porMinuto) {
        this(repositorio, new LimitadorPeticiones(porMinuto, Duration.ofMinutes(1), 10_000, Clock.systemUTC()));
    }

    ReporteService(RepositorioReportes repositorio, LimitadorPeticiones limitePorIp) {
        this.repositorio = repositorio;
        this.limitePorIp = limitePorIp;
    }

    @Transactional
    public ResultadoReporte reportar(String url, String ipCliente) {
        if (!limitePorIp.permitir(ipCliente)) {
            return ResultadoReporte.LIMITE_ALCANZADO;
        }

        UrlValidada validada = ValidadorUrl.validar(url);
        String dominio = sinWww(validada.host());

        if (dominio.length() > LARGO_MAXIMO_DOMINIO) {
            throw new UrlInvalidaException("La URL no tiene un sitio válido.");
        }
        if (Acortadores.esAcortador(dominio)) {
            throw new UrlInvalidaException("Este es un link acortado. Reporta el sitio al que lleva.");
        }

        repositorio.registrar(dominio);
        return ResultadoReporte.RECIBIDO;
    }

    static String sinWww(String host) {
        return host.startsWith("www.") ? host.substring(4) : host;
    }
}