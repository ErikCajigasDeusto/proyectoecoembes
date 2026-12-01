package es.deusto.sd.ecoembes.gateway;

import java.time.LocalDate;
import java.util.Optional;

public interface IGatewayPlantaReciclaje {

    Optional<Double> consultarCapacidad(LocalDate fecha);

    void notificarAsignacion(
            LocalDate fecha,
            int numContenedores,
            int totalEnvases);
}