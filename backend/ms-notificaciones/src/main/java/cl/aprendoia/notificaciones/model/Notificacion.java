package cl.aprendoia.notificaciones.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Tipo tipo;

    private String titulo;

    @Column(length = 1000)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    private Audiencia audiencia;

    private Long destinatarioId;
    private Long emisorId;
    private LocalDateTime fecha = LocalDateTime.now();
    private LocalDateTime expira;

    protected Notificacion() {}

    public Notificacion(Tipo tipo, String titulo, String mensaje, Audiencia audiencia,
                        Long destinatarioId, Long emisorId, LocalDateTime expira) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.audiencia = audiencia;
        this.destinatarioId = destinatarioId;
        this.emisorId = emisorId;
        this.expira = expira;
    }

    public Long getId() { return id; }
    public Tipo getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
    public String getMensaje() { return mensaje; }
    public Audiencia getAudiencia() { return audiencia; }
    public Long getDestinatarioId() { return destinatarioId; }
    public Long getEmisorId() { return emisorId; }
    public LocalDateTime getFecha() { return fecha; }
    public LocalDateTime getExpira() { return expira; }
}
