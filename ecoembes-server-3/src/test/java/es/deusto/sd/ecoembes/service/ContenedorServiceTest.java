package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.dao.EstadoContenedorRepository;
import es.deusto.sd.ecoembes.dao.ZonaRepository;
import es.deusto.sd.ecoembes.dto.ContenedorDTO;
import es.deusto.sd.ecoembes.dto.EstadoDTO;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.EstadoContenedor;
import es.deusto.sd.ecoembes.entity.NivelLlenado;
import es.deusto.sd.ecoembes.entity.Zona;

class ContenedorServiceTest {

    private ContenedorRepository contenedorRepository;
    private ZonaRepository zonaRepository;
    private EstadoContenedorRepository estadoContenedorRepository;
    private AlertaService alertaService;
    private ContenedorService service;

    private LocalDateTime fecha;
    private Contenedor contenedor;

    @BeforeEach
    void setUp() {
        contenedorRepository = mock(ContenedorRepository.class);
        zonaRepository = mock(ZonaRepository.class);
        estadoContenedorRepository = mock(EstadoContenedorRepository.class);
        alertaService = mock(AlertaService.class);

        Map<Long, Contenedor> bdContenedores = new HashMap<>();
        Map<String, Zona> bdZonas = new HashMap<>();
        AtomicLong seqContenedor = new AtomicLong(1L);
        AtomicLong seqZona = new AtomicLong(1L);

        when(zonaRepository.findByCodigoPostal(any())).thenAnswer(inv ->
                Optional.ofNullable(bdZonas.get(inv.getArgument(0))));
        when(zonaRepository.save(any(Zona.class))).thenAnswer(inv -> {
            Zona z = inv.getArgument(0);
            if (z.getId() == null) z.setId(seqZona.getAndIncrement());
            bdZonas.put(z.getCodigoPostal(), z);
            return z;
        });

        when(contenedorRepository.save(any(Contenedor.class))).thenAnswer(inv -> {
            Contenedor c = inv.getArgument(0);
            if (c.getId() == null) c.setId(seqContenedor.getAndIncrement());
            bdContenedores.put(c.getId(), c);
            return c;
        });
        when(contenedorRepository.findById(any())).thenAnswer(inv ->
                Optional.ofNullable(bdContenedores.get(inv.getArgument(0))));
        when(contenedorRepository.findAll()).thenAnswer(inv -> new ArrayList<>(bdContenedores.values()));
        when(contenedorRepository.findByZonaCodigoPostal(any())).thenAnswer(inv -> {
            String cp = inv.getArgument(0);
            return bdContenedores.values().stream()
                    .filter(c -> c.getZona() != null && cp.equals(c.getZona().getCodigoPostal()))
                    .toList();
        });

        when(estadoContenedorRepository.save(any(EstadoContenedor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(estadoContenedorRepository.findByContenedorIdAndFechaBetween(any(), any(), any())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            LocalDateTime ini = inv.getArgument(1);
            LocalDateTime fin = inv.getArgument(2);
            Contenedor c = bdContenedores.get(id);
            if (c == null) return List.of();
            return c.getEstados().stream()
                    .filter(e -> !e.getFecha().isBefore(ini) && !e.getFecha().isAfter(fin))
                    .toList();
        });

        service = new ContenedorService(
                contenedorRepository, zonaRepository, estadoContenedorRepository, alertaService);

        fecha = LocalDateTime.of(2026, 11, 14, 10, 0);
        contenedor = service.crearContenedor(
                new ContenedorDTO(null, "Calle Mayor 10", "48001", 100));
    }

    @Test
    void createsContainerAndGeneratesSequentialId() {
        assertNotNull(contenedor.getId());
        assertEquals(1L, contenedor.getId());
        assertEquals("Calle Mayor 10", contenedor.getDireccion());
        assertEquals("48001", contenedor.getZona().getCodigoPostal());
    }

    @Test
    void ignoresManualIdInDtoAndGeneratesSequentialId() {
        Contenedor segundo = service.crearContenedor(
                new ContenedorDTO(12L, "Calle Nueva 20", "48002", 200));
        assertEquals(2L, segundo.getId());

        Contenedor tercero = service.crearContenedor(
                new ContenedorDTO(1L, "Calle Tercera 30", "48003", 150));
        assertEquals(3L, tercero.getId());
        assertEquals("Calle Mayor 10", service.obtenerPorId(1L).getDireccion());
    }

    @Test
    void rejectsInvalidContainerData() {
        assertThrows(IllegalArgumentException.class, () -> service.crearContenedor(null));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearContenedor(new ContenedorDTO(null, "", "48001", 100)));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearContenedor(new ContenedorDTO(null, "Calle", "48001", 0)));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearContenedor(new ContenedorDTO(null, "Calle", "", 100)));
    }

    @Test
    void updatesStateAndTriggersSaturationEvaluation() {
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha, 30, NivelLlenado.VERDE));
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha.plusHours(2), 70, NivelLlenado.NARANJA));

        List<EstadoContenedor> estados = contenedor.getEstados();
        assertEquals(2, estados.size());
        assertEquals(70, estados.get(1).getNumeroEnvases());
        assertEquals(NivelLlenado.NARANJA, estados.get(1).getNivel());

        verify(alertaService, times(2)).evaluarSaturacion();
    }

    @Test
    void rejectsStateForUnknownContainerAndCapacityOverflow() {
        assertThrows(NoSuchElementException.class,
                () -> service.actualizarEstado(999L, new EstadoDTO(fecha, 10, NivelLlenado.VERDE)));
        assertThrows(IllegalArgumentException.class,
                () -> service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha, 101, NivelLlenado.ROJO)));
        assertThrows(IllegalArgumentException.class,
                () -> service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha, 10, null)));
    }

    @Test
    void consultsLatestStateForDateAndZone() {
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha, 30, NivelLlenado.VERDE));
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha.plusHours(3), 85, NivelLlenado.ROJO));

        EstadoContenedor estadoDia = service.consultarEstado(contenedor.getId(), fecha.toLocalDate());
        assertNotNull(estadoDia);
        assertEquals(85, estadoDia.getNumeroEnvases());
        assertEquals(NivelLlenado.ROJO, estadoDia.getNivel());

        List<EstadoContenedor> estadosZona = service.consultarZona("48001", fecha.toLocalDate());
        assertEquals(1, estadosZona.size());
        assertEquals(NivelLlenado.ROJO, estadosZona.get(0).getNivel());
    }

    @Test
    void filtersUsageBetweenDates() {
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha.minusDays(2), 10, NivelLlenado.VERDE));
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha, 20, NivelLlenado.NARANJA));
        service.actualizarEstado(contenedor.getId(), new EstadoDTO(fecha.plusDays(2), 30, NivelLlenado.ROJO));

        List<EstadoContenedor> uso = service.consultarUso(
                contenedor.getId(), fecha.toLocalDate(), fecha.toLocalDate());

        assertEquals(1, uso.size());
        assertEquals(20, uso.get(0).getNumeroEnvases());
        assertEquals(NivelLlenado.NARANJA, uso.get(0).getNivel());
    }

    @Test
    void rejectsUsageForUnknownContainer() {
        assertThrows(NoSuchElementException.class,
                () -> service.consultarUso(999L, fecha.toLocalDate(), fecha.toLocalDate()));
    }

    @Test
    void rejectsInvalidUsageDateRange() {
        assertThrows(IllegalArgumentException.class,
                () -> service.consultarUso(contenedor.getId(), fecha.toLocalDate(), fecha.toLocalDate().minusDays(1)));
    }
}