package peru.edu.uls.ucos.operacionesrest.cliente;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarClientePorId(id));
    }

    @GetMapping("/documento/{documento}")
    public ResponseEntity<ClienteResponse> consultarPorDocumento(@PathVariable String documento) {
        return ResponseEntity.ok(service.consultarClientePorDocumento(documento));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> actualizar(
            @PathVariable Long id,
            @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(service.actualizarCliente(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminarCliente(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ventas-mayores/{monto}")
    public ResponseEntity<?> obtenerClientesConVentasMayoresA(@PathVariable Double monto) {
        return ResponseEntity.ok(service.obtenerClientesConVentasMayoresA(monto));
    }

    @GetMapping("/compraron-producto/{idProducto}")
    public ResponseEntity<?> obtenerClientesQueCompraronProducto(@PathVariable Long idProducto) {
        return ResponseEntity.ok(service.obtenerClientesQueCompraronProducto(idProducto));
    }

    @PutMapping("/{id}/rol/empleado")
    public ResponseEntity<ClienteRolResponse> convertirAEmpleado(@PathVariable Long id) {
        return ResponseEntity.ok(service.convertirClienteAEmpleado(id));
    }
}