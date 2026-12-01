package cl.aprendoia.notificaciones.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "lecturas",
        uniqueConstraints = @UniqueConstraint(columnNames = {"notificacionId", "jugadorId"}))
public class Lectura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long notificacionId;
    private Long jugadorId;
    private LocalDateTime fecha = LocalDateTime.now();

    protected Lectura() {}

    public Lectura(Long notificacionId, Long jugadorId) {
        this.notificacionId = notificacionId;
        this.jugadorId = jugadorId;
    }

    public Long getId() { return id; }
    public Long getNotificacionId() { return notificacionId; }
    public Long getJugadorId() { return jugadorId; }
}
