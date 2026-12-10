package peru.edu.uls.ucos.operacionesrest.excepciones;

// Se lanza cuando una operación no es válida para el estado actual del recurso (HTTP 409).
// Ejemplo: pagar un pedido que ya fue cancelado o cancelar un pedido ya pagado.
public class OperacionNoPermitidaException extends RuntimeException {
    public OperacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
