package cl.anteverto.backend.reportes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Una fila de la tabla dominio_reportado (la crea Flyway en V1).
 * Privacidad: solo el dominio, cuántas veces y cuándo. Nada de quién reportó.
 */
@Entity
@Table(name = "dominio_reportado")
public class DominioReportado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 253)
    private String dominio;

    @Column(nullable = false)
    private int veces;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReporte estado;

    @Column(name = "primera_vez", nullable = false)
    private Instant primeraVez;

    @Column(name = "ultima_vez", nullable = false)
    private Instant ultimaVez;

    /** Lo pide JPA. Las filas se crean con RepositorioReportes.registrar. */
    protected DominioReportado() {
    }

    public Long getId() {
        return id;
    }

    public String getDominio() {
        return dominio;
    }

    public int getVeces() {
        return veces;
    }

    public EstadoReporte getEstado() {
        return estado;
    }

    public Instant getPrimeraVez() {
        return primeraVez;
    }

    public Instant getUltimaVez() {
        return ultimaVez;
    }
}