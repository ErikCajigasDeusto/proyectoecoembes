package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.EstadoContenedor;
import es.deusto.sd.ecoembes.entity.NivelLlenado;

class AlertaServiceTest {

    private static final String MENSAJE_ALERTA = "[ALERTA SATURACIÓN]";

    private ContenedorRepository contenedorRepository;
    private AlertaService alertaService;
    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream salida;

    @BeforeEach
    void setUp() {
        contenedorRepository = mock(ContenedorRepository.class);
        when(contenedorRepository.findAll()).thenReturn(new ArrayList<>());
        alertaService = new AlertaService(contenedorRepository);

        salida = new ByteArrayOutputStream();
        System.setOut(new PrintStream(salida));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    private Contenedor crearContenedor(Long id, NivelLlenado... niveles) {
        List<EstadoContenedor> historial = new ArrayList<>();
        LocalDateTime fechaBase = LocalDateTime.of(2026, 11, 19, 10, 0);

        for (int i = 0; i < niveles.length; i++) {
            EstadoContenedor estado = mock(EstadoContenedor.class);
            when(estado.getNivel()).thenReturn(niveles[i]);
            when(estado.getFecha()).thenReturn(fechaBase.plusMinutes(i));
            historial.add(estado);
        }
        return crearContenedorConHistorial(id, historial);
    }

    private Contenedor crearContenedorConHistorial(Long id, List<EstadoContenedor> historial) {
        Contenedor contenedor = mock(Contenedor.class);
        when(contenedor.getId()).thenReturn(id);
        when(contenedor.getEstados()).thenReturn(historial);
        return contenedor;
    }

    private void configurarContenedoresEnBD(int naranjas, int verdes) {
        List<Contenedor> lista = new ArrayList<>();
        long id = 1;
        for (int i = 0; i < naranjas; i++) {
            lista.add(crearContenedor(id++, NivelLlenado.NARANJA));
        }
        for (int i = 0; i < verdes; i++) {
            lista.add(crearContenedor(id++, NivelLlenado.VERDE));
        }
        when(contenedorRepository.findAll()).thenReturn(lista);
    }

    private int contarAlertasImpresas() {
        String texto = salida.toString();
        int count = 0;
        int idx = 0;
        while ((idx = texto.indexOf(MENSAJE_ALERTA, idx)) != -1) {
            count++;
            idx += MENSAJE_ALERTA.length();
        }
        return count;
    }

    @Test
    void evaluarSaturacion_sinContenedores_noHayAlerta() {
        alertaService.evaluarSaturacion();
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_todosNaranja_activaAlerta() {
        configurarContenedoresEnBD(5, 0);
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_todosRojo_activaAlerta() {
        when(contenedorRepository.findAll()).thenReturn(List.of(crearContenedor(1L, NivelLlenado.ROJO)));
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_ningunoNaranja_noActivaAlerta() {
        configurarContenedoresEnBD(0, 5);
        alertaService.evaluarSaturacion();
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_exactamente80Porciento_noActivaAlerta() {
        configurarContenedoresEnBD(4, 1);
        alertaService.evaluarSaturacion();
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_porEncimaDel80Porciento_activaAlerta() {
        configurarContenedoresEnBD(5, 1);
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_soloCuentaElEstadoMasRecienteDelHistorial() {
        when(contenedorRepository.findAll()).thenReturn(List.of(
                crearContenedor(1L, NivelLlenado.NARANJA, NivelLlenado.VERDE),
                crearContenedor(2L, NivelLlenado.VERDE, NivelLlenado.NARANJA)
        ));
        alertaService.evaluarSaturacion();
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_historialVacio_noCuentaComoSaturado() {
        when(contenedorRepository.findAll()).thenReturn(List.of(
                crearContenedor(1L),
                crearContenedor(2L, NivelLlenado.NARANJA)
        ));
        alertaService.evaluarSaturacion();
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_historialNulo_noLanzaExcepcionNiCuenta() {
        when(contenedorRepository.findAll()).thenReturn(List.of(crearContenedorConHistorial(1L, null)));
        assertDoesNotThrow(() -> alertaService.evaluarSaturacion());
        assertEquals(0, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_alertaYaActiva_noVuelveANotificar() {
        configurarContenedoresEnBD(5, 0);
        alertaService.evaluarSaturacion();
        alertaService.evaluarSaturacion();
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_alertaSeDesactivaYVuelveAActivarse_notificaDosVeces() {
        when(contenedorRepository.findAll()).thenReturn(List.of(crearContenedor(1L, NivelLlenado.NARANJA)));
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());

        when(contenedorRepository.findAll()).thenReturn(List.of(crearContenedor(1L, NivelLlenado.VERDE)));
        alertaService.evaluarSaturacion();
        assertEquals(1, contarAlertasImpresas());

        when(contenedorRepository.findAll()).thenReturn(List.of(crearContenedor(1L, NivelLlenado.NARANJA)));
        alertaService.evaluarSaturacion();
        assertEquals(2, contarAlertasImpresas());
    }

    @Test
    void evaluarSaturacion_mensajeIncluyeElPorcentajeConDosDecimales() {
        configurarContenedoresEnBD(5, 1);
        alertaService.evaluarSaturacion();
        String texto = salida.toString();
        assertTrue(texto.contains("83,33") || texto.contains("83.33"),
                "El mensaje debería incluir el porcentaje con dos decimales. Salida: " + texto);
    }
}