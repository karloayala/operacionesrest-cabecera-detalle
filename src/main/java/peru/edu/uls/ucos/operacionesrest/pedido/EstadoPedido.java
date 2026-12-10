package peru.edu.uls.ucos.operacionesrest.pedido;

// Estados posibles de un pedido.
// PENDIENTE  -> el cliente generó el pedido y el stock quedó reservado. Aún no paga nada.
// COMPLETADO -> el cliente finalizó la compra (eligió plan y pagó la 1.ª cuota): se generó la venta.
// CANCELADO  -> se anuló antes de finalizar la compra y el stock reservado se devolvió.
public enum EstadoPedido {
    PENDIENTE,
    COMPLETADO,
    CANCELADO
}
