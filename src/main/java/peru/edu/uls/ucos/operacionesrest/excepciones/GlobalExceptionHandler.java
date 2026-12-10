package peru.edu.uls.ucos.operacionesrest.excepciones;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

// Convierte las excepciones en respuestas JSON con el formato {"error": "mensaje"}.
// El frontend debe leer siempre el campo "error".
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(RecursoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarDuplicado(RecursoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(ProductoEnUsoException.class)
    public ResponseEntity<Map<String, String>> manejarProductoEnUso(ProductoEnUsoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(PedidoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarPedidoNoEncontrado(PedidoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(PedidoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarPedidoDuplicado(PedidoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DetallePedidoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarDetallePedidoNoEncontrado(DetallePedidoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DetallePedidoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarDetallePedidoDuplicado(DetallePedidoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(CarritoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarCarritoNoEncontrado(CarritoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(CarritoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarCarritoDuplicado(CarritoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DetalleCarritoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarDetalleCarritoNoEncontrado(DetalleCarritoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DetalleCarritoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> manejarDetalleCarritoDuplicado(DetalleCarritoDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(SinResultadosException.class)
    public ResponseEntity<Map<String, String>> manejarSinResultados(SinResultadosException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(StockInsuficienteException.class)
    public ResponseEntity<Map<String, String>> manejarStockInsuficiente(StockInsuficienteException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarArgumentoInvalido(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }

    // ===================== Reglas de negocio =====================

    // 403: el usuario intenta acceder a datos que no le pertenecen.
    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, String>> manejarAccesoDenegado(AccesoDenegadoException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    // 409: la operación no es válida para el estado actual (ej. pagar un pedido cancelado).
    @ExceptionHandler(OperacionNoPermitidaException.class)
    public ResponseEntity<Map<String, String>> manejarOperacionNoPermitida(OperacionNoPermitidaException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    // 409: se intenta eliminar una categoría que tiene productos.
    @ExceptionHandler(CategoriaEnUsoException.class)
    public ResponseEntity<Map<String, String>> manejarCategoriaEnUso(CategoriaEnUsoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    // ===================== Errores de base de datos y concurrencia =====================

    // 409: se violó una restricción única o de llave foránea (ej. dos registros iguales al mismo tiempo).
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> manejarIntegridadDatos(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",
                "La operación entra en conflicto con datos existentes. Actualiza la página e inténtalo de nuevo."));
    }

    // 409: otra transacción tenía bloqueado el mismo registro y no se pudo completar la operación.
    @ExceptionHandler({PessimisticLockingFailureException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<Map<String, String>> manejarConflictoConcurrencia(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",
                "Otro usuario está modificando este registro. Inténtalo de nuevo en unos segundos."));
    }

    // ===================== Errores de formato en la petición =====================

    // 400: el JSON enviado no se puede leer (ej. texto en un campo numérico).
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                "El cuerpo de la petición no tiene un formato válido."));
    }

    // 400: un parámetro de la URL tiene un tipo incorrecto (ej. /api/pedidos/abc).
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> manejarTipoParametro(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",
                "El parámetro '" + ex.getName() + "' tiene un valor no válido."));
    }
}
