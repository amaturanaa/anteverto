package cl.anteverto.backend.red;

import java.net.URI;
import java.util.Optional;

/** Pide un link y devuelve a dónde redirige (encabezado Location), SIN seguir la redirección. */
public interface ClienteRedirecciones {
    Optional<String> siguienteSalto(URI uri);
}