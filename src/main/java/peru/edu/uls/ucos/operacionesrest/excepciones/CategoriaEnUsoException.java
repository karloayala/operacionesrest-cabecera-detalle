package peru.edu.uls.ucos.operacionesrest.excepciones;

// Se lanza al intentar eliminar una categoría que todavía tiene productos asociados (HTTP 409).
public class CategoriaEnUsoException extends RuntimeException {
    public CategoriaEnUsoException(String mensaje) {
        super(mensaje);
    }
}
