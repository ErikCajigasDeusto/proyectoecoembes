
package es.deusto.sd.PlastSB.repository;

import java.time.LocalDate;
import java.util.List;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.PlastSB.entity.Capacidad;

public interface CapacidadRepository
        extends JpaRepository<Capacidad, Long> {

    // Buscar la capacidad correspondiente a una fecha
    Optional<Capacidad> findByFecha(LocalDate fecha);

    // Buscar la capacidad más reciente registrada para una fecha concreta
    Optional<Capacidad> findFirstByFechaOrderByIdDesc(LocalDate fecha);

    // Buscar capacidades entre dos fechas, ordenadas cronológicamente
    List<Capacidad> findByFechaBetweenOrderByFechaAsc(
            LocalDate desde, LocalDate hasta);

    // Buscar capacidades desde una fecha, ordenadas cronológicamente
    List<Capacidad> findByFechaGreaterThanEqualOrderByFechaAsc(
            LocalDate desde);

    // Buscar capacidades hasta una fecha, ordenadas cronológicamente
    List<Capacidad> findByFechaLessThanEqualOrderByFechaAsc(
            LocalDate hasta);

    // Obtener el registro con la fecha más reciente
    Optional<Capacidad> findFirstByOrderByFechaDesc();
    
    List<Capacidad> findAllByOrderByFechaAsc();
    
    Optional<Capacidad> findFirstByFechaLessThanEqualOrderByFechaDescIdDesc(
            LocalDate fecha);
}
