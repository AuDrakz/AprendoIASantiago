package cl.aprendoia.notificaciones.repository;

import cl.aprendoia.notificaciones.model.Lectura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface LecturaRepository extends JpaRepository<Lectura, Long> {

    boolean existsByNotificacionIdAndJugadorId(Long notificacionId, Long jugadorId);

    void deleteByNotificacionId(Long notificacionId);

    @Query("select l.notificacionId from Lectura l where l.jugadorId = :jugadorId")
    Set<Long> idsLeidas(@Param("jugadorId") Long jugadorId);
}