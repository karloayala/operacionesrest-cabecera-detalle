package peru.edu.uls.ucos.operacionesrest.detallepedido;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/detalles")
public class DetallePedidoController {

    private final DetallePedidoService service;

    public DetallePedidoController(DetallePedidoService service) {
        this.service = service;
    }

    // 1. GET: Obtener detalle de pedido por su ID
    // curl -X GET http://localhost:8080/api/detalles/1
    @GetMapping("/{id}")
    public ResponseEntity<DetallePedidoResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarPorId(id));
    }

    // 2. GET: Listar detalles de un pedido por su ID
    // curl -X GET http://localhost:8080/api/detalles/pedido/1
    @GetMapping("/pedido/{pedidoId}")
    public ResponseEntity<List<DetallePedidoResponse>> listarPorPedido(@PathVariable Long pedidoId) {
        return ResponseEntity.ok(service.listarPorPedido(pedidoId));
    }

    // Nota: ya no existe "POST /api/detalles/agregar/{id}".
    // Las líneas de un pedido se crean únicamente desde el carrito (POST /api/pedidos/mi-carrito),
    // así el precio sale del catálogo y el stock se reserva con bloqueo.
}
