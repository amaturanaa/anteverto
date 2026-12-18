package cl.anteverto.backend.seguridad;

/** Se lanza cuando la URL recibida no cumple las reglas de seguridad. */
public class UrlInvalidaException extends RuntimeException {
    public UrlInvalidaException(String mensaje) {
        super(mensaje);
    }
}