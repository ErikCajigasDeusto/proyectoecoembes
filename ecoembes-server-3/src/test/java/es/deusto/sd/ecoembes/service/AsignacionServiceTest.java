package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.AsignacionRepository;
import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.dao.PersonalRepository;
import es.deusto.sd.ecoembes.dao.PlantaReciclajeRepository;
import es.deusto.sd.ecoembes.dto.AsignacionDTO;
import es.deusto.sd.ecoembes.entity.Asignacion;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.Personal;
import es.deusto.sd.ecoembes.entity.PlantaReciclaje;
import es.deusto.sd.ecoembes.gateway.IGatewayPlantaReciclaje;

class AsignacionServiceTest {

    private static final LocalDate FECHA =
            LocalDate.of(2026, 3, 15);

    private AsignacionRepository asignacionRepository;
    private PlantaReciclajeRepository plantaRepository;
    private ContenedorRepository contenedorRepository;
    private PersonalRepository personalRepository;
    private IGatewayPlantaReciclaje gateway;
    private AsignacionService service;

    @BeforeEach
    void setUp() {

        asignacionRepository = mock(AsignacionRepository.class);
        plantaRepository = mock(PlantaReciclajeRepository.class);
        contenedorRepository = mock(ContenedorRepository.class);
        personalRepository = mock(PersonalRepository.class);
        gateway = mock(IGatewayPlantaReciclaje.class);

        Map<Long, Asignacion> bdAsignaciones = new HashMap<>();
        AtomicLong seqAsignacion = new AtomicLong(1L);

        when(asignacionRepository.save(any(Asignacion.class)))
                .thenAnswer(inv -> {

                    Asignacion a = inv.getArgument(0);

                    if (a.getId() == null) {
                        a.setId(seqAsignacion.getAndIncrement());
                    }

                    bdAsignaciones.put(a.getId(), a);
                    return a;
                });

        when(asignacionRepository.findById(any()))
                .thenAnswer(inv ->
                        Optional.ofNullable(
                                bdAsignaciones.get(inv.getArgument(0))));

        when(asignacionRepository.findByPlantaIdAndFechaBetween(
                any(), any(), any()))
                .thenAnswer(inv -> {

                    Long idPlanta = inv.getArgument(0);
                    LocalDate ini = inv.getArgument(1);
                    LocalDate fin = inv.getArgument(2);

                    return bdAsignaciones.values().stream()
                            .filter(a -> a.getPlanta().getId().equals(idPlanta)
                                    && !a.getFecha().isBefore(ini)
                                    && !a.getFecha().isAfter(fin))
                            .toList();
                });

        when(plantaRepository.findById(1L))
                .thenReturn(Optional.of(crearPlanta(1L)));

        when(personalRepository.findById(1L))
                .thenReturn(Optional.of(crearPersonal(1L)));

        when(contenedorRepository.findById(1L))
                .thenReturn(Optional.of(crearContenedor(1L)));

        when(contenedorRepository.findById(2L))
                .thenReturn(Optional.of(crearContenedor(2L)));

        when(contenedorRepository.findById(3L))
                .thenReturn(Optional.of(crearContenedor(3L)));

        service = new AsignacionService(
                asignacionRepository,
                plantaRepository,
                contenedorRepository,
                personalRepository,
                planta -> gateway);
    }

    private PlantaReciclaje crearPlanta(Long id) {

        PlantaReciclaje planta = mock(PlantaReciclaje.class);
        when(planta.getId()).thenReturn(id);

        return planta;
    }

    private Personal crearPersonal(Long id) {

        Personal personal = mock(Personal.class);
        when(personal.getId()).thenReturn(id);

        return personal;
    }

    private Contenedor crearContenedor(Long id) {

        Contenedor contenedor = mock(Contenedor.class);

        when(contenedor.getId()).thenReturn(id);
        when(contenedor.getEstados()).thenReturn(List.of());

        return contenedor;
    }

    private AsignacionDTO crearDTO(
            Long idPlanta,
            Long idPersonal,
            List<Long> ids,
            LocalDate fecha) {

        return new AsignacionDTO(
                null, idPlanta, ids, fecha, 0, idPersonal);
    }

    private AsignacionDTO crearAsignacion(
            Long idPlanta,
            LocalDate fecha) {

        return service.crearAsignacion(
                crearDTO(idPlanta, 1L, Arrays.asList(1L), fecha));
    }

