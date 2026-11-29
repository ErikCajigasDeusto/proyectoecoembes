
package es.deusto.sd.ecoembes.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.ecoembes.entity.PlantaReciclaje;

public interface PlantaReciclajeRepository
        extends JpaRepository<PlantaReciclaje, Long> {

    Optional<PlantaReciclaje> findByNombre(String nombre);
}
