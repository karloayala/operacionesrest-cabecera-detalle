package peru.edu.uls.ucos.operacionesrest.cuota;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cuotas")
public class CuotaController {

    private final CuotaService service;

    public CuotaController(CuotaService service) {
        this.service = service;
    }

    // 1. GET: Obtener una cuota por su ID (dueño de la venta o EMPLEADO)
    // curl -X GET http://localhost:8080/api/cuotas/1
    @GetMapping("/{id}")
    public ResponseEntity<CuotaResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarPorId(id));
    }

    // Nota: ya no existe "POST /api/cuotas". Las cuotas se generan al crear el plan de pago
    // (POST /api/planes-pago) y se pagan con POST /api/pagos.
}
