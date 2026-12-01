package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.CapacidadDTO;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.PlantaGatewayFactory;

@Service
public class PlantaService {

    private final PlantaReciclajeRepository plantaReciclajeRepository;
    private final PlantaGatewayFactory plantaGatewayFactory;

    public PlantaService(
            PlantaReciclajeRepository plantaReciclajeRepository,
            PlantaGatewayFactory plantaGatewayFactory) {
        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.plantaGatewayFactory = plantaGatewayFactory;
    }

    @Transactional(readOnly = true)
    public List<CapacidadDTO> consultarCapacidadesDTO(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula");
        }

        List<CapacidadDTO> resultado = new ArrayList<>();
        List<PlantaReciclaje> plantas = plantaReciclajeRepository.findAll();

        for (PlantaReciclaje planta : plantas) {
            IGatewayPlantaReciclaje gateway = plantaGatewayFactory.crearGateway(planta);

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