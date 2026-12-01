package es.deusto.sd.ecoembes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import es.deusto.sd.ecoembes.dao.PersonalRepository;
import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.AsignacionDTO;
import es.deusto.sd.ecoembes.dto.ContenedorDTO;
import es.deusto.sd.ecoembes.dto.EstadoDTO;
import es.deusto.sd.ecoembes.entity.NivelLlenado;
import es.deusto.sd.ecoembes.entity.Personal;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.service.AsignacionService;
import es.deusto.sd.ecoembes.service.ContenedorService;

@Configuration
public class DataInitializer {

    private static final Logger logger =
            LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initData(
            PersonalRepository personalRepository,
            PlantaReciclajeRepository plantaReciclajeRepository,
            ContenedorService contenedorService,
            AsignacionService asignacionService) {

        return args -> {

            // Evitar duplicar datos al reiniciar con H2 persistida en disco
            if (personalRepository.count() > 0) {
                logger.info("La base de datos ya contiene datos iniciales. Se omite la carga.");
                return;
            }

            LocalDate hoy = LocalDate.now();
            LocalDateTime ahora = LocalDateTime.now();

            // --------------------------------------------------
            // 1. PERSONAL
            // --------------------------------------------------

            Personal ana = personalRepository.save(new Personal(
                    null, "Ana García", "ana@ecoembes.com", "Ana1234!"
            ));

            Personal ofelia = personalRepository.save(new Personal(
                    null, "Ofelia Tonelaje", "a", "1"
            ));

            personalRepository.save(new Personal(
                    null, "Marta Ruiz", "marta@ecoembes.com", "Marta1234!"
            ));

            logger.info("Personal de prueba inicializado en BD.");

            // --------------------------------------------------
            // 2. PLANTAS DE RECICLAJE
            // --------------------------------------------------

            PlantaReciclaje plantaBilbao = plantaReciclajeRepository.save(new PlantaReciclaje(
                    null,
                    "Planta de Reciclaje de Bilbao",
                    "Polígono Industrial Asua, Bilbao",
                    "48950"
            ));

            PlantaReciclaje plantaVitoria = plantaReciclajeRepository.save(new PlantaReciclaje(
                    null,
                    "Planta de Reciclaje de Vitoria",
                    "Polígono Industrial Jundiz, Vitoria-Gasteiz",
                    "01015"
            ));

            logger.info("Plantas de reciclaje inicializadas en BD.");

            // --------------------------------------------------
            // 3. CONTENEDORES
            // --------------------------------------------------

            var contenedor1 = contenedorService.crearContenedor(
                    new ContenedorDTO(null, "Calle Gran Vía 10", "48001", 100)
            );

            var contenedor2 = contenedorService.crearContenedor(
                    new ContenedorDTO(null, "Calle Diputación 15", "48001", 120)
            );

            var contenedor3 = contenedorService.crearContenedor(
                    new ContenedorDTO(null, "Calle Ercilla 20", "48009", 150)
            );

            var contenedor4 = contenedorService.crearContenedor(
                    new ContenedorDTO(null, "Calle Dato 8", "01001", 100)
            );

            var contenedor5 = contenedorService.crearContenedor(
                    new ContenedorDTO(null, "Avenida Gasteiz 25", "01005", 130)
            );

            logger.info("Contenedores inicializados en BD.");

            // --------------------------------------------------
            // 4. ESTADOS DE LOS CONTENEDORES
            // --------------------------------------------------

            // Contenedor 1
            contenedorService.actualizarEstado(
                    contenedor1.getId(),
                    new EstadoDTO(ahora, 35, NivelLlenado.VERDE)
            );
            contenedorService.actualizarEstado(
                    contenedor1.getId(),
                    new EstadoDTO(ahora.plusDays(5), 55, NivelLlenado.NARANJA)
            );
            contenedorService.actualizarEstado(
                    contenedor1.getId(),
                    new EstadoDTO(ahora.minusDays(2), 55, NivelLlenado.NARANJA)
            );

            // Contenedor 2
            contenedorService.actualizarEstado(
                    contenedor2.getId(),
                    new EstadoDTO(ahora.minusDays(1), 40, NivelLlenado.VERDE)
            );
            contenedorService.actualizarEstado(
                    contenedor2.getId(),
                    new EstadoDTO(ahora, 95, NivelLlenado.ROJO)
            );

            // Contenedor 3
            contenedorService.actualizarEstado(
                    contenedor3.getId(),
                    new EstadoDTO(ahora, 70, NivelLlenado.NARANJA)
            );

            // Contenedor 4
            contenedorService.actualizarEstado(
                    contenedor4.getId(),
                    new EstadoDTO(ahora, 20, NivelLlenado.VERDE)
            );

            // Contenedor 5
            contenedorService.actualizarEstado(
                    contenedor5.getId(),
                    new EstadoDTO(ahora, 115, NivelLlenado.NARANJA)
            );

            logger.info("Estados de contenedores inicializados en BD.");

            // --------------------------------------------------
            // 5. ASIGNACIONES
            // --------------------------------------------------

            AsignacionDTO asignacionBilbao = new AsignacionDTO(
                    null,
                    plantaBilbao.getId(),
                    Arrays.asList(contenedor1.getId(), contenedor2.getId(), contenedor3.getId()),
                    hoy, 0, ana.getId()
            );

            asignacionService.crearAsignacion(asignacionBilbao);

            AsignacionDTO asignacionVitoria = new AsignacionDTO(
                    null,
                    plantaVitoria.getId(),
                    Arrays.asList(contenedor4.getId(), contenedor5.getId()),
                    hoy, 0, ofelia.getId()
            );

            asignacionService.crearAsignacion(asignacionVitoria);

            logger.info("Asignaciones inicializadas en BD.");
            logger.info("Datos de prueba de Ecoembes cargados correctamente.");
        };
    }
}