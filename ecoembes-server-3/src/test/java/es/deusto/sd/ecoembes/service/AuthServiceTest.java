package es.deusto.sd.ecoembes.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.deusto.sd.ecoembes.dao.PersonalRepository;
import es.deusto.sd.ecoembes.entity.Personal;

class AuthServiceTest {

    private static final String EMAIL = "ana.garcia@ecoembes.es";
    private static final String PASSWORD = "password123";

    private PersonalRepository personalRepository;
    private AuthService service;
    private Personal empleado;

    @BeforeEach
    void setUp() {
        personalRepository = mock(PersonalRepository.class);
        service = new AuthService(personalRepository);
        empleado = new Personal(1L, "Ana García", EMAIL, PASSWORD);

        when(personalRepository.findByEmail(EMAIL)).thenReturn(Optional.of(empleado));
    }

    @Test
    void logsInWithValidCredentialsAndInvalidatesTokenOnLogout() {
        Long token = service.login(EMAIL, PASSWORD);

        assertNotNull(token);
        assertSame(empleado, service.validarToken(token));

        service.logout(token);

        assertThrows(SecurityException.class, () -> service.validarToken(token));
    }

    @Test
    void generatesDistinctTokensForConsecutiveLogins() {
        Long token1 = service.login(EMAIL, PASSWORD);
        Long token2 = service.login(EMAIL, PASSWORD);

        assertNotNull(token1);
        assertNotNull(token2);
        assertNotEquals(token1, token2);
    }

    @Test
    void rejectsUnknownUsersAndIncorrectPasswords() {
        assertThrows(IllegalArgumentException.class,
                () -> service.login(EMAIL, "wrong-password"));
        assertThrows(IllegalArgumentException.class,
                () -> service.login("desconocido@ecoembes.es", PASSWORD));
    }

    @Test
    void rejectsMissingEmailOrPassword() {
        assertThrows(IllegalArgumentException.class,
                () -> service.login(null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.login(EMAIL, null));
    }

    @Test
    void rejectsNullOrUnknownTokensAndHandlesUnknownLogoutSafely() {
        assertThrows(SecurityException.class, () -> service.validarToken(null));
        assertThrows(SecurityException.class, () -> service.validarToken(999999999L));

        assertDoesNotThrow(() -> service.logout(null));
        assertDoesNotThrow(() -> service.logout(999999999L));
    }
}