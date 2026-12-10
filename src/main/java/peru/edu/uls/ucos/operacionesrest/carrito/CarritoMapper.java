package peru.edu.uls.ucos.operacionesrest.carrito;

import org.springframework.stereotype.Component;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoMapper;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoResponse;

import java.util.List;

@Component
public class CarritoMapper {

    private final DetalleCarritoMapper detalleMapper;

    public CarritoMapper(DetalleCarritoMapper detalleMapper) {
        this.detalleMapper = detalleMapper;
    }

    // Todo carrito nuevo nace ACTIVO.
    public Carrito aEntidad(Cliente cliente) {
        return new Carrito(EstadoCarrito.ACTIVO, cliente);
    }

    public CarritoResponse aRespuesta(Carrito carrito) {
        List<DetalleCarritoResponse> detalles = carrito.getDetalles() == null
                ? List.of()
                : carrito.getDetalles().stream().map(detalleMapper::aRespuesta).toList();

        return new CarritoResponse(
            carrito.getId(),
            carrito.getFechaCreacion(),
            carrito.getEstado(),
            carrito.getCliente() != null ? carrito.getCliente().getId() : null,
            detalles,
            carrito.calcularTotal()
        );
    }
}
