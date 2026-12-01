package cl.aprendoia.notificaciones.repository;

import cl.aprendoia.notificaciones.model.Audiencia;
import cl.aprendoia.notificaciones.model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @Query("""
            select n from Notificacion n
            where (n.expira is null or n.expira > :ahora)
              and (n.audiencia in :audiencias
                   or (n.audiencia = :individual and n.destinatarioId = :jugadorId)
                   or n.emisorId = :jugadorId)
            order by n.fecha desc
            """)
    List<Notificacion> visiblesPara(@Param("audiencias") List<Audiencia> audiencias,
                                    @Param("individual") Audiencia individual,
                                    @Param("jugadorId") Long jugadorId,
                                    @Param("ahora") LocalDateTime ahora);
}