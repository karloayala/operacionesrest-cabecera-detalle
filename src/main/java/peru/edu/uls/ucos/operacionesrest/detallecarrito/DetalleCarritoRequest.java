package peru.edu.uls.ucos.operacionesrest.detallecarrito;

// Producto y cantidad que se agregan a un carrito indicado por su ID.
// El precio unitario no se recibe: se toma del producto.
public record DetalleCarritoRequest(
    Long carritoId,
    Long productoId,
    Integer cantidad
) {}
