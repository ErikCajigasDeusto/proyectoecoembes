package es.deusto.sd.ecoembes.entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "asignaciones")
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private int totalEnvases;

    // Relaciones con otras entidades
    @ManyToOne
    @JoinColumn(name = "planta_id", nullable = false)
    private PlantaReciclaje planta;

    @ManyToOne
    @JoinColumn(name = "personal_id", nullable = false)
    private Personal personal;

    @ManyToMany
    @JoinTable(
        name = "asignacion_contenedor",
        joinColumns = @JoinColumn(name = "asignacion_id"),
        inverseJoinColumns = @JoinColumn(name = "contenedor_id")
    )
    private List<Contenedor> contenedores = new ArrayList<>();

    // Constructor sin parámetros (obligatorio para JPA)
    public Asignacion() {
    }

    // Constructor con parámetros
    public Asignacion(Long id, LocalDate fecha,
                      PlantaReciclaje planta, Personal personal) {
        this.id = id;
        this.fecha = fecha;
        this.planta = planta;
        this.personal = personal;
    }

    // Getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public int getTotalEnvases() {
        return totalEnvases;
    }

    public void setTotalEnvases(int totalEnvases) {
        this.totalEnvases = totalEnvases;
    }

    public PlantaReciclaje getPlanta() {
        return planta;
    }

    public void setPlanta(PlantaReciclaje planta) {
        this.planta = planta;
    }

    public Personal getPersonal() {
        return personal;
    }

    public void setPersonal(Personal personal) {
        this.personal = personal;
    }

    public List<Contenedor> getContenedores() {
        return contenedores;
    }

    public void setContenedores(List<Contenedor> contenedores) {
        this.contenedores = contenedores;
    }

    // Calcular el total de envases de la asignación
    public int calcularTotalEnvases() {
        int total = 0;

        for (Contenedor contenedor : contenedores) {
            EstadoContenedor ultimoEstado = null;

            // Buscar el último estado registrado hasta el final del día de la asignación
            for (EstadoContenedor estado : contenedor.getEstados()) {
                if (estado.getFecha() != null
                        && fecha != null
                        && !estado.getFecha().toLocalDate().isAfter(fecha)) {

                    if (ultimoEstado == null
                            || estado.getFecha().isAfter(
                                    ultimoEstado.getFecha())) {
                        ultimoEstado = estado;
                    }
                }
            }

            if (ultimoEstado != null) {
                total += ultimoEstado.getNumeroEnvases();
            }
        }

        this.totalEnvases = total;
        return total;
    }

    // hashCode y equals
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;

        Asignacion other = (Asignacion) obj;
        return Objects.equals(id, other.id);
    }
}