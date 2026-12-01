package es.deusto.sd.ecoembes.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.PersonalRepository;
import es.deusto.sd.ecoembes.entity.Personal;

@Service
public class AuthService {

    private final PersonalRepository personalRepository;

    // Sesiones activas en memoria (StateManagement)
    private final Map<Long, Personal> sesionesActivas = new ConcurrentHashMap<>();

    private static long ultimoToken = 0;

    public AuthService(PersonalRepository personalRepository) {
        this.personalRepository = personalRepository;
    }

    @Transactional(readOnly = true)
    public Long login(String email, String password) {
        if (email == null || password == null) {
            throw new IllegalArgumentException("Email o contraseña no válidos");
        }

        Personal empleado = personalRepository.findByEmail(email).orElse(null);

        if (empleado == null || !empleado.comprobarPassword(password)) {
            throw new IllegalArgumentException("Credenciales incorrectas");
        }

        Long token = generarToken();
        sesionesActivas.put(token, empleado);

        return token;
    }

    public void logout(Long token) {
        if (token != null) {
            sesionesActivas.remove(token);
        }
    }

    public Personal validarToken(Long token) {
        if (token == null) {
            throw new SecurityException("Token no válido");
        }

        Personal empleado = sesionesActivas.get(token);

        if (empleado == null) {
            throw new SecurityException("Sesión no válida o cerrada");
        }

        return empleado;
    }

    private static synchronized Long generarToken() {
        long ahora = System.currentTimeMillis();
        ultimoToken = Math.max(ahora, ultimoToken + 1);
        return ultimoToken;
    }
}