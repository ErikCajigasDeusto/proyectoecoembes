package es.deusto.sd.ecoembes.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.ecoembes.entity.Zona;

public interface ZonaRepository extends JpaRepository<Zona, Long> {

    Optional<Zona> findByCodigoPostal(String codigoPostal);
}