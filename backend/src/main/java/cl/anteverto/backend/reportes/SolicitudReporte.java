package cl.anteverto.backend.reportes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Lo único que la app envía al reportar: el link. */
public record SolicitudReporte(
        @NotBlank(message = "Falta la URL.")
        @Size(max = 2048, message = "La URL es demasiado larga.")
        String url
) {
}