package peru.edu.uls.ucos.operacionesrest.venta;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    // 1. GET: Obtener todas las ventas, de la más reciente a la más antigua (EMPLEADO)
    // curl -X GET http://localhost:8080/api/ventas
    @GetMapping
    public ResponseEntity<List<VentaResponse>> consultarTodas() {
        return ResponseEntity.ok(ventaService.consultarTodas());
    }

    // 2. GET: Obtener las ventas (compras) del usuario con sesión
    // curl -X GET http://localhost:8080/api/ventas/mias
    @GetMapping("/mias")
    public ResponseEntity<List<VentaResponse>> consultarMisVentas() {
        return ResponseEntity.ok(ventaService.consultarMisVentas());
    }

    // 3. GET: Obtener una venta por su ID (dueño o EMPLEADO)
    // curl -X GET http://localhost:8080/api/ventas/1
    @GetMapping("/{id}")
    public ResponseEntity<VentaResponse> consultarVentaPorId(@PathVariable Long id) {
        return ResponseEntity.ok(ventaService.consultarVentaPorId(id));
    }

    // 4. GET: Obtener las ventas por su estado: EN_PAGO o PAGADA (EMPLEADO)
    // curl -X GET http://localhost:8080/api/ventas/estado/EN_PAGO
    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<VentaResponse>> consultarPorEstado(@PathVariable String estado) {
        return ResponseEntity.ok(ventaService.consultarPorEstado(estado));
    }

    // 5. GET: Obtener las ventas de un cliente por su ID (dueño o EMPLEADO)
    // curl -X GET http://localhost:8080/api/ventas/cliente/1
    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<List<VentaResponse>> consultarPorCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(ventaService.consultarPorCliente(clienteId));
    }

    // 6. POST: Finalizar la compra de un pedido PENDIENTE (dueño del pedido):
    //    crea la venta, el plan de pago (1 = contado, 2 a 12 = cuotas) y paga la 1.ª cuota.
    // curl -X POST http://localhost:8080/api/ventas/finalizar-compra -H "Content-Type: application/json" -d "{\"pedidoId\":1,\"cantCuotas\":3,\"metodo\":\"YAPE\"}"
    @PostMapping("/finalizar-compra")
    public ResponseEntity<CompraFinalizadaResponse> finalizarCompra(@RequestBody FinalizarCompraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.finalizarCompra(request));
    }

    // 7. GET: Obtener las ventas que contienen un producto específico en sus detalles (EMPLEADO)
    // curl -X GET http://localhost:8080/api/ventas/producto/2
    @GetMapping("/producto/{productoId}")
    public ResponseEntity<List<VentaResponse>> consultarPorProducto(@PathVariable Long productoId) {
        return ResponseEntity.ok(ventaService.consultarPorProducto(productoId));
    }
}
