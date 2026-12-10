package peru.edu.uls.ucos.operacionesrest.venta;

// Estados posibles de una venta. La venta nace al finalizar la compra, ya con su plan de pago
// y la primera cuota pagada.
// EN_PAGO -> compra en cuotas: quedan cuotas pendientes.
// PAGADA  -> todas las cuotas están pagadas (una compra al contado nace directamente PAGADA).
public enum EstadoVenta {
    EN_PAGO,
    PAGADA,

    // Estados históricos que aún pueden existir en la base.
    PENDIENTE,
    CONFIRMADA,
    PGOCNTDO,
    CANCELADA,
    COMPLETADA,
    PAGANDO
}
