package peru.edu.uls.ucos.operacionesrest.venta;

// Datos para finalizar la compra de un pedido PENDIENTE.
// cantCuotas: 1 = contado, 2 a 12 = en cuotas mensuales.
// metodo: EFECTIVO, TARJETA, TRANSFERENCIA, YAPE o PLIN (con este se paga la 1.ª cuota).
public record FinalizarCompraRequest(
        Long pedidoId,
        Integer cantCuotas,
        String metodo
) {}
