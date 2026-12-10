package peru.edu.uls.ucos.operacionesrest.planpago;

import java.util.List;

// Vista previa de las cuotas de un pedido, antes de finalizar la compra. No guarda nada.
public record SimulacionPlanResponse(
        Long pedidoId,
        Double total,
        Integer cantCuotas,
        String tipoPago,      // "CONTADO" (1 cuota) o "CUOTAS" (2 a 12)
        List<Double> montos   // monto de cada cuota, en orden
) {}
