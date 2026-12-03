package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.CapacidadDTO;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;

class PlantaServiceTest {

    private static final LocalDate FECHA =
            LocalDate.of(2026, 3, 15);

    private PlantaReciclajeRepository plantaReciclajeRepository;
    private PlantaService service;

    @BeforeEach
    void setUp() {

        plantaReciclajeRepository =
                mock(PlantaReciclajeRepository.class);

        service = new PlantaService(
                plantaReciclajeRepository,
                planta -> null);
    }

    @Test
    void consultarCapacidadesDTO_fechaNula_lanzaExcepcion() {

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.consultarCapacidadesDTO(null));

        assertEquals("La fecha no puede ser nula", ex.getMessage());
    }

    @Test
    void consultarCapacidadesDTO_sinPlantas_devuelveListaVacia() {

        when(plantaReciclajeRepository.findAll())
                .thenReturn(List.of());

        List<CapacidadDTO> resultado =
                service.consultarCapacidadesDTO(FECHA);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    void consultarCapacidadesDTO_variasPlantas_consultaSusGatewaysYDevuelveDTOs() {

        PlantaReciclaje p1 =
                new PlantaReciclaje(1L, "PlasSB", "Dir 1", "48001");

        PlantaReciclaje p2 =
                new PlantaReciclaje(2L, "ContSocket", "Dir 2", "01001");

        IGatewayPlantaReciclaje gw1 =
                mock(IGatewayPlantaReciclaje.class);

        IGatewayPlantaReciclaje gw2 =
                mock(IGatewayPlantaReciclaje.class);

        when(plantaReciclajeRepository.findAll())
                .thenReturn(List.of(p1, p2));

        service = new PlantaService(
                plantaReciclajeRepository,
                planta -> planta.getId().equals(1L) ? gw1 : gw2);

        when(gw1.consultarCapacidad(FECHA))
                .thenReturn(Optional.of(125.0));

        when(gw2.consultarCapacidad(FECHA))
                .thenReturn(Optional.of(90.0));

        List<CapacidadDTO> resultado =
                service.consultarCapacidadesDTO(FECHA);

        assertEquals(2, resultado.size());

        assertTrue(resultado.stream().anyMatch(
                d -> d.getIdPlanta().equals(1L)
                        && d.getToneladasDisponibles() == 125.0));

        assertTrue(resultado.stream().anyMatch(
                d -> d.getIdPlanta().equals(2L)
                        && d.getToneladasDisponibles() == 90.0));
    }

    @Test
    void consultarCapacidadesDTO_plantaSinCapacidadParaEsaFecha_seOmite() {

        PlantaReciclaje p1 =
                new PlantaReciclaje(1L, "PlasSB", "Dir 1", "48001");

        IGatewayPlantaReciclaje gw1 =
                mock(IGatewayPlantaReciclaje.class);

        when(plantaReciclajeRepository.findAll())
                .thenReturn(List.of(p1));

        service = new PlantaService(
                plantaReciclajeRepository,
                planta -> gw1);

        when(gw1.consultarCapacidad(FECHA))
                .thenReturn(Optional.empty());

        List<CapacidadDTO> resultado =
                service.consultarCapacidadesDTO(FECHA);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void buscarIdPorNombre_existente_devuelveId() {

        PlantaReciclaje p1 =
                new PlantaReciclaje(7L, "PlasSB", "Dir 1", "48001");

        when(plantaReciclajeRepository.findByNombre("PlasSB"))
                .thenReturn(Optional.of(p1));

        assertEquals(7L, service.buscarIdPorNombre("PlasSB"));
    }

    @Test
    void buscarIdPorNombre_inexistenteONulo_devuelveNull() {

        when(plantaReciclajeRepository.findByNombre("Desconocida"))
                .thenReturn(Optional.empty());

        assertNull(service.buscarIdPorNombre("Desconocida"));
        assertNull(service.buscarIdPorNombre(null));
        assertNull(service.buscarIdPorNombre("   "));
    }
}