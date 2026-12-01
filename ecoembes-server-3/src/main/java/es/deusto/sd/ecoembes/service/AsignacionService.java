package es.deusto.sd.ecoembes.service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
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

@Service
public class AsignacionService {

    private final AsignacionRepository asignacionRepository;
    private final PlantaReciclajeRepository plantaReciclajeRepository;
    private final ContenedorRepository contenedorRepository;
    private final PersonalRepository personalRepository;

    // Cliente TCP hacia Servidor-ContSocket (Prototipo 2)
    private final Optional<EcoembesClient> contSocketClient;

    public AsignacionService(
            AsignacionRepository asignacionRepository,
            PlantaReciclajeRepository plantaReciclajeRepository,
            ContenedorRepository contenedorRepository,
            PersonalRepository personalRepository,
            Optional<EcoembesClient> contSocketClient) {
        this.asignacionRepository = asignacionRepository;
        this.plantaReciclajeRepository = plantaReciclajeRepository;
        this.contenedorRepository = contenedorRepository;
        this.personalRepository = personalRepository;
        this.contSocketClient = contSocketClient;
    }

    @Transactional
    public AsignacionDTO crearAsignacion(AsignacionDTO dto) {
        if (dto == null || dto.getIdPlanta() == null
                || dto.getIdPersonal() == null
                || dto.getFecha() == null
                || dto.getIdsContenedores() == null
                || dto.getIdsContenedores().isEmpty()) {
            throw new IllegalArgumentException("Datos de asignación incompletos");
        }

        PlantaReciclaje planta = plantaReciclajeRepository.findById(dto.getIdPlanta())
                .orElseThrow(() -> new IllegalArgumentException("Planta no encontrada: " + dto.getIdPlanta()));

        Personal empleado = personalRepository.findById(dto.getIdPersonal())
                .orElseThrow(() -> new IllegalArgumentException("Empleado no encontrado: " + dto.getIdPersonal()));

        List<Contenedor> seleccionados = new ArrayList<>();
        for (Long idContenedor : dto.getIdsContenedores()) {
            Contenedor contenedor = contenedorRepository.findById(idContenedor)
                    .orElseThrow(() -> new IllegalArgumentException("Contenedor no encontrado: " + idContenedor));
            seleccionados.add(contenedor);
        }

        Asignacion asignacion = new Asignacion(
                null,
                dto.getFecha(),
                planta,
                empleado);

        asignacion.setContenedores(seleccionados);
        asignacion.calcularTotalEnvases();

        // Notificar a ContSocket antes de persistir en H2
        if (contSocketClient.isPresent()) {
            try {
                boolean aceptada = contSocketClient.get().notificar(
                        dto.getFecha(),
                        seleccionados.size(),
                        asignacion.getTotalEnvases());

                if (!aceptada) {
                    throw new IllegalArgumentException("ContSocket: capacidad insuficiente o fecha no válida");
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo contactar con ContSocket: " + e.getMessage(), e);
            }
        }

        asignacion = asignacionRepository.save(asignacion);

        return convertirADTO(asignacion);
    }

    public double consultarCapacidad(LocalDate fecha) {
        EcoembesClient client = contSocketClient.orElseThrow(() ->
                new IllegalStateException("ContSocket está desactivado (contsocket.enabled=false)"));
        try {
            return client.getCapacidad(fecha).orElseThrow(() ->
                    new IllegalArgumentException("No hay capacidad registrada para la fecha " + fecha));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo contactar con ContSocket: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public AsignacionDTO consultar(Long id) {
        Asignacion asignacion = asignacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Asignación no encontrada"));

        return convertirADTO(asignacion);
    }

    @Transactional(readOnly = true)
    public List<AsignacionDTO> consultarAsignaciones(Long idPlanta, LocalDate ini, LocalDate fin) {
        List<Asignacion> lista = asignacionRepository.findByPlantaIdAndFechaBetween(idPlanta, ini, fin);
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