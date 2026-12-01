package cl.aprendoia.notificaciones.service;

import cl.aprendoia.notificaciones.client.JugadoresClient;
import cl.aprendoia.notificaciones.dto.NotificacionRequest;
import cl.aprendoia.notificaciones.dto.NotificacionRespuesta;
import cl.aprendoia.notificaciones.exception.Errores;
import cl.aprendoia.notificaciones.model.Audiencia;
import cl.aprendoia.notificaciones.model.Lectura;
import cl.aprendoia.notificaciones.model.Notificacion;
import cl.aprendoia.notificaciones.model.Rol;
import cl.aprendoia.notificaciones.repository.LecturaRepository;
import cl.aprendoia.notificaciones.repository.NotificacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class NotificacionService {

    private final NotificacionRepository notificaciones;
    private final LecturaRepository lecturas;
    private final JugadoresClient jugadores;

    public NotificacionService(NotificacionRepository notificaciones,
                               LecturaRepository lecturas,
                               JugadoresClient jugadores) {
        this.notificaciones = notificaciones;
        this.lecturas = lecturas;
        this.jugadores = jugadores;
    }

    @Transactional
    public NotificacionRespuesta enviar(NotificacionRequest r) {
        var emisor = jugadores.obtener(r.emisorId());
        if (!Rol.ADMINISTRADOR.name().equals(emisor.rol())) {
            throw new Errores.Prohibido("Solo un administrador puede enviar notificaciones");
        }
        if (r.audiencia() == Audiencia.INDIVIDUAL) {
            if (r.destinatarioId() == null) {
                throw new IllegalArgumentException("Falta el destinatario");
            }
            jugadores.obtener(r.destinatarioId());
        }
        if (r.expira() != null && r.expira().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("La fecha de caducidad ya pasó");
        }
        Long destinatario = r.audiencia() == Audiencia.INDIVIDUAL ? r.destinatarioId() : null;
        var guardada = notificaciones.save(new Notificacion(
                r.tipo(), r.titulo().trim(), r.mensaje().trim(), r.audiencia(),
                destinatario, r.emisorId(), r.expira()));
        return aRespuesta(guardada, false, r.emisorId());
    }

    @Transactional(readOnly = true)
    public List<NotificacionRespuesta> listar(Long jugadorId, Rol rol) {
        List<Audiencia> audiencias = List.of(Audiencia.TODOS, audienciaDe(rol));
        Set<Long> leidas = lecturas.idsLeidas(jugadorId);
        return notificaciones
                .visiblesPara(audiencias, Audiencia.INDIVIDUAL, jugadorId, LocalDateTime.now())
                .stream()
                .map(n -> aRespuesta(n, leidas.contains(n.getId()), jugadorId))
                .toList();
    }

    @Transactional
    public void marcarLeida(Long id, Long jugadorId) {
        notificaciones.findById(id)
                .orElseThrow(() -> new Errores.NoEncontrado("No existe la notificación " + id));
        if (!lecturas.existsByNotificacionIdAndJugadorId(id, jugadorId)) {
            lecturas.save(new Lectura(id, jugadorId));
        }
    }

    @Transactional
    public void eliminar(Long id, Long jugadorId) {
        var notificacion = notificaciones.findById(id)
                .orElseThrow(() -> new Errores.NoEncontrado("No existe la notificación " + id));
        if (!jugadorId.equals(notificacion.getEmisorId())) {
            throw new Errores.Prohibido("Solo quien envió el aviso puede eliminarlo");
        }
        lecturas.deleteByNotificacionId(id);
        notificaciones.delete(notificacion);
    }

    private static Audiencia audienciaDe(Rol rol) {
        return switch (rol) {
            case CLIENTE -> Audiencia.CLIENTES;
            case GENERADOR -> Audiencia.CREADORES;
            case ADMINISTRADOR -> Audiencia.ADMINS;
        };
    }

    private static NotificacionRespuesta aRespuesta(Notificacion n, boolean leida, Long jugadorId) {
        boolean propia = jugadorId.equals(n.getEmisorId());
        return new NotificacionRespuesta(n.getId(), n.getTipo(), n.getTitulo(), n.getMensaje(),
                n.getAudiencia(), n.getFecha(), n.getExpira(), leida || propia, propia);
    }
}