package peru.edu.uls.ucos.operacionesrest.excepciones;

public class ProductoEnUsoException extends RuntimeException {
    public ProductoEnUsoException(String mensaje) {
        super(mensaje);
    }
}