    @Test
    void crear_datosValidos_devuelveDTOConLosDatosEsperados() {

        AsignacionDTO dto = crearDTO(
                1L, 1L, Arrays.asList(1L, 2L), FECHA);

        AsignacionDTO resultado = service.crearAsignacion(dto);

        assertNotNull(resultado);
        assertNotNull(resultado.getId());
        assertEquals(1L, resultado.getIdPlanta());
        assertEquals(1L, resultado.getIdPersonal());
        assertEquals(FECHA, resultado.getFecha());
        assertEquals(Arrays.asList(1L, 2L), resultado.getIdsContenedores());
    }

    @Test
    void crear_mantieneElOrdenDeLosContenedores() {

        AsignacionDTO resultado = service.crearAsignacion(
                crearDTO(1L, 1L, Arrays.asList(3L, 1L, 2L), FECHA));

        assertEquals(
                Arrays.asList(3L, 1L, 2L),
                resultado.getIdsContenedores());
    }

    @Test
    void crear_laAsignacionQuedaGuardadaYSePuedeConsultar() {

        AsignacionDTO creada = service.crearAsignacion(
                crearDTO(1L, 1L, Arrays.asList(1L), FECHA));

        AsignacionDTO consultada = service.consultar(creada.getId());

        assertEquals(creada.getId(), consultada.getId());
        assertEquals(creada.getIdPlanta(), consultada.getIdPlanta());
    }

    @Test
    void crear_notificaAlGatewayConFechaYNumeroDeContenedores() {

        service.crearAsignacion(
                crearDTO(1L, 1L, Arrays.asList(1L, 2L), FECHA));

        verify(gateway).notificarAsignacion(
                eq(FECHA), eq(2), anyInt());
    }

    @Test
    void crear_gatewayRechazaLaNotificacion_lanzaExcepcionYNoGuarda() {

        doThrow(new IllegalArgumentException("Capacidad insuficiente"))
                .when(gateway)
                .notificarAsignacion(
                        any(LocalDate.class), anyInt(), anyInt());

        AsignacionDTO dto = crearDTO(
                1L, 1L, Arrays.asList(1L), FECHA);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.crearAsignacion(dto));

        assertTrue(service.consultarAsignaciones(
                1L, FECHA.minusYears(1), FECHA.plusYears(1)).isEmpty());
    }

    @Test
    void crear_gatewayNoDisponible_lanzaIllegalStateYNoGuarda() {

        doThrow(new IllegalStateException("Error de conexión"))
                .when(gateway)
                .notificarAsignacion(
                        any(LocalDate.class), anyInt(), anyInt());

        AsignacionDTO dto = crearDTO(
                1L, 1L, Arrays.asList(1L), FECHA);

        assertThrows(
                IllegalStateException.class,
                () -> service.crearAsignacion(dto));

        assertTrue(service.consultarAsignaciones(
                1L, FECHA.minusYears(1), FECHA.plusYears(1)).isEmpty());
    }

    @Test
    void crear_dtoNulo_lanzaExcepcion() {

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.crearAsignacion(null));

        assertEquals(
                "Datos de asignación incompletos",
                ex.getMessage());
    }

    @Test
    void crear_datosIncompletos_lanzaExcepcion() {

        assertThrows(IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(null, 1L, Arrays.asList(1L), FECHA)));

        assertThrows(IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, null, Arrays.asList(1L), FECHA)));

        assertThrows(IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, 1L, Arrays.asList(1L), null)));

        assertThrows(IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, 1L, null, FECHA)));

        assertThrows(IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, 1L, Arrays.asList(), FECHA)));
    }

    @Test
    void crear_plantaInexistente_lanzaExcepcion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(99L, 1L, Arrays.asList(1L), FECHA)));
    }

    @Test
    void crear_empleadoInexistente_lanzaExcepcion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, 99L, Arrays.asList(1L), FECHA)));
    }

    @Test
    void crear_contenedorInexistente_lanzaExcepcionConElId() {

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.crearAsignacion(
                        crearDTO(1L, 1L, Arrays.asList(1L, 99L), FECHA)));

        assertEquals("Contenedor no encontrado: 99", ex.getMessage());
    }

    @Test
    void consultar_idInexistente_lanzaExcepcion() {

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.consultar(12345L));

        assertEquals("Asignación no encontrada", ex.getMessage());
    }

    @Test
    void consultarAsignaciones_filtraPorRangoYPlanta() {

        when(plantaRepository.findById(2L))
                .thenReturn(Optional.of(crearPlanta(2L)));

        crearAsignacion(1L, FECHA);
        crearAsignacion(1L, FECHA.plusDays(3));
        crearAsignacion(1L, FECHA.plusDays(30));
        crearAsignacion(2L, FECHA);

        List<AsignacionDTO> resultado =
                service.consultarAsignaciones(
                        1L, FECHA, FECHA.plusDays(7));

        assertEquals(2, resultado.size());
    }
}