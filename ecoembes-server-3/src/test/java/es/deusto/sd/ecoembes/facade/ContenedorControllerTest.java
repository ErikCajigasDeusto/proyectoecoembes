package es.deusto.sd.ecoembes.facade;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import es.deusto.sd.ecoembes.dto.ContenedorDTO;
import es.deusto.sd.ecoembes.dto.EstadoDTO;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.EstadoContenedor;
import es.deusto.sd.ecoembes.entity.NivelLlenado;
import es.deusto.sd.ecoembes.entity.Zona;
import es.deusto.sd.ecoembes.service.AuthService;
import es.deusto.sd.ecoembes.service.ContenedorService;

class ContenedorControllerTest {

    private static final Long TOKEN = 123L;

    private ContenedorService contenedorService;
    private AuthService authService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        contenedorService = mock(ContenedorService.class);
        authService = mock(AuthService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ContenedorController(contenedorService, authService))
                .build();
    }

    @Test
    void crear_tokenValido_devuelve201() throws Exception {
        Zona zona = new Zona(1L, "48001");
        Contenedor creado = new Contenedor(1L, "Calle Mayor 10", 100, zona);

        when(contenedorService.crearContenedor(any(ContenedorDTO.class))).thenReturn(creado);

        mockMvc.perform(post("/contenedores")
                .param("token", String.valueOf(TOKEN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"direccion\":\"Calle Mayor 10\",\"codigoPostal\":\"48001\",\"capacidadInicial\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.codigoPostal").value("48001"));

        verify(authService).validarToken(TOKEN);
        verify(contenedorService).crearContenedor(any(ContenedorDTO.class));
    }

    @Test
    void crear_tokenInvalido_devuelve401() throws Exception {
        doThrow(new SecurityException("Token inválido")).when(authService).validarToken(TOKEN);

        mockMvc.perform(post("/contenedores")
                .param("token", String.valueOf(TOKEN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"direccion\":\"Calle Mayor 10\",\"codigoPostal\":\"48001\",\"capacidadInicial\":100}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(contenedorService);
    }

    @Test
    void actualizarEstado_datosValidos_devuelve200() throws Exception {
        EstadoContenedor estado = new EstadoContenedor(
                LocalDateTime.of(2026, 11, 16, 10, 0), 50, NivelLlenado.NARANJA);

        when(contenedorService.actualizarEstado(eq(1L), any(EstadoDTO.class))).thenReturn(estado);

        mockMvc.perform(put("/contenedores/1/estado")
                .param("token", String.valueOf(TOKEN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2026-11-16T10:00:00\",\"numeroEnvases\":50,\"nivel\":\"NARANJA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroEnvases").value(50))
                .andExpect(jsonPath("$.nivel").value("NARANJA"));
    }

    @Test
    void actualizarEstado_contenedorInexistente_devuelve404() throws Exception {
        when(contenedorService.actualizarEstado(eq(99L), any(EstadoDTO.class)))
                .thenThrow(new NoSuchElementException("No existe"));

        mockMvc.perform(put("/contenedores/99/estado")
                .param("token", String.valueOf(TOKEN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2026-11-16T10:00:00\",\"numeroEnvases\":50,\"nivel\":\"NARANJA\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void consultarEstado_tokenValido_devuelve200() throws Exception {
        LocalDate fecha = LocalDate.of(2026, 11, 16);
        EstadoContenedor estado = new EstadoContenedor(
                fecha.atTime(12, 0), 80, NivelLlenado.ROJO);

        when(contenedorService.consultarEstado(1L, fecha)).thenReturn(estado);

        mockMvc.perform(get("/contenedores/1/estado")
                .param("token", String.valueOf(TOKEN))
                .param("fecha", "2026-11-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("ROJO"));

        verify(authService).validarToken(TOKEN);
    }

    @Test
    void consultarUso_tokenValido_devuelve200() throws Exception {
        LocalDate ini = LocalDate.of(2026, 11, 1);
        LocalDate fin = LocalDate.of(2026, 11, 16);
        EstadoContenedor estado = new EstadoContenedor(
                LocalDateTime.of(2026, 11, 10, 9, 0), 40, NivelLlenado.VERDE);

        when(contenedorService.consultarUso(1L, ini, fin)).thenReturn(List.of(estado));

        mockMvc.perform(get("/contenedores/1/uso")
                .param("token", String.valueOf(TOKEN))
                .param("ini", "2026-11-01")
                .param("fin", "2026-11-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroEnvases").value(40));

        verify(authService).validarToken(TOKEN);
    }

    @Test
    void consultarZona_tokenValido_devuelve200() throws Exception {
        LocalDate fecha = LocalDate.of(2026, 11, 16);
        EstadoContenedor estado = new EstadoContenedor(
                fecha.atTime(10, 0), 30, NivelLlenado.VERDE);

        when(contenedorService.consultarZona("48001", fecha)).thenReturn(List.of(estado));

        mockMvc.perform(get("/contenedores/zona")
                .param("token", String.valueOf(TOKEN))
                .param("cp", "48001")
                .param("fecha", "2026-11-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nivel").value("VERDE"));

        verify(authService).validarToken(TOKEN);
    }
}