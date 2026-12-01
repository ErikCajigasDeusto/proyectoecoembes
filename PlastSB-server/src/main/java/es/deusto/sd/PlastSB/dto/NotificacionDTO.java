
package es.deusto.sd.PlastSB.dto;

import java.time.LocalDate;

public class NotificacionDTO {

    private LocalDate fecha;
    private int numContenedores;
    private double totalEnvases;

    public NotificacionDTO() {
    }

    public NotificacionDTO(
            LocalDate fecha,
            int numContenedores,
            double totalEnvases) {

        this.fecha = fecha;
        this.numContenedores = numContenedores;
        this.totalEnvases = totalEnvases;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public int getNumContenedores() {
        return numContenedores;
    }

    public void setNumContenedores(int numContenedores) {
        this.numContenedores = numContenedores;
    }

    public double getTotalEnvases() {
        return totalEnvases;
    }

    public void setTotalEnvases(double totalEnvases) {
        this.totalEnvases = totalEnvases;
    }
}
