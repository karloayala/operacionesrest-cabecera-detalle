package peru.edu.uls.ucos.operacionesrest.detallecarrito;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.carrito.Carrito;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoRepository;
import peru.edu.uls.ucos.operacionesrest.excepciones.CarritoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.DetalleCarritoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.StockInsuficienteException;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

import java.util.List;

// Reglas de negocio de las líneas del carrito: agregar, cambiar cantidad y quitar productos.
@Service
public class DetalleCarritoService {

    private final DetalleCarritoRepository detalleRepository;
    private final DetalleCarritoMapper detalleMapper;
    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioActual usuarioActual;

    public DetalleCarritoService(DetalleCarritoRepository detalleRepository,
                                DetalleCarritoMapper detalleMapper,
                                CarritoRepository carritoRepository,
                                ProductoRepository productoRepository,
                                UsuarioActual usuarioActual) {
        this.detalleRepository = detalleRepository;
        this.detalleMapper = detalleMapper;
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
        this.usuarioActual = usuarioActual;
    }

    // POST /api/detalle-carrito: agrega un producto a un carrito indicado por ID.
    // Solo el dueño del carrito o un EMPLEADO pueden hacerlo.
    @Transactional
    public DetalleCarritoResponse agregarDetalle(DetalleCarritoRequest request) {
        if (request == null || request.carritoId() == null) {
            throw new IllegalArgumentException("El ID del carrito es obligatorio.");
        }
        Carrito carrito = carritoRepository.buscarPorIdConBloqueo(request.carritoId())
                .orElseThrow(() -> new CarritoNoEncontradoException(
                        "Carrito no encontrado con ID: " + request.carritoId()));
        usuarioActual.validarDuenoOEmpleado(carrito.getCliente());

        DetalleCarrito detalle = agregarProducto(carrito, request.productoId(), request.cantidad());
        carritoRepository.saveAndFlush(carrito);
        return detalleMapper.aRespuesta(detalle);
    }

    // Agrega un producto al carrito. Si ya estaba, suma la cantidad en la misma línea.
    // Valida que el carrito esté ACTIVO y que exista stock suficiente en ese momento.
    @Transactional
    public DetalleCarrito agregarProducto(Carrito carrito, Long productoId, Integer cantidad) {
        validarCarritoActivo(carrito);
        validarCantidad(cantidad);
        if (productoId == null) {
            throw new IllegalArgumentException("El ID del producto es obligatorio.");
        }

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con ID: " + productoId));

        DetalleCarrito detalle = carrito.buscarDetallePorProducto(productoId).orElse(null);
        int cantidadTotal = cantidad + (detalle == null ? 0 : detalle.getCantidad());
        validarStock(producto, cantidadTotal);

        if (detalle == null) {
            detalle = detalleMapper.aEntidad(carrito, producto, cantidad);
            carrito.agregarDetalle(detalle);
        } else {
            detalle.setCantidad(cantidadTotal);
            detalle.setPrecioUnitario(producto.getPrecio()); // se actualiza al precio vigente
        }
        return detalle;
    }

    // Cambia la cantidad de una línea del carrito.
    @Transactional
    public DetalleCarrito actualizarCantidad(Carrito carrito, Long detalleId, Integer cantidad) {
        validarCarritoActivo(carrito);
        validarCantidad(cantidad);

        DetalleCarrito detalle = buscarDetalleDelCarrito(carrito, detalleId);
        validarStock(detalle.getProducto(), cantidad);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(detalle.getProducto().getPrecio());
        return detalle;
    }

    // Quita una línea del carrito.
    @Transactional
    public void quitarProducto(Carrito carrito, Long detalleId) {
        validarCarritoActivo(carrito);
        DetalleCarrito detalle = buscarDetalleDelCarrito(carrito, detalleId);
        carrito.eliminarDetalle(detalle);
    }

    @Transactional(readOnly = true)
    public DetalleCarritoResponse consultarPorId(Long id) {
        DetalleCarrito detalle = detalleRepository.findById(id)
                .orElseThrow(() -> new DetalleCarritoNoEncontradoException(
                        "Detalle de carrito no encontrado con ID: " + id));
        usuarioActual.validarDuenoOEmpleado(detalle.getCarrito().getCliente());
        return detalleMapper.aRespuesta(detalle);
    }

    @Transactional(readOnly = true)
    public List<DetalleCarritoResponse> listarPorCarrito(Long carritoId) {
        Carrito carrito = carritoRepository.findById(carritoId)
                .orElseThrow(() -> new CarritoNoEncontradoException(
                        "Carrito no encontrado con ID: " + carritoId));
        usuarioActual.validarDuenoOEmpleado(carrito.getCliente());

        return detalleRepository.findByCarritoId(carritoId)
                .stream()
                .map(detalleMapper::aRespuesta)
                .toList();
    }

    // ===================== Validaciones privadas =====================

    private DetalleCarrito buscarDetalleDelCarrito(Carrito carrito, Long detalleId) {
        return carrito.getDetalles().stream()
                .filter(detalle -> detalle.getId() != null && detalle.getId().equals(detalleId))
                .findFirst()
                .orElseThrow(() -> new DetalleCarritoNoEncontradoException(
                        "El producto con detalle ID " + detalleId + " no está en el carrito."));
    }

    private void validarCarritoActivo(Carrito carrito) {
        if (!carrito.estaActivo()) {
            throw new OperacionNoPermitidaException(
                    "El carrito ya fue procesado y no se puede modificar.");
        }
    }

    private void validarCantidad(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
    }

    // Revisión rápida de stock al armar el carrito.
    // La reserva definitiva (con bloqueo) se hace al generar el pedido.
    private void validarStock(Producto producto, int cantidadSolicitada) {
        int stock = producto.getStock() == null ? 0 : producto.getStock();
        if (stock < cantidadSolicitada) {
            throw new StockInsuficienteException(
                    "Stock insuficiente para " + producto.getNombre()
                            + ". Disponible: " + stock + ", solicitado: " + cantidadSolicitada + ".");
        }
    }
}
