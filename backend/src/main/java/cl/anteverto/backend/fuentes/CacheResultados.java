package cl.anteverto.backend.fuentes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guarda en memoria las respuestas de Google por el tiempo que Google indica,
 * para no consultar el mismo link una y otra vez.
 * Tiene un máximo de entradas para que nadie pueda llenar la memoria del servidor.
 */
public class CacheResultados {

    private record Entrada(ResultadoFuente resultado, Instant vence) {
    }

    private final Map<String, Entrada> mapa = new ConcurrentHashMap<>();
    private final int maximo;
    private final Clock reloj;

    public CacheResultados(int maximo, Clock reloj) {
        this.maximo = maximo;
        this.reloj = reloj;
    }

    public Optional<ResultadoFuente> obtener(String url) {
        Entrada entrada = mapa.get(url);
        if (entrada == null) {
            return Optional.empty();
        }
        if (!reloj.instant().isBefore(entrada.vence())) {
            mapa.remove(url, entrada);
            return Optional.empty();
        }
        return Optional.of(entrada.resultado());
    }

    public void guardar(String url, ResultadoFuente resultado, Duration duracion) {
        if (duracion == null || duracion.isZero() || duracion.isNegative()) {
            return;
        }
        if (mapa.size() >= maximo) {
            mapa.clear();
        }
        mapa.put(url, new Entrada(resultado, reloj.instant().plus(duracion)));
    }

    public int tamano() {
        return mapa.size();
    }
}