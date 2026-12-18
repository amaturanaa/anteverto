package cl.anteverto.backend.analisis;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AnalisisController {

    private final AnalisisService servicio;

    public AnalisisController(AnalisisService servicio) {
        this.servicio = servicio;
    }

    /** Privacidad: la URL NO se escribe en los logs. */
    @PostMapping("/analizar")
    public RespuestaAnalisis analizar(@Valid @RequestBody SolicitudAnalisis solicitud) {
        return servicio.analizar(solicitud.url());
    }
}