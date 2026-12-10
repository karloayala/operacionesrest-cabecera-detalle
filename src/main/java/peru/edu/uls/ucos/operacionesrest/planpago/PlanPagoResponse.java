package peru.edu.uls.ucos.operacionesrest.planpago;

import peru.edu.uls.ucos.operacionesrest.cuota.CuotaResponse;
import peru.edu.uls.ucos.operacionesrest.venta.EstadoVenta;

import java.util.List;

// tipoPago: "CONTADO" (1 cuota) o "CUOTAS" (2 a 12 cuotas).
public record PlanPagoResponse(
        Long id,
        String tipoPago,
        Integer cantCuotas,
        Long ventaId,
        Double totalVenta,
        EstadoVenta estadoVenta,
        List<CuotaResponse> cuotas
) {}
