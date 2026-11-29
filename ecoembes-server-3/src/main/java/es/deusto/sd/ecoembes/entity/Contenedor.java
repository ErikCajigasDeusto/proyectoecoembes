
package es.deusto.sd.ecoembes.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

@Entity
public class Contenedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String direccion;

    @Column(nullable = false)
    private int capacidadInicial;

    // Muchos contenedores pertenecen a una zona
    @ManyToOne
    @JoinColumn(name = "zona_id", nullable = false)
    private Zona zona;

    // Un contenedor puede tener muchos estados
    @OneToMany(
        mappedBy = "contenedor",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<EstadoContenedor> estados = new ArrayList<>();

    // Constructor sin parámetros (obligatorio para JPA)
    public Contenedor() {
    }

    // Constructor con parámetros
    public Contenedor(Long id, String direccion,
                      int capacidadInicial, Zona zona) {
        this.id = id;
        this.direccion = direccion;
        this.capacidadInicial = capacidadInicial;
        this.zona = zona;
    }

    // Getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public int getCapacidadInicial() {
        return capacidadInicial;
    }

    public void setCapacidadInicial(int capacidadInicial) {
        this.capacidadInicial = capacidadInicial;
    }

    public Zona getZona() {
        return zona;
    }

    public void setZona(Zona zona) {
        this.zona = zona;
    }

    public List<EstadoContenedor> getEstados() {
        return estados;
    }

    public void setEstados(List<EstadoContenedor> estados) {
        this.estados = estados;
    }

    // Registrar un nuevo estado del contenedor
    public void actualizarEstado(int envases, NivelLlenado nivel) {
        EstadoContenedor nuevoEstado = new EstadoContenedor(
                LocalDateTime.now(),
                envases,
                nivel
        );

        // Establecer la relación entre estado y contenedor
        nuevoEstado.setContenedor(this);
        estados.add(nuevoEstado);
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

        if (obj == null || getClass() != obj.getClass())
            return false;

        Contenedor other = (Contenedor) obj;

        // Dos entidades nuevas sin ID no deben considerarse iguales
        return id != null && Objects.equals(id, other.id);
    }
}
