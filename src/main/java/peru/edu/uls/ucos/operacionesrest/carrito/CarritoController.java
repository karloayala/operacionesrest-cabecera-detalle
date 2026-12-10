package peru.edu.uls.ucos.operacionesrest.carrito;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/carritos")
public class CarritoController {

    private final CarritoService service;

    public CarritoController(CarritoService service) {
        this.service = service;
    }

    // ===================== Mi carrito (cliente con sesión) =====================

    // 1. GET: Obtener el carrito ACTIVO del usuario con sesión (lo crea si no existe)
    // curl -X GET http://localhost:8080/api/carritos/mio
    @GetMapping("/mio")
    public ResponseEntity<CarritoResponse> consultarMiCarrito() {
        return ResponseEntity.ok(service.consultarMiCarrito());
    }

    // 2. POST: Agregar un producto a mi carrito (si ya estaba, suma la cantidad)
    // curl -X POST http://localhost:8080/api/carritos/mio/items -H "Content-Type: application/json" -d "{\"productoId\":1,\"cantidad\":2}"
    @PostMapping("/mio/items")
    public ResponseEntity<CarritoResponse> agregarAMiCarrito(@RequestBody CarritoItemRequest request) {
        return ResponseEntity.ok(service.agregarAMiCarrito(request));
    }

    // 3. PUT: Cambiar la cantidad de una línea de mi carrito
    // curl -X PUT http://localhost:8080/api/carritos/mio/items/5 -H "Content-Type: application/json" -d "{\"cantidad\":3}"
    @PutMapping("/mio/items/{detalleId}")
    public ResponseEntity<CarritoResponse> actualizarCantidad(@PathVariable Long detalleId,
                                                              @RequestBody CarritoCantidadRequest request) {
        return ResponseEntity.ok(service.actualizarCantidadEnMiCarrito(detalleId, request));
    }

    // 4. DELETE: Quitar una línea de mi carrito
    // curl -X DELETE http://localhost:8080/api/carritos/mio/items/5
    @DeleteMapping("/mio/items/{detalleId}")
    public ResponseEntity<CarritoResponse> quitarDeMiCarrito(@PathVariable Long detalleId) {
        return ResponseEntity.ok(service.quitarDeMiCarrito(detalleId));
    }

    // ===================== Consultas y registro (empleado) =====================

    // 5. GET: Obtener carrito por ID (dueño o EMPLEADO)
    // curl -X GET http://localhost:8080/api/carritos/1
    @GetMapping("/{id}")
    public ResponseEntity<CarritoResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarPorId(id));
    }

    // 6. POST: Registrar un carrito para un cliente (EMPLEADO)
    // curl -X POST http://localhost:8080/api/carritos -H "Content-Type: application/json" -d "{\"clienteId\":1,\"detalles\":[{\"productoId\":1,\"cantidad\":2}]}"
    @PostMapping
    public ResponseEntity<CarritoResponse> registrar(@RequestBody CarritoRequest request) {
        CarritoResponse response = service.registrarCarrito(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 7. GET: Obtener carrito activo por documento del cliente (EMPLEADO)
    // curl -X GET http://localhost:8080/api/carritos/documento/12345678
    @GetMapping("/documento/{documento}")
    public ResponseEntity<CarritoResponse> consultarPorDocumentoCliente(@PathVariable String documento) {
        return ResponseEntity.ok(service.consultarPorDocumentoCliente(documento));
    }
}
