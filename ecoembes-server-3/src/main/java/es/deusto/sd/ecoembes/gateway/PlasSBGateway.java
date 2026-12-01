
package es.deusto.sd.ecoembes.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import es.deusto.sd.ecoembes.dto.CapacidadPlasSBDTO;
import es.deusto.sd.ecoembes.dto.NotificacionPlasSBDTO;

@Component
public class PlasSBGateway implements IGatewayPlantaReciclaje {

    private final RestClient restClient;

    public PlasSBGateway(
            @Value("${plassb.base-url}") String baseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    // Consultar todas las capacidades registradas
    public List<CapacidadPlasSBDTO> consultarTodas() {

        List<CapacidadPlasSBDTO> resultado = restClient.get()
                .uri("/api/capacidades/todas")
                .retrieve()
                .body(new ParameterizedTypeReference<
                        List<CapacidadPlasSBDTO>>() {});

        return resultado != null ? resultado : List.of();
    }

    // Consultar la última capacidad registrada
    public CapacidadPlasSBDTO consultarUltima() {

        return restClient.get()
                .uri("/api/capacidades")
                .retrieve()
                .body(CapacidadPlasSBDTO.class);
    }

    // Enviar una notificación a PlasSB
    public CapacidadPlasSBDTO enviarNotificacion(
            NotificacionPlasSBDTO notificacion) {

        return restClient.post()
                .uri("/plassb/notificaciones")
                .body(notificacion)
                .retrieve()
                .body(CapacidadPlasSBDTO.class);
    }

    // Consultar la capacidad de una fecha concreta
    @Override
    public Optional<Double> consultarCapacidad(LocalDate fecha) {

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha no puede ser nula");
        }

        return consultarTodas().stream()
                .filter(capacidad -> fecha.equals(capacidad.getFecha()))
                .map(CapacidadPlasSBDTO::getCapacidadDisponible)
                .findFirst();
    }

    // Notificar una asignación mediante REST
    @Override
    public void notificarAsignacion(
            LocalDate fecha,
            int numContenedores,
            int totalEnvases) {

        NotificacionPlasSBDTO notificacion =
                new NotificacionPlasSBDTO(
                        fecha,
                        numContenedores);

        enviarNotificacion(notificacion);
    }
}
