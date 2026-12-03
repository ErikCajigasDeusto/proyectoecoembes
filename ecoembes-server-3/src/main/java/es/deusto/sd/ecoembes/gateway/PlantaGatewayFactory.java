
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
            throw new IllegalArgumentException(
                    "La planta no puede ser nula");
        }

        // Identificamos el tipo de gateway mediante el enum.
        TipoGateway tipo = TipoGateway.desdeNombre(
                planta.getNombre(),
                nombrePlasSB,
                nombreContSocket);

        // Creamos el gateway correspondiente.
        switch (tipo) {

            case PLASSB:
                return crearPlasSBGateway(
                        restClientBuilder,
                        plasSBBaseUrl);

            case CONTSOCKET:
                return crearContSocketGateway(ecoembesClient);

            default:
                throw new IllegalArgumentException(
                        "Gateway no soportado: " + tipo);
        }
    }

    public PlasSBGateway crearPlasSBGateway(
            RestClient.Builder restClientBuilder,
            String baseUrl) {

        return new PlasSBGateway(
                restClientBuilder,
                baseUrl);
    }

    public ContSocketGateway crearContSocketGateway(
            EcoembesClient ecoembesClient) {

        return new ContSocketGateway(ecoembesClient);
    }
}
