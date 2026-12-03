
package es.deusto.sd.PlastSB.service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.PlastSB.entity.Capacidad;
import es.deusto.sd.PlastSB.repository.CapacidadRepository;

@Service
public class CapacidadService {

    private final CapacidadRepository repository;

    public CapacidadService(CapacidadRepository repository) {
        this.repository = repository;
    }

    public Capacidad consultarCapacidad(LocalDate fecha) {

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha es obligatoria");
        }

        return repository
                .findFirstByFechaLessThanEqualOrderByFechaDescIdDesc(fecha)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "No existen capacidades hasta la fecha: "
                                        + fecha));
    }

    // Consultar la última capacidad registrada
    public Capacidad consultarUltimaCapacidad() {

        return repository.findFirstByOrderByFechaDesc()
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "No existen registros de capacidad"));
    }

    // Consultar capacidades entre dos fechas opcionales
    public List<Capacidad> consultarCapacidades(
            LocalDate desde,
            LocalDate hasta) {

        if (desde != null && hasta != null
                && desde.isAfter(hasta)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la final");
        }

        // Ninguna fecha indicada: devolver todas
        if (desde == null && hasta == null) {
        	return repository.findAllByOrderByFechaAsc();
        }

        // Solo fecha inicial
        if (desde != null && hasta == null) {
            return repository
                    .findByFechaGreaterThanEqualOrderByFechaAsc(desde);
        }

        // Solo fecha final
        if (desde == null) {
            return repository
                    .findByFechaLessThanEqualOrderByFechaAsc(hasta);
        }

        // Ambas fechas
        return repository
                .findByFechaBetweenOrderByFechaAsc(desde, hasta);
    }

    // Guardar una capacidad
    public Capacidad guardar(Capacidad capacidad) {

        if (capacidad == null
                || capacidad.getFecha() == null
                || capacidad.getNombrePlanta() == null
                || capacidad.getNombrePlanta().isBlank()
                || !Double.isFinite(capacidad.getCapacidadTotal())
                || !Double.isFinite(capacidad.getCapacidadDisponible())
                || capacidad.getCapacidadTotal() < 0
                || capacidad.getCapacidadDisponible() < 0
                || capacidad.getCapacidadDisponible()
                        > capacidad.getCapacidadTotal()) {

            throw new IllegalArgumentException(
                    "Los datos de capacidad son inválidos");
        }

        return repository.save(capacidad);
    }

    // Consultar todas las capacidades
    public List<Capacidad> consultarTodas() {
        return repository.findAll();
    }

    // Procesar una notificación de recogida
    @Transactional
    public Capacidad procesarNotificacion(
            LocalDate fecha,
            int numContenedores,
            double totalEnvases) {

        // 1. Validar la fecha
        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha es obligatoria");
        }

        // 2. Validar el número de contenedores
        if (numContenedores <= 0) {
            throw new IllegalArgumentException(
                    "El número de contenedores debe ser positivo");
        }

        // 3. Validar la cantidad recogida
        if (!Double.isFinite(totalEnvases) || totalEnvases <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad de material recogido debe ser positiva");
        }

        // 4. Obtener la capacidad de la fecha indicada (o la más reciente si no existe para esa fecha)
        Capacidad ultimaCapacidad = repository
                .findFirstByFechaOrderByIdDesc(fecha)
                .or(() -> repository.findFirstByOrderByFechaDesc())
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "No existen registros de capacidad"));

        // 5. Evitar aplicar una notificación sobre una fecha antigua cuando no hay registro exacto
        if (!fecha.equals(ultimaCapacidad.getFecha())
                && fecha.isBefore(ultimaCapacidad.getFecha())) {
            throw new IllegalArgumentException(
                    "La fecha de la notificación es anterior "
                    + "a la última capacidad registrada");
        }

        // 6. Comprobar que hay capacidad suficiente
        if (totalEnvases >
                ultimaCapacidad.getCapacidadDisponible()) {

            throw new IllegalArgumentException(
                    "La planta no dispone de capacidad suficiente");
        }

        // 7. Calcular la nueva capacidad disponible
        double nuevaCapacidadDisponible =
                ultimaCapacidad.getCapacidadDisponible()
                        - totalEnvases;

        // 8. Crear un nuevo registro sin modificar el anterior
        Capacidad nuevaCapacidad = new Capacidad(
                ultimaCapacidad.getNombrePlanta(),
                fecha,
                ultimaCapacidad.getCapacidadTotal(),
                nuevaCapacidadDisponible
        );

        // 9. Guardar el nuevo registro en H2
        return repository.save(nuevaCapacidad);
    }
}
