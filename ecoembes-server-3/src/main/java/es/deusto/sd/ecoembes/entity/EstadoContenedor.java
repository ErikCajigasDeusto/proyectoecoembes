
package es.deusto.sd.ecoembes.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class EstadoContenedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false)
    private int numeroEnvases;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NivelLlenado nivel;

    // Muchos estados pertenecen a un contenedor
    @ManyToOne
    @JoinColumn(name = "contenedor_id", nullable = false)
    private Contenedor contenedor;

    // Constructor sin parámetros (obligatorio para JPA)
    public EstadoContenedor() {
    }

    // Constructor original
    public EstadoContenedor(LocalDateTime fecha,
                            int numeroEnvases,
                            NivelLlenado nivel) {
        this.fecha = fecha;
        this.numeroEnvases = numeroEnvases;
        this.nivel = nivel;
    }

    // Getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public int getNumeroEnvases() {
        return numeroEnvases;
    }

    public void setNumeroEnvases(int numeroEnvases) {
        this.numeroEnvases = numeroEnvases;
    }

    public NivelLlenado getNivel() {
        return nivel;
    }

    public void setNivel(NivelLlenado nivel) {
        this.nivel = nivel;
    }

    public Contenedor getContenedor() {
        return contenedor;
    }

    public void setContenedor(Contenedor contenedor) {
        this.contenedor = contenedor;
    }

    // hashCode y equals
    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;

        if (obj == null || getClass() != obj.getClass())
            return false;

        EstadoContenedor other = (EstadoContenedor) obj;
        return id != null && Objects.equals(id, other.id);
    }
}
