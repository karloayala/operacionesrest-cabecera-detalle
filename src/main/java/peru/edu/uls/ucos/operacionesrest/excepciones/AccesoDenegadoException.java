package peru.edu.uls.ucos.operacionesrest.excepciones;

// Se lanza cuando un usuario intenta ver o modificar datos que no le pertenecen (HTTP 403).
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
