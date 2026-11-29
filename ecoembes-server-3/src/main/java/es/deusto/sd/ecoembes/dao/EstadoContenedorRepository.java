
package es.deusto.sd.ecoembes.dao;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.ecoembes.entity.EstadoContenedor;

public interface EstadoContenedorRepository
        extends JpaRepository<EstadoContenedor, Long> {

    List<EstadoContenedor> findByContenedorIdAndFechaBetween(
            Long contenedorId,
            LocalDateTime inicio,
            LocalDateTime fin);
}

