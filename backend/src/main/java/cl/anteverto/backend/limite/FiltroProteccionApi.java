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
 * Nota: se usa la IP que ve el servidor (getRemoteAddr). NO se confía en X-Forwarded-For,
 * porque cualquiera puede inventarlo. Al publicar detrás de un proxy, se configura aparte.
 */
@Component
public class FiltroProteccionApi extends OncePerRequestFilter {

    static final long TAMANO_MAXIMO_BYTES = 4096;

    private static final Logger log = LoggerFactory.getLogger(FiltroProteccionApi.class);

    private final LimitadorPeticiones porIp;
    private final LimitadorPeticiones global;

    @Autowired
    public FiltroProteccionApi(
            @Value("${anteverto.limite.por-ip-por-minuto:30}") int porIpPorMinuto,
            @Value("${anteverto.limite.global-por-minuto:600}") int globalPorMinuto) {
        this(new LimitadorPeticiones(porIpPorMinuto, Duration.ofMinutes(1), 10_000, Clock.systemUTC()),
                new LimitadorPeticiones(globalPorMinuto, Duration.ofMinutes(1), 1, Clock.systemUTC()));
    }

    FiltroProteccionApi(LimitadorPeticiones porIp, LimitadorPeticiones global) {
        this.porIp = porIp;
        this.global = global;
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

        if (!porIp.permitir(request.getRemoteAddr()) || !global.permitir("servidor")) {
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
     * HSTS se agrega cuando el servidor se publique con HTTPS.
     */
    static void agregarEncabezadosDeSeguridad(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
    }

    private void responder(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        response.setStatus(codigo);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}