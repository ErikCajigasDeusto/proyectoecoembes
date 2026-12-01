package es.deusto.sd.ecoembes.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.deusto.sd.ecoembes.dao.ContenedorRepository;
import es.deusto.sd.ecoembes.entity.Contenedor;
import es.deusto.sd.ecoembes.entity.EstadoContenedor;
import es.deusto.sd.ecoembes.entity.NivelLlenado;

@Service
public class AlertaService {

    private final ContenedorRepository contenedorRepository;
    private boolean alertaActiva = false;

    public AlertaService(ContenedorRepository contenedorRepository) {
        this.contenedorRepository = contenedorRepository;
    }

    @Transactional(readOnly = true)
    public void evaluarSaturacion() {
        List<Contenedor> contenedores = contenedorRepository.findAll();
        int totalContenedores = contenedores.size();

        if (totalContenedores == 0) {
            alertaActiva = false;
            return;
        }

        int contenedoresSaturados = 0;
        for (Contenedor contenedor : contenedores) {
            List<EstadoContenedor> historial = contenedor.getEstados();
            if (historial != null && !historial.isEmpty()) {
                EstadoContenedor ultimoEstado = historial.stream()
                        .max(Comparator.comparing(EstadoContenedor::getFecha))
                        .orElse(null);

                if (ultimoEstado != null && (ultimoEstado.getNivel() == NivelLlenado.NARANJA
                        || ultimoEstado.getNivel() == NivelLlenado.ROJO)) {
                    contenedoresSaturados++;
                }
            }
        }

        double porcentajeSaturacion = (contenedoresSaturados * 100.0) / totalContenedores;
        boolean nuevaAlertaActiva = porcentajeSaturacion > 80.0;

        // Solo notificar cuando la alerta pasa de inactiva a activa
        if (nuevaAlertaActiva && !alertaActiva) {
            System.out.println("[ALERTA SATURACIÓN] Se ha superado el 80 % de contenedores en nivel alto (NARANJA/ROJO) ("
                    + String.format("%.2f", porcentajeSaturacion) + "%). Notificando por correo al personal de Ecoembes...");
        }

        alertaActiva = nuevaAlertaActiva;
    }
}