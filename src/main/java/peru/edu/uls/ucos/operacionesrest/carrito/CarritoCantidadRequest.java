package peru.edu.uls.ucos.operacionesrest.carrito;

// Nueva cantidad para una línea que ya existe en el carrito.
public record CarritoCantidadRequest(
    Integer cantidad
) {}
