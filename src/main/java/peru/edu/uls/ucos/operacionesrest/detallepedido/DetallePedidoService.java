package peru.edu.uls.ucos.operacionesrest.detallepedido;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.excepciones.DetallePedidoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.PedidoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.pedido.Pedido;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;

// Consultas y armado de las líneas de un pedido.
// Las líneas solo se crean a partir del carrito (ver PedidoService), no se agregan sueltas.
@Service
public class DetallePedidoService {

    private final DetallePedidoRepository detalleRepository;
    private final DetallePedidoMapper detalleMapper;
    private final PedidoRepository pedidoRepository;
    private final UsuarioActual usuarioActual;

    public DetallePedidoService(DetallePedidoRepository detalleRepository,
                                DetallePedidoMapper detalleMapper,
                                PedidoRepository pedidoRepository,
                                UsuarioActual usuarioActual) {
        this.detalleRepository = detalleRepository;
        this.detalleMapper = detalleMapper;
        this.pedidoRepository = pedidoRepository;
        this.usuarioActual = usuarioActual;
    }

    @Transactional(readOnly = true)
    public DetallePedidoResponse consultarPorId(Long id) {
        DetallePedido detalle = detalleRepository.findById(id)
                .orElseThrow(() -> new DetallePedidoNoEncontradoException(
                        "Detalle de pedido no encontrado con ID: " + id));
        usuarioActual.validarDuenoOEmpleado(detalle.getPedido().getCliente());
        return detalleMapper.aRespuesta(detalle);
    }

    @Transactional(readOnly = true)
    public List<DetallePedidoResponse> listarPorPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new PedidoNoEncontradoException("Pedido no encontrado con ID: " + pedidoId));
        usuarioActual.validarDuenoOEmpleado(pedido.getCliente());

        return detalleRepository.findByPedidoId(pedidoId)
                .stream()
                .map(detalleMapper::aRespuesta)
                .toList();
    }

    // Crea una línea del pedido con el precio indicado y actualiza el total del pedido.
    // El stock ya debe haber sido reservado por quien llama a este método.
    public DetallePedido agregarDetalleA(Pedido pedido, Producto producto, Integer cantidad, Double precioUnitario) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del detalle debe ser mayor que cero.");
        }
        if (precioUnitario == null || precioUnitario < 0) {
            throw new IllegalArgumentException("El precio unitario debe ser mayor o igual que cero.");
        }

        DetallePedido detalle = detalleMapper.aEntidad(pedido, producto, cantidad, precioUnitario);
        pedido.agregarDetalle(detalle);

        double totalActual = pedido.getTotal() == null ? 0.0 : pedido.getTotal();
        pedido.setTotal(totalActual + cantidad * precioUnitario);
        return detalle;
    }
}
