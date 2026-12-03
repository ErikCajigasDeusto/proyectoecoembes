
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import es.deusto.sd.ecoembes.client.EcoembesClient;
import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.CapacidadDTO;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.PlantaGatewayFactory;

@Service
public class PlantaService {

    private final PlantaReciclajeRepository plantaReciclajeRepository;

    private final RestClient.Builder restClientBuilder;
    private final String plasSBBaseUrl;
    private final EcoembesClient ecoembesClient;

    private final String nombrePlasSB;
    private final String nombreContSocket;

    private final Function<PlantaReciclaje, IGatewayPlantaReciclaje> gatewayCreator;

    // Constructor principal utilizado por Spring
    @Autowired
    public PlantaService(
            PlantaReciclajeRepository plantaReciclajeRepository,
            RestClient.Builder restClientBuilder,
            EcoembesClient ecoembesClient,
            @Value("${plassb.base-url}") String plasSBBaseUrl,
            @Value("${gateway.plassb.nombre}") String nombrePlasSB,
            @Value("${gateway.contsocket.nombre}") String nombreContSocket) {

        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.restClientBuilder = restClientBuilder;
        this.ecoembesClient = ecoembesClient;
        this.plasSBBaseUrl = plasSBBaseUrl;

        this.nombrePlasSB = nombrePlasSB;
        this.nombreContSocket = nombreContSocket;

        // Delegamos la creación del gateway en la factoría.
        this.gatewayCreator = planta ->
                PlantaGatewayFactory.INSTANCE.crearGateway(
                        planta,
                        this.restClientBuilder,
                        this.plasSBBaseUrl,
                        this.ecoembesClient,
                        this.nombrePlasSB,
                        this.nombreContSocket);
    }

    // Constructor auxiliar para pruebas unitarias
    PlantaService(
            PlantaReciclajeRepository repository,
            Function<PlantaReciclaje, IGatewayPlantaReciclaje> gatewayCreator) {

        this.plantaReciclajeRepository = repository;

        this.restClientBuilder = null;
        this.ecoembesClient = null;
        this.plasSBBaseUrl = null;

        this.nombrePlasSB = null;
        this.nombreContSocket = null;

        this.gatewayCreator = gatewayCreator;
    }

    @Transactional(readOnly = true)
    public List<CapacidadDTO> consultarCapacidadesDTO(LocalDate fecha) {

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha no puede ser nula");
        }

        List<CapacidadDTO> resultado = new ArrayList<>();

        List<PlantaReciclaje> plantas =
                plantaReciclajeRepository.findAll();

        for (PlantaReciclaje planta : plantas) {

            IGatewayPlantaReciclaje gateway =
                    gatewayCreator.apply(planta);

            gateway.consultarCapacidad(fecha).ifPresent(toneladas ->
                    resultado.add(new CapacidadDTO(
                            planta.getId(),
                            planta.getNombre(),
                            fecha,
                            toneladas)));
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public Long buscarIdPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            return null;
        }

        return plantaReciclajeRepository.findByNombre(nombre)
                .map(PlantaReciclaje::getId)
                .orElse(null);
    }
}
