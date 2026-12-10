package peru.edu.uls.ucos.operacionesrest.carrito;

// Estados posibles de un carrito de compras.
// ACTIVO    -> el cliente puede agregar, modificar o quitar productos.
// PROCESADO -> el carrito ya generó un pedido y queda solo como historial.
public enum EstadoCarrito {
    ACTIVO,
    PROCESADO
}
