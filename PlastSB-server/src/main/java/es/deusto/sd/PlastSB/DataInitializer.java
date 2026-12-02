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
            if (repository.count() > 0) {
                return;
            }
            
            
            logger.info("No se encontraron registros de capacidad en la base de datos. Inicializando datos de prueba...");
            LocalDate hoy = LocalDate.now();
            for (int i = 0; i <= 10; i++) {
                repository.save(new Capacidad(
                        "Planta de Reciclaje de Bilbao",
                        hoy,
                        200.0,
                        200.0));
            }

            logger.info("Capacidades iniciales de PlastSB cargadas desde {} hasta {}.", hoy, hoy.plusDays(10));
        };
    }
}
