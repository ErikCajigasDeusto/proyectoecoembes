
package es.deusto.sd.ecoembes.gateway;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Component;

import es.deusto.sd.ecoembes.client.EcoembesClient;

@Component
public class ContSocketGateway implements IGatewayPlantaReciclaje {

    private final EcoembesClient ecoembesClient;

    public ContSocketGateway(EcoembesClient ecoembesClient) {
        this.ecoembesClient = ecoembesClient;
    }

    // Consultar capacidad mediante Sockets
    @Override
    public Optional<Double> consultarCapacidad(LocalDate fecha) {

        try {
            return ecoembesClient.getCapacidad(fecha);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Error al consultar la capacidad de ContSocket", e);
        }
    }

    // Notificar una asignación mediante Sockets
    @Override
    public void notificarAsignacion(
            LocalDate fecha,
            int numContenedores,
            int totalEnvases) {

        try {
            boolean aceptada = ecoembesClient.notificar(
                    fecha,
                    numContenedores,
                    totalEnvases);

            if (!aceptada) {
                throw new IllegalArgumentException(
                        "ContSocket ha rechazado la asignación");
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Error al notificar la asignación a ContSocket", e);
        }
    }
}
