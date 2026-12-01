package cl.aprendoia.notificaciones.controller;

import cl.aprendoia.notificaciones.dto.NotificacionRequest;
import cl.aprendoia.notificaciones.dto.NotificacionRespuesta;
import cl.aprendoia.notificaciones.model.Rol;
import cl.aprendoia.notificaciones.service.NotificacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionService servicio;

    public NotificacionController(NotificacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<NotificacionRespuesta> listar(@RequestParam Long jugadorId, @RequestParam Rol rol) {
        return servicio.listar(jugadorId, rol);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificacionRespuesta enviar(@Valid @RequestBody NotificacionRequest solicitud) {
        return servicio.enviar(solicitud);
    }

    @PostMapping("/{id}/leida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLeida(@PathVariable Long id, @RequestParam Long jugadorId) {
        servicio.marcarLeida(id, jugadorId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @RequestParam Long jugadorId) {
        servicio.eliminar(id, jugadorId);
    }
}