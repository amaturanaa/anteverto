package cl.anteverto.backend.reportes;

import cl.anteverto.backend.limite.IpCliente;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ReporteController {

    private final ReporteService servicio;
    private final IpCliente ipCliente;

    public ReporteController(ReporteService servicio, IpCliente ipCliente) {
        this.servicio = servicio;
        this.ipCliente = ipCliente;
    }

    /**
     * Privacidad: ni la URL ni la IP se escriben en los logs.
     * Responde 202 (recibido): el reporte queda PENDIENTE hasta que alguien lo revise.
     */
    @PostMapping("/reportes")
    public ResponseEntity<RespuestaReporte> reportar(@Valid @RequestBody SolicitudReporte solicitud,
                                                     HttpServletRequest request) {
        ResultadoReporte resultado = servicio.reportar(solicitud.url(), ipCliente.de(request));

        if (resultado == ResultadoReporte.LIMITE_ALCANZADO) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", "60")
                    .body(new RespuestaReporte("Ya recibimos varios reportes tuyos. Intenta en un minuto."));
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new RespuestaReporte("Gracias por avisar. Revisaremos este sitio."));
    }
}