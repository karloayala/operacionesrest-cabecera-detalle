package peru.edu.uls.ucos.operacionesrest.carrito;

// Producto y cantidad que se agregan al carrito.
// No se recibe precio: siempre se usa el precio actual del producto.
public record CarritoItemRequest(
    Long productoId,
    Integer cantidad
) {}
