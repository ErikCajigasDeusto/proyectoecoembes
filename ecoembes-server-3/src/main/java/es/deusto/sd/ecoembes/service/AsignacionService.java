
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.client.EcoembesClient;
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

    private final RestClient.Builder restClientBuilder;
    private final String plasSBBaseUrl;
    private final EcoembesClient ecoembesClient;
    private final String nombrePlasSB;
    private final String nombreContSocket;

    private final Function<PlantaReciclaje, IGatewayPlantaReciclaje> gatewayCreator;

    // Constructor principal utilizado por Spring
    @Autowired
    public AsignacionService(
            AsignacionRepository asignacionRepository,
            PlantaReciclajeRepository plantaReciclajeRepository,
            ContenedorRepository contenedorRepository,
            PersonalRepository personalRepository,
            RestClient.Builder restClientBuilder,
            EcoembesClient ecoembesClient,
            @Value("${plassb.base-url}") String plasSBBaseUrl,
            @Value("${gateway.plassb.nombre}") String nombrePlasSB,
            @Value("${gateway.contsocket.nombre}") String nombreContSocket) {

        this.asignacionRepository = asignacionRepository;
        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.contenedorRepository = contenedorRepository;
        this.personalRepository = personalRepository;

        this.restClientBuilder = restClientBuilder;
        this.ecoembesClient = ecoembesClient;
        this.plasSBBaseUrl = plasSBBaseUrl;
        this.nombrePlasSB = nombrePlasSB;
        this.nombreContSocket = nombreContSocket;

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
    AsignacionService(
            AsignacionRepository asignacionRepository,
            PlantaReciclajeRepository plantaReciclajeRepository,
            ContenedorRepository contenedorRepository,
            PersonalRepository personalRepository,
            Function<PlantaReciclaje, IGatewayPlantaReciclaje> gatewayCreator) {

        this.asignacionRepository = asignacionRepository;
        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.contenedorRepository = contenedorRepository;
        this.personalRepository = personalRepository;

        this.restClientBuilder = null;
        this.ecoembesClient = null;
        this.plasSBBaseUrl = null;
        this.nombrePlasSB = null;
        this.nombreContSocket = null;

        this.gatewayCreator = gatewayCreator;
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

        PlantaReciclaje planta =
                plantaReciclajeRepository.findById(dto.getIdPlanta())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Planta no encontrada: " + dto.getIdPlanta()));

        Personal empleado =
                personalRepository.findById(dto.getIdPersonal())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Empleado no encontrado: " + dto.getIdPersonal()));

        List<Contenedor> seleccionados = new ArrayList<>();

        for (Long idContenedor : dto.getIdsContenedores()) {

            Contenedor contenedor =
                    contenedorRepository.findById(idContenedor)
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

        // Crear el gateway correspondiente mediante la factoría
        IGatewayPlantaReciclaje gateway = gatewayCreator.apply(planta);

        // Notificar la asignación a la planta externa
        gateway.notificarAsignacion(
                dto.getFecha(),
                seleccionados.size(),
                asignacion.getTotalEnvases());

        // Guardar la asignación
        asignacion = asignacionRepository.save(asignacion);

        return convertirADTO(asignacion);
    }

    @Transactional(readOnly = true)
    public AsignacionDTO consultar(Long id) {

        Asignacion asignacion =
                asignacionRepository.findById(id)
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
