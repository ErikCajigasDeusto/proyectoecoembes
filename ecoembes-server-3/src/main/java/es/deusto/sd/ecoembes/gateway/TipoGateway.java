
package es.deusto.sd.ecoembes.gateway;

public enum TipoGateway {

    PLASSB,
    CONTSOCKET;

    public static TipoGateway desdeNombre(
            String nombre,
            String nombrePlasSB,
            String nombreContSocket) {

        if (nombre == null) {
            throw new IllegalArgumentException(
                    "El nombre de la planta no puede ser nulo");
        }

        if (nombre.equalsIgnoreCase(nombrePlasSB)) {
            return PLASSB;
        }

        if (nombre.equalsIgnoreCase(nombreContSocket)) {
            return CONTSOCKET;
        }

        throw new IllegalArgumentException(
                "No existe un gateway para la planta: " + nombre);
    }
}
