package peru.edu.uls.ucos.operacionesrest.venta;

import peru.edu.uls.ucos.operacionesrest.pago.PagoResponse;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPagoResponse;

// Resultado de finalizar la compra: la venta creada, su plan de cuotas y el pago de la 1.ª cuota.
// Sirve al frontend para mostrar el "comprobante" de la compra.
public record CompraFinalizadaResponse(
        VentaResponse venta,
        PlanPagoResponse planPago,
        PagoResponse primerPago
) {}
