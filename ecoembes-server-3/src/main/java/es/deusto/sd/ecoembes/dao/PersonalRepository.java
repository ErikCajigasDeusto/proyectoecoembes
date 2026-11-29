package es.deusto.sd.ecoembes.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.deusto.sd.ecoembes.entity.Personal;

public interface PersonalRepository extends JpaRepository<Personal, Long> {

    Optional<Personal> findByEmail(String email);
}