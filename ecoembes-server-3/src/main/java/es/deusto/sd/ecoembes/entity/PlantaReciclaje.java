
package es.deusto.sd.ecoembes.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "plantas_reciclaje")
public class PlantaReciclaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String direccion;

    @Column(nullable = false)
    private String codigoPostal;

    @Column(nullable = false, unique = true)
    private String nombre;

    // Las capacidades se consultan a PlasSB y ContSocket
    @Transient
    private List<CapacidadPlanta> capacidades = new ArrayList<>();

    // Una planta puede tener varias asignaciones
    @OneToMany(mappedBy = "planta")
    private List<Asignacion> asignaciones = new ArrayList<>();

    // Constructor sin parámetros (obligatorio para JPA)
    public PlantaReciclaje() {
    }

    // Constructor original: mantenemos el mismo orden
    public PlantaReciclaje(Long id, String direccion,
                          String codigoPostal, String nombre) {
        this.id = id;
        this.direccion = direccion;
        this.codigoPostal = codigoPostal;
        this.nombre = nombre;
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

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public List<CapacidadPlanta> getCapacidades() {
        return capacidades;
    }

    public void setCapacidades(List<CapacidadPlanta> capacidades) {
        this.capacidades = capacidades;
    }

    public List<Asignacion> getAsignaciones() {
        return asignaciones;
    }

    public void setAsignaciones(List<Asignacion> asignaciones) {
        this.asignaciones = asignaciones;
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

        PlantaReciclaje other = (PlantaReciclaje) obj;
        return id != null && Objects.equals(id, other.id);
    }
}
