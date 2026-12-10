package peru.edu.uls.ucos.operacionesrest.pedido;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    // ===================== Consultas =====================

    // 1. GET: Obtener todos los pedidos con sus detalles y productos (EMPLEADO)
    // curl -X GET http://localhost:8080/api/pedidos
    @GetMapping
    public ResponseEntity<List<PedidoResponse>> consultarTodos() {
        return ResponseEntity.ok(pedidoService.consultarTodosConDetallesYProductos());
    }

    // 2. GET: Obtener los pedidos del usuario con sesión
    // curl -X GET http://localhost:8080/api/pedidos/mios
    @GetMapping("/mios")
    public ResponseEntity<List<PedidoResponse>> consultarMisPedidos() {
        return ResponseEntity.ok(pedidoService.consultarMisPedidos());
    }

    // 3. GET: Obtener un pedido por su ID (dueño o EMPLEADO)
    // curl -X GET http://localhost:8080/api/pedidos/1
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> consultarPedidoPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.consultarPedidoPorId(id));
    }

    // 4. GET: Obtener pedidos por el documento del cliente (EMPLEADO)
    // curl -X GET http://localhost:8080/api/pedidos/documento/12345678
    @GetMapping("/documento/{documento}")
    public ResponseEntity<List<PedidoResponse>> consultarPorDocumentoCliente(@PathVariable String documento) {
        return ResponseEntity.ok(pedidoService.consultarPorDocumentoCliente(documento));
    }

    // 5. GET: Obtener pedidos por su estado: PENDIENTE, COMPLETADO o CANCELADO (EMPLEADO)
    // curl -X GET http://localhost:8080/api/pedidos/estado/PENDIENTE
    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<PedidoResponse>> consultarPorEstado(@PathVariable String estado) {
        return ResponseEntity.ok(pedidoService.consultarPorEstado(estado));
    }

    // 6. GET: Obtener pedidos de un cliente por su ID (dueño o EMPLEADO)
    // curl -X GET http://localhost:8080/api/pedidos/cliente/1
    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<List<PedidoResponse>> consultarPorCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(pedidoService.consultarPorCliente(clienteId));
    }

    // ===================== Proceso: generar y cancelar pedido =====================

    // 7. POST: Generar un pedido con el carrito ACTIVO del usuario con sesión (reserva stock)
    // curl -X POST http://localhost:8080/api/pedidos/mi-carrito
    @PostMapping("/mi-carrito")
    public ResponseEntity<PedidoResponse> generarPedidoDesdeMiCarrito() {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.generarPedidoDesdeMiCarrito());
    }

    // 8. POST: Generar un pedido a partir de un carrito por su ID (dueño o EMPLEADO)
    // curl -X POST http://localhost:8080/api/pedidos/crear-pedido/2
    @PostMapping("/crear-pedido/{carritoId}")
    public ResponseEntity<PedidoResponse> crearPedido(@PathVariable Long carritoId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.crearPedido(carritoId));
    }

    // 9. PUT: Cancelar un pedido PENDIENTE y devolver el stock reservado (dueño o EMPLEADO)
    // curl -X PUT http://localhost:8080/api/pedidos/4/cancelar
    @PutMapping("/{id}/cancelar")
    public ResponseEntity<PedidoResponse> cancelarPedido(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.cancelarPedido(id));
    }
}
