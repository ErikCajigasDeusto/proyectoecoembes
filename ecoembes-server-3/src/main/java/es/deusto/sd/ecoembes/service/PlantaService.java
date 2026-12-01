
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.CapacidadDTO;
import es.deusto.sd.ecoembes.entity.CapacidadPlanta;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.PlantaGatewayFactory;

@Service
public class PlantaService {

    private final PlantaReciclajeRepository plantaRepository;
    private final PlantaGatewayFactory gatewayFactory;

    // Inyección de dependencias
    public PlantaService(
            PlantaReciclajeRepository plantaRepository,
            PlantaGatewayFactory gatewayFactory) {

        this.plantaRepository = plantaRepository;
        this.gatewayFactory = gatewayFactory;
    }

    // Consultar las capacidades de las plantas para una fecha
    @Transactional(readOnly = true)
    public List<CapacidadPlanta> consultarCapacidades(LocalDate fecha) {

        List<CapacidadPlanta> resultado = new ArrayList<>();

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha no puede ser nula"
            );
        }

        // Recorrer todas las plantas registradas
        for (PlantaReciclaje planta : plantaRepository.findAll()) {

            // Obtener el Gateway correspondiente
            IGatewayPlantaReciclaje gateway =
                    gatewayFactory.crearGateway(planta);

            // Consultar la capacidad del servidor externo
            Optional<Double> capacidad =
                    gateway.consultarCapacidad(fecha);

            if (capacidad.isPresent()) {
                resultado.add(new CapacidadPlanta(
                        fecha,
                        capacidad.get()
                ));
            }
        }

        return resultado;
    }

    // Registrar una planta de prueba
    @Transactional
    public void addPlanta(PlantaReciclaje planta) {

        if (planta != null) {

            Optional<PlantaReciclaje> existente =
                    plantaRepository.findByNombre(planta.getNombre());

            if (existente.isEmpty()) {

                // El identificador lo genera H2
                PlantaReciclaje nueva = new PlantaReciclaje(
                        null,
                        planta.getDireccion(),
                        planta.getCodigoPostal(),
                        planta.getNombre()
                );

                plantaRepository.save(nueva);
            }
        }
    }

    /*
     * devuelve una lista de capacidadesDTO para una fecha dada
     *
     */
    @Transactional(readOnly = true)
    public List<CapacidadDTO> consultarCapacidadesDTO(LocalDate fecha) {

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha no puede ser nula");
        }

        List<CapacidadDTO> resultado = new ArrayList<>();

        for (PlantaReciclaje planta : plantaRepository.findAll()) {

            IGatewayPlantaReciclaje gateway =
                    gatewayFactory.crearGateway(planta);

            Optional<Double> capacidad =
                    gateway.consultarCapacidad(fecha);

            if (capacidad.isPresent()) {
                resultado.add(new CapacidadDTO(
                        planta.getId(),
                        planta.getNombre(),
                        fecha,
                        capacidad.get()
                ));
            }
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public Long buscarIdPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            return null;
        }

        // Buscar la planta en la base de datos
        return plantaRepository.findByNombre(nombre)
                .map(PlantaReciclaje::getId)
                .orElse(null);
    }
}
