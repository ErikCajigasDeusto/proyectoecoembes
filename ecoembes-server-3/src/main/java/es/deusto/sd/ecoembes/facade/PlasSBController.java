package es.deusto.sd.ecoembes.facade;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;

import es.deusto.sd.ecoembes.dto.CapacidadDTO;
import es.deusto.sd.ecoembes.dto.CapacidadPlasSBDTO;
import es.deusto.sd.ecoembes.dto.NotificacionPlasSBDTO;
import es.deusto.sd.ecoembes.gateway.PlasSBGateway;
import es.deusto.sd.ecoembes.gateway.PlantaGatewayFactory;
import es.deusto.sd.ecoembes.service.AuthService;
import es.deusto.sd.ecoembes.service.PlantaService;

@RestController
@RequestMapping("/integracion/plassb")
public class PlasSBController {

    private static final Logger logger =
            LoggerFactory.getLogger(PlasSBController.class);

    private final PlasSBGateway plasSBGateway;
    private final PlantaService plantaService;
    private final AuthService authService;

    public PlasSBController(
            RestClient.Builder restClientBuilder,
            @Value("${plassb.base-url}") String plasSBBaseUrl,
            PlantaService plantaService,
            AuthService authService) {

        this.plasSBGateway = PlantaGatewayFactory.INSTANCE
                .crearPlasSBGateway(restClientBuilder, plasSBBaseUrl);

        this.plantaService = plantaService;
        this.authService = authService;
    }

    // Consultar la última capacidad de cada planta
    // hasta una fecha determinada.
    @GetMapping("/capacidades")
    public ResponseEntity<List<CapacidadDTO>> consultarCapacidades(

            @RequestParam("token") Long token,

            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        try {

            // 1. Validar el token de Ecoembes.
            authService.validarToken(token);

            // 2. Si no se indica fecha, utilizar la fecha actual.
            LocalDate fechaConsulta = (fecha != null)
                    ? fecha
                    : LocalDate.now();

            // 3. Consultar todos los registros de PlasSB.
            List<CapacidadPlasSBDTO> capacidades =
                    plasSBGateway.consultarTodas();

            // 4. Guardar el último registro de cada planta.
            Map<String, CapacidadPlasSBDTO> ultimasCapacidades =
                    new HashMap<>();

            for (CapacidadPlasSBDTO capacidad : capacidades) {

                // Ignorar registros posteriores a la fecha consultada.
                if (capacidad.getFecha() == null
                        || capacidad.getFecha().isAfter(fechaConsulta)) {
                    continue;
                }

                String nombrePlanta = capacidad.getNombrePlanta();

                if (nombrePlanta == null) {
                    continue;
                }

                CapacidadPlasSBDTO anterior =
                        ultimasCapacidades.get(nombrePlanta);

                // Guardar el registro si es el más reciente.
                if (anterior == null
                        || capacidad.getFecha().isAfter(anterior.getFecha())
                        || (capacidad.getFecha().equals(anterior.getFecha())
                            && capacidad.getId() != null
                            && (anterior.getId() == null
                                || capacidad.getId() > anterior.getId()))) {

                    ultimasCapacidades.put(nombrePlanta, capacidad);
                }
            }

            // 5. Convertir los resultados al DTO de Ecoembes.
            List<CapacidadDTO> resultado = new ArrayList<>();

            for (CapacidadPlasSBDTO capacidad :
                    ultimasCapacidades.values()) {

                // Buscar el identificador de la planta en Ecoembes.
                Long idPlanta = plantaService.buscarIdPorNombre(
                        capacidad.getNombrePlanta());

                if (idPlanta != null) {

                    resultado.add(new CapacidadDTO(
                            idPlanta,
                            capacidad.getNombrePlanta(),
                            capacidad.getFecha(),
                            capacidad.getCapacidadDisponible()
                    ));
                }
            }

            return ResponseEntity.ok(resultado);

        } catch (SecurityException e) {

            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED).build();

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().build();

        } catch (RestClientException e) {

            logger.error(
                    "Error al consultar capacidades en PlasSB", e);

            return ResponseEntity.status(
                    HttpStatus.BAD_GATEWAY).build();
        }
    }

    // Enviar una notificación a PlasSB.
    @PostMapping("/notificaciones")
    public ResponseEntity<?> enviarNotificacion(
            @RequestParam("token") Long token,
            @RequestBody NotificacionPlasSBDTO notificacion) {

        try {

            // 1. Validar el token de Ecoembes.
            authService.validarToken(token);

            // 2. Enviar la notificación a PlasSB.
            CapacidadPlasSBDTO capacidadActualizada =
                    plasSBGateway.enviarNotificacion(notificacion);

            // 3. Devolver la capacidad actualizada.
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(capacidadActualizada);

        } catch (SecurityException e) {

            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED).build();

        } catch (HttpClientErrorException.BadRequest e) {

            return ResponseEntity.badRequest()
                    .body(e.getResponseBodyAsString());

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (RestClientException e) {

            logger.error(
                    "Error al enviar notificación a PlasSB", e);

            return ResponseEntity.status(
                    HttpStatus.BAD_GATEWAY).build();
        }
    }
}