package cl.aprendoia.notificaciones.dto;

import cl.aprendoia.notificaciones.model.Audiencia;
import cl.aprendoia.notificaciones.model.Tipo;

import java.time.LocalDateTime;

public record NotificacionRespuesta(
        Long id, Tipo tipo, String titulo, String mensaje,
        Audiencia audiencia, LocalDateTime fecha, LocalDateTime expira,
        boolean leida, boolean propia
) {}