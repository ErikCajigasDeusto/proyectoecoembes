
package es.deusto.sd.PlastSB;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import es.deusto.sd.PlastSB.entity.Capacidad;
import es.deusto.sd.PlastSB.repository.CapacidadRepository;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initData(CapacidadRepository repository) {
        return args -> {

            LocalDate hoy = LocalDate.now();

            String nombrePlanta = "Planta de Reciclaje de Bilbao";

            // Comprobar si ya existe una capacidad para la fecha de hoy
            boolean existeCapacidadHoy = repository.findAll().stream()
                    .anyMatch(capacidad ->
                            capacidad.getNombrePlanta().equals(nombrePlanta)
                            && capacidad.getFecha().equals(hoy));

            if (!existeCapacidadHoy) {

                logger.info("No existe una capacidad registrada para hoy. Creando nuevo registro...");

                repository.save(new Capacidad(
                        nombrePlanta,
                        hoy,
                        200.0,
                        200.0
                ));

                logger.info("Capacidad de PlastSB creada correctamente para la fecha {}.", hoy);

            } else {

                logger.info("Ya existe una capacidad de PlastSB para la fecha {}. No se crea otro registro.", hoy);

            }
        };
    }
}
