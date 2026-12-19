package cl.anteverto.backend.limite;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimitadorPeticionesTest {

    /** Reloj que se puede adelantar a mano en las pruebas. */
    static class RelojFalso extends Clock {
        Instant ahora = Instant.parse("2026-12-19T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private static LimitadorPeticiones limitador(int capacidad, RelojFalso reloj) {
        return new LimitadorPeticiones(capacidad, Duration.ofMinutes(1), 1000, reloj);
    }

    @Test
    void dejaPasarHastaElLimite() {
        var l = limitador(3, new RelojFalso());
        assertTrue(l.permitir("1.1.1.1"));
        assertTrue(l.permitir("1.1.1.1"));
        assertTrue(l.permitir("1.1.1.1"));
        assertFalse(l.permitir("1.1.1.1"));
    }

    @Test
    void seRecargaConElTiempo() {
        var reloj = new RelojFalso();
        var l = limitador(3, reloj);
        for (int i = 0; i < 3; i++) l.permitir("1.1.1.1");
        assertFalse(l.permitir("1.1.1.1"));

        reloj.ahora = reloj.ahora.plusSeconds(20);   // 1/3 de minuto = 1 ficha
        assertTrue(l.permitir("1.1.1.1"));
        assertFalse(l.permitir("1.1.1.1"));
    }

    @Test
    void nuncaJuntaMasFichasQueLaCapacidad() {
        var reloj = new RelojFalso();
        var l = limitador(3, reloj);
        reloj.ahora = reloj.ahora.plus(Duration.ofHours(5));
        for (int i = 0; i < 3; i++) assertTrue(l.permitir("1.1.1.1"));
        assertFalse(l.permitir("1.1.1.1"));
    }

    @Test
    void cadaClienteTieneSuPropioLimite() {
        var l = limitador(1, new RelojFalso());
        assertTrue(l.permitir("1.1.1.1"));
        assertFalse(l.permitir("1.1.1.1"));
        assertTrue(l.permitir("2.2.2.2"));
    }

    // Seguridad: inventar miles de direcciones no llena la memoria
    @Test
    void nuncaGuardaMasClientesQueElMaximo() {
        var l = new LimitadorPeticiones(5, Duration.ofMinutes(1), 100, new RelojFalso());
        for (int i = 0; i < 10_000; i++) l.permitir("cliente-" + i);
        assertTrue(l.clientesGuardados() <= 100);
    }
}