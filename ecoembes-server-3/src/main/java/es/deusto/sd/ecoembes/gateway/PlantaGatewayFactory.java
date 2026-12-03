package es.deusto.sd.ecoembes.gateway;

import org.springframework.web.client.RestClient;

import es.deusto.sd.ecoembes.client.EcoembesClient;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;

/**
 * Factoría de gateways de plantas externas.
 * Es un enum singleton: no es un componente de Spring y crea los gateways
 * bajo demanda, sin mantener instancias compartidas.
 */
public enum PlantaGatewayFactory {
    INSTANCE;

    public IGatewayPlantaReciclaje crearGateway(
            PlantaReciclaje planta,
            RestClient.Builder restClientBuilder,
            String plasSBBaseUrl,
            EcoembesClient ecoembesClient,
            String nombrePlasSB,
            String nombreContSocket) {

        if (planta == null || planta.getNombre() == null) {
            throw new IllegalArgumentException("La planta no puede ser nula");
        }

        String nombre = planta.getNombre();

        if (nombre.equalsIgnoreCase(nombrePlasSB)) {
            return crearPlasSBGateway(restClientBuilder, plasSBBaseUrl);
        }

        if (nombre.equalsIgnoreCase(nombreContSocket)) {
            return new ContSocketGateway(ecoembesClient);
        }

        throw new IllegalArgumentException(
                "No existe Gateway para la planta: " + nombre);
    }

    public PlasSBGateway crearPlasSBGateway(
            RestClient.Builder restClientBuilder,
            String baseUrl) {

        return new PlasSBGateway(restClientBuilder, baseUrl);
    }
}