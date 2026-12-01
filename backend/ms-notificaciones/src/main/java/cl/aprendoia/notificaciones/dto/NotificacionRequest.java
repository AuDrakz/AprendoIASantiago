package cl.aprendoia.notificaciones.dto;

import cl.aprendoia.notificaciones.model.Audiencia;
import cl.aprendoia.notificaciones.model.Tipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record NotificacionRequest(
        @NotNull(message = "El emisor es obligatorio") Long emisorId,
        @NotNull(message = "El tipo es obligatorio") Tipo tipo,
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 80, message = "Máximo 80 caracteres") String titulo,
        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 1000, message = "Máximo 1000 caracteres") String mensaje,
        @NotNull(message = "La audiencia es obligatoria") Audiencia audiencia,
        Long destinatarioId,
        LocalDateTime expira
) {}
