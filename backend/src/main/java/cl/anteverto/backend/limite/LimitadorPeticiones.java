package cl.anteverto.backend.limite;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita cuántas consultas se pueden hacer por minuto (algoritmo "cubeta de fichas").
 *
 * Cada cliente tiene una cubeta con [capacidad] fichas. Cada consulta gasta una ficha
 * y las fichas se recargan solas de a poco. Si la cubeta está vacía, la consulta se rechaza.
 *
 * Seguridad: hay un máximo de clientes guardados, para que nadie llene la memoria
 * del servidor inventando miles de direcciones.
 */
public class LimitadorPeticiones {

    private static final class Cubeta {
        double fichas;
        Instant ultimaRecarga;

        Cubeta(double fichas, Instant ahora) {
            this.fichas = fichas;
            this.ultimaRecarga = ahora;
        }
    }

    private final int capacidad;
    private final Duration ventana;
    private final int maximoClientes;
    private final Clock reloj;
    private final Map<String, Cubeta> cubetas = new ConcurrentHashMap<>();

    /**
     * @param capacidad      consultas permitidas por ventana (ej. 30).
     * @param ventana        cada cuánto se recarga la cubeta completa (ej. 1 minuto).
     * @param maximoClientes cuántos clientes distintos se recuerdan como máximo.
     */
    public LimitadorPeticiones(int capacidad, Duration ventana, int maximoClientes, Clock reloj) {
        this.capacidad = capacidad;
        this.ventana = ventana;
        this.maximoClientes = maximoClientes;
        this.reloj = reloj;
    }

    /** @return true si la consulta puede pasar, false si este cliente ya gastó su límite. */
    public boolean permitir(String clave) {
        Instant ahora = reloj.instant();

        if (cubetas.size() >= maximoClientes && !cubetas.containsKey(clave)) {
            liberarEspacio(ahora);
        }

        Cubeta cubeta = cubetas.computeIfAbsent(clave, k -> new Cubeta(capacidad, ahora));
        synchronized (cubeta) {
            long transcurrido = Math.max(0, Duration.between(cubeta.ultimaRecarga, ahora).toNanos());
            double recarga = (double) transcurrido / ventana.toNanos() * capacidad;
            cubeta.fichas = Math.min(capacidad, cubeta.fichas + recarga);
            cubeta.ultimaRecarga = ahora;

            if (cubeta.fichas >= 1) {
                cubeta.fichas -= 1;
                return true;
            }
            return false;
        }
    }

    /** Primero borra las cubetas que ya se recargaron enteras; si sigue lleno, borra todo. */
    private void liberarEspacio(Instant ahora) {
        cubetas.entrySet().removeIf(e -> !e.getValue().ultimaRecarga.plus(ventana).isAfter(ahora));
        if (cubetas.size() >= maximoClientes) {
            cubetas.clear();
        }
    }

    public int clientesGuardados() {
        return cubetas.size();
    }
}