package peru.edu.uls.ucos.operacionesrest.planpago;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/planes-pago")
public class PlanPagoController {

    private final PlanPagoService service;

    public PlanPagoController(PlanPagoService service) {
        this.service = service;
    }

    // 1. GET: Obtener un plan de pago por su ID (dueño de la venta o EMPLEADO)
    // curl -X GET http://localhost:8080/api/planes-pago/1
    @GetMapping("/{id}")
    public ResponseEntity<PlanPagoResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarPorId(id));
    }

    // 2. GET: Obtener el plan de pago de una venta (dueño de la venta o EMPLEADO)
    // curl -X GET http://localhost:8080/api/planes-pago/venta/1
    @GetMapping("/venta/{ventaId}")
    public ResponseEntity<PlanPagoResponse> consultarPorVenta(@PathVariable Long ventaId) {
        return ResponseEntity.ok(service.consultarPorVenta(ventaId));
    }

    // 3. GET: Simular las cuotas de un pedido antes de pagar (no guarda nada)
    // curl -X GET "http://localhost:8080/api/planes-pago/simulacion?pedidoId=1&cantCuotas=3"
    @GetMapping("/simulacion")
    public ResponseEntity<SimulacionPlanResponse> simular(@RequestParam Long pedidoId,
                                                         @RequestParam Integer cantCuotas) {
        return ResponseEntity.ok(service.simular(pedidoId, cantCuotas));
    }

    // El plan de pago ya no se registra aquí: se crea al finalizar la compra
    // (POST /api/ventas/finalizar-compra), junto con la venta y el pago de la 1.ª cuota.
}
