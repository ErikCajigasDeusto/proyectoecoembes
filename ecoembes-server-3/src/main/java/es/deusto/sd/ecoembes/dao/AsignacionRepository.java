package es.deusto.sd.ecoembes.dao;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.ecoembes.entity.Asignacion;

public interface AsignacionRepository extends JpaRepository<Asignacion, Long> {

    List<Asignacion> findByPlantaIdAndFechaBetween(
            Long plantaId, LocalDate ini, LocalDate fin);
}