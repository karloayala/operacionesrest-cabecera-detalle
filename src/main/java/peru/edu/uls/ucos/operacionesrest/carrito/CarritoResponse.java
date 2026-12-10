package peru.edu.uls.ucos.operacionesrest.carrito;

import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoResponse;

import java.time.LocalDateTime;
import java.util.List;

public record CarritoResponse(
    Long id,
    LocalDateTime fechaCreacion,
    EstadoCarrito estado,
    Long clienteId,
    List<DetalleCarritoResponse> detalles,
    Double total
) {}
