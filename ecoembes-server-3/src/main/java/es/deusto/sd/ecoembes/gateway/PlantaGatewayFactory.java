
package es.deusto.sd.ecoembes.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import es.deusto.sd.ecoembes.entity.PlantaReciclaje;

@Component
public class PlantaGatewayFactory {

    private final PlasSBGateway plasSBGateway;
    private final ContSocketGateway contSocketGateway;

    private final String nombrePlasSB;
    private final String nombreContSocket;

    public PlantaGatewayFactory(
            PlasSBGateway plasSBGateway,
            ContSocketGateway contSocketGateway,
            @Value("${gateway.plassb.nombre}") String nombrePlasSB,
            @Value("${gateway.contsocket.nombre}") String nombreContSocket) {

        this.plasSBGateway = plasSBGateway;
        this.contSocketGateway = contSocketGateway;
        this.nombrePlasSB = nombrePlasSB;
        this.nombreContSocket = nombreContSocket;
    }

    public IGatewayPlantaReciclaje crearGateway(
            PlantaReciclaje planta) {

        if (planta == null || planta.getNombre() == null) {
            throw new IllegalArgumentException(
                    "La planta no puede ser nula");
        }

        String nombre = planta.getNombre();

        if (nombre.equalsIgnoreCase(nombrePlasSB)) {
            return plasSBGateway;
        }

        if (nombre.equalsIgnoreCase(nombreContSocket)) {
            return contSocketGateway;
        }

        throw new IllegalArgumentException(
                "No existe Gateway para la planta: " + nombre);
    }
}
