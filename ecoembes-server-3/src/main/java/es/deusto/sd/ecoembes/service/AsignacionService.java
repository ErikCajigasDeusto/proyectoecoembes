
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.AsignacionRepository;
import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.dao.PersonalRepository;
import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.AsignacionDTO;
import es.deusto.sd.ecoembes.entity.Asignacion;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.Personal;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.PlantaGatewayFactory;

@Service
public class AsignacionService {

    private final AsignacionRepository asignacionRepository;
    private final PlantaReciclajeRepository plantaReciclajeRepository;
    private final ContenedorRepository contenedorRepository;
    private final PersonalRepository personalRepository;
    private final PlantaGatewayFactory gatewayFactory;

    public AsignacionService(
            AsignacionRepository asignacionRepository,
            PlantaReciclajeRepository plantaReciclajeRepository,
            ContenedorRepository contenedorRepository,
            PersonalRepository personalRepository,
            PlantaGatewayFactory gatewayFactory) {

        this.asignacionRepository = asignacionRepository;
        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.contenedorRepository = contenedorRepository;
        this.personalRepository = personalRepository;
        this.gatewayFactory = gatewayFactory;
    }

    @Transactional
    public AsignacionDTO crearAsignacion(AsignacionDTO dto) {

        if (dto == null || dto.getIdPlanta() == null
                || dto.getIdPersonal() == null
                || dto.getFecha() == null
                || dto.getIdsContenedores() == null
                || dto.getIdsContenedores().isEmpty()) {

            throw new IllegalArgumentException(
                    "Datos de asignación incompletos");
        }

        PlantaReciclaje planta = plantaReciclajeRepository
                .findById(dto.getIdPlanta())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Planta no encontrada: " + dto.getIdPlanta()));

        Personal empleado = personalRepository
                .findById(dto.getIdPersonal())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Empleado no encontrado: " + dto.getIdPersonal()));

        List<Contenedor> seleccionados = new ArrayList<>();

        for (Long idContenedor : dto.getIdsContenedores()) {

            Contenedor contenedor = contenedorRepository
                    .findById(idContenedor)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Contenedor no encontrado: " + idContenedor));

            seleccionados.add(contenedor);
        }

        Asignacion asignacion = new Asignacion(
                null,
                dto.getFecha(),
                planta,
                empleado);

        asignacion.setContenedores(seleccionados);
        asignacion.calcularTotalEnvases();

        // Elegir el Gateway según la planta
        IGatewayPlantaReciclaje gateway =
                gatewayFactory.crearGateway(planta);

        // Notificar al servidor externo correspondiente
        // antes de guardar la asignación en H2
        gateway.notificarAsignacion(
                dto.getFecha(),
                seleccionados.size(),
                asignacion.getTotalEnvases());

        asignacion = asignacionRepository.save(asignacion);

        return convertirADTO(asignacion);
    }

    // Mantener la consulta original de capacidad de ContSocket
    public double consultarCapacidad(LocalDate fecha) {

        PlantaReciclaje planta = plantaReciclajeRepository
                .findByNombre("Planta de Reciclaje de Vitoria")
                .orElseThrow(() -> new IllegalArgumentException(
                        "Planta de Vitoria no encontrada"));

        IGatewayPlantaReciclaje gateway =
                gatewayFactory.crearGateway(planta);

        return gateway.consultarCapacidad(fecha)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No hay capacidad registrada para la fecha " + fecha));
    }

    @Transactional(readOnly = true)
    public AsignacionDTO consultar(Long id) {

        Asignacion asignacion = asignacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Asignación no encontrada"));

        return convertirADTO(asignacion);
    }

    @Transactional(readOnly = true)
    public List<AsignacionDTO> consultarAsignaciones(
            Long idPlanta,
            LocalDate ini,
            LocalDate fin) {

        List<Asignacion> lista =
                asignacionRepository.findByPlantaIdAndFechaBetween(
                        idPlanta, ini, fin);

        List<AsignacionDTO> resultado = new ArrayList<>();

        for (Asignacion asignacion : lista) {
            resultado.add(convertirADTO(asignacion));
        }

        return resultado;
    }

    private AsignacionDTO convertirADTO(Asignacion asignacion) {

        List<Long> ids = new ArrayList<>();

        for (Contenedor contenedor : asignacion.getContenedores()) {
            ids.add(contenedor.getId());
        }

        return new AsignacionDTO(
                asignacion.getId(),
                asignacion.getPlanta().getId(),
                ids,
                asignacion.getFecha(),
                asignacion.getTotalEnvases(),
                asignacion.getPersonal().getId());
    }
}
