
package es.deusto.sd.ecoembes.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.dao.EstadoContenedorRepository;
import es.deusto.sd.ecoembes.dao.ZonaRepository;
import es.deusto.sd.ecoembes.dto.ContenedorDTO;
import es.deusto.sd.ecoembes.dto.EstadoDTO;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.EstadoContenedor;
import es.deusto.sd.ecoembes.entity.Zona;

@Service
public class ContenedorService {

    private final ContenedorRepository contenedorRepository;
    private final ZonaRepository zonaRepository;
    private final EstadoContenedorRepository estadoContenedorRepository;

    private final AlertaService alertaService;

    public ContenedorService(
            ContenedorRepository contenedorRepository,
            ZonaRepository zonaRepository,
            EstadoContenedorRepository estadoContenedorRepository,
            AlertaService alertaService) {

        this.contenedorRepository = contenedorRepository;
        this.zonaRepository = zonaRepository;
        this.estadoContenedorRepository = estadoContenedorRepository;
        this.alertaService = alertaService;
    }

    @Transactional
    public Contenedor crearContenedor(ContenedorDTO dto) {

        if (dto == null
                || dto.getCodigoPostal() == null
                || dto.getCodigoPostal().isBlank()
                || dto.getDireccion() == null
                || dto.getDireccion().isBlank()
                || dto.getCapacidadInicial() <= 0) {

            throw new IllegalArgumentException("Datos del contenedor inválidos");
        }

        String cp = dto.getCodigoPostal();

        Zona zona = zonaRepository.findByCodigoPostal(cp)
                .orElseGet(() -> zonaRepository.save(new Zona(null, cp)));

        Contenedor contenedor = new Contenedor(
                null,
                dto.getDireccion(),
                dto.getCapacidadInicial(),
                zona);

        zona.getContenedores().add(contenedor);

        contenedor = contenedorRepository.save(contenedor);

        // Registra el contenedor en el servicio interno de alertas
        alertaService.registrarContenedor(contenedor);

        return contenedor;
    }

    @Transactional(readOnly = true)
    public Contenedor obtenerPorId(Long id) {

        Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

        if (contenedor == null) {
            throw new NoSuchElementException("No existe el contenedor con id: " + id);
        }

        return contenedor;
    }

    @Transactional
    public EstadoContenedor actualizarEstado(Long id, EstadoDTO dto) {

        if (dto == null
                || dto.getNivel() == null
                || dto.getNumeroEnvases() < 0) {

            throw new IllegalArgumentException("Datos de estado inválidos");
        }

        Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

        if (contenedor == null) {
            throw new NoSuchElementException("No existe el contenedor con id: " + id);
        }

        if (dto.getNumeroEnvases() > contenedor.getCapacidadInicial()) {
            throw new IllegalArgumentException("El número de envases supera la capacidad del contenedor");
        }

        contenedor.actualizarEstado(dto.getNumeroEnvases(), dto.getNivel());

        List<EstadoContenedor> historial = contenedor.getEstados();

        EstadoContenedor ultimoEstado = historial.get(historial.size() - 1);

        if (dto.getFecha() != null) {
            ultimoEstado.setFecha(dto.getFecha());
        }

        // Guardar el nuevo estado en la base de datos
        ultimoEstado = estadoContenedorRepository.save(ultimoEstado);

        // Dispara la evaluación interna de saturación (> 80 %)
        alertaService.evaluarSaturacion();

        return ultimoEstado;
    }

    @Transactional(readOnly = true)
    public EstadoContenedor consultarEstado(Long id, LocalDate fecha) {

        Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

        if (contenedor == null) {
            throw new NoSuchElementException(
                    "No existe el contenedor con id: " + id);
        }

        EstadoContenedor resultado = null;

        for (EstadoContenedor estado : contenedor.getEstados()) {

            // Si se proporciona fecha, solo considerar estados de ese día
            if (fecha != null
                    && !estado.getFecha().toLocalDate().equals(fecha)) {
                continue;
            }

            // Obtener el estado más reciente que cumpla el filtro
            if (resultado == null
                    || estado.getFecha().isAfter(resultado.getFecha())) {
                resultado = estado;
            }
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public List<EstadoContenedor> consultarUso(Long id, LocalDate ini, LocalDate fin) {

        if (ini != null && fin != null && ini.isAfter(fin)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin");
        }

        Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

        if (contenedor == null) {
            throw new NoSuchElementException("No existe el contenedor con id: " + id);
        }

        List<EstadoContenedor> resultado = new ArrayList<>();

        for (EstadoContenedor estado : contenedor.getEstados()) {

            LocalDate fechaEstado = estado.getFecha().toLocalDate();

            boolean cumpleInicio = (ini == null) || !fechaEstado.isBefore(ini);

            boolean cumpleFin = (fin == null) || !fechaEstado.isAfter(fin);

            if (cumpleInicio && cumpleFin) {
                resultado.add(estado);
            }
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public List<EstadoContenedor> consultarZona(String codigoPostal, LocalDate fecha) {

        List<EstadoContenedor> resultado = new ArrayList<>();

        LocalDate fechaConsulta = (fecha != null) ? fecha : LocalDate.now();

        if (codigoPostal != null && !codigoPostal.isBlank()) {

            List<Contenedor> contenedores =
                    contenedorRepository.findByZonaCodigoPostal(codigoPostal);

            for (Contenedor contenedor : contenedores) {

                EstadoContenedor estado = consultarEstado(contenedor.getId(), fechaConsulta);

                if (estado != null) {
                    resultado.add(estado);
                }
            }

        } else {

            List<Contenedor> contenedores = contenedorRepository.findAll();

            for (Contenedor contenedor : contenedores) {

                EstadoContenedor estado = consultarEstado(contenedor.getId(), fechaConsulta);

                if (estado != null) {
                    resultado.add(estado);
                }
            }
        }

        return resultado;
    }
}
