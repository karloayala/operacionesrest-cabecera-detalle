package peru.edu.uls.ucos.operacionesrest.carrito;

import java.util.List;

// Datos para que un EMPLEADO registre un carrito a nombre de un cliente.
// El estado siempre inicia en ACTIVO y los precios se toman del catálogo de productos.
public record CarritoRequest(
    Long clienteId,
    List<CarritoItemRequest> detalles
) {}
