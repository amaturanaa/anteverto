package cl.anteverto.backend.analisis;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Lo único que la app envía: la URL.
 * Nunca el mensaje completo, ni el número de quien lo envió.
 */
public record SolicitudAnalisis(
        @NotBlank(message = "Falta la URL.")
        @Size(max = 2048, message = "La URL es demasiado larga.")
        String url
) {
}