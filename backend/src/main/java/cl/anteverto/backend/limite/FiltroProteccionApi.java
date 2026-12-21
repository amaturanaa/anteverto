package cl.anteverto.backend.limite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;

/**
 * Protege la API antes de que la solicitud llegue al controlador (OWASP API4: consumo de recursos).
 *  1. Encabezados de seguridad en todas las respuestas (también en las de error).
 *  2. Cuerpo máximo de 4 KB (y con tamaño declarado).
 *  3. Límite de consultas por IP y límite total del servidor.
 *
 * La IP de cada persona la decide {@link IpCliente}: en el PC es la de la conexión, y en
 * Render es la que agrega su proxy (sin confiar en lo que invente el cliente).
 */
@Component
public class FiltroProteccionApi extends OncePerRequestFilter {

    static final long TAMANO_MAXIMO_BYTES = 4096;

    private static final Logger log = LoggerFactory.getLogger(FiltroProteccionApi.class);

    private final LimitadorPeticiones porIp;
    private final LimitadorPeticiones global;
    private final IpCliente ipCliente;

    @Autowired
    public FiltroProteccionApi(
            @Value("${anteverto.limite.por-ip-por-minuto:30}") int porIpPorMinuto,
            @Value("${anteverto.limite.global-por-minuto:600}") int globalPorMinuto,
            IpCliente ipCliente) {
        this(new LimitadorPeticiones(porIpPorMinuto, Duration.ofMinutes(1), 10_000, Clock.systemUTC()),
                new LimitadorPeticiones(globalPorMinuto, Duration.ofMinutes(1), 1, Clock.systemUTC()),
                ipCliente);
    }

    FiltroProteccionApi(LimitadorPeticiones porIp, LimitadorPeticiones global, IpCliente ipCliente) {
        this.porIp = porIp;
        this.global = global;
        this.ipCliente = ipCliente;
    }

    /** Para las pruebas: sin proxy, la IP es la de la conexión. */
    FiltroProteccionApi(LimitadorPeticiones porIp, LimitadorPeticiones global) {
        this(porIp, global, new IpCliente(false));
    }

    /** Solo protege la API; el resto (ej. errores de Spring) pasa directo. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        agregarEncabezadosDeSeguridad(response);

        if ("POST".equalsIgnoreCase(request.getMethod())) {
            long largo = request.getContentLengthLong();
            if (largo < 0) {
                responder(response, 411, "La solicitud debe indicar su tamaño.");
                return;
            }
            if (largo > TAMANO_MAXIMO_BYTES) {
                responder(response, 413, "La solicitud es demasiado grande.");
                return;
            }
        }

        if (!porIp.permitir(ipCliente.de(request)) || !global.permitir("servidor")) {
            // Solo se registra que pasó, nunca la IP ni la URL
            log.warn("Consulta rechazada por exceso de solicitudes");
            response.setHeader("Retry-After", "60");
            responder(response, 429, "Demasiadas consultas. Espera un minuto e intenta de nuevo.");
            return;
        }

        chain.doFilter(request, response);
    }

    /**
     * Encabezados de seguridad (OWASP Secure Headers). La API solo responde JSON,
     * así que se bloquea todo lo demás:
     *  - nosniff: el navegador no adivina el tipo de contenido.
     *  - no-store: las respuestas no quedan guardadas en cachés.
     *  - CSP "default-src 'none'": si alguien abre la API en un navegador, no se ejecuta nada.
     *  - frame-ancestors / X-Frame-Options: nadie puede meter la API dentro de otra página.
     *  - no-referrer: no se filtra la dirección de origen a otros sitios.
     *  - HSTS: el navegador solo vuelve a conectarse por HTTPS (en http:// lo ignora).
     */
    static void agregarEncabezadosDeSeguridad(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
    }

    private void responder(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        response.setStatus(codigo);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}