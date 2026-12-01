package cl.aprendoia.notificaciones.client;

import cl.aprendoia.notificaciones.exception.Errores;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class JugadoresClient {

    public record JugadorDto(Long id, String rol) {}

    private final RestClient restClient;

    public JugadoresClient(RestClient.Builder builder, @Value("${ms-jugadores.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public JugadorDto obtener(Long id) {
        try {
            return restClient.get().uri("/api/jugadores/{id}", id).retrieve().body(JugadorDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new Errores.NoEncontrado("No existe el jugador con id " + id);
        } catch (RestClientException e) {
            throw new Errores.NoDisponible("El servicio de jugadores no está disponible");
        }
    }
}
