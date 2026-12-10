package peru.edu.uls.ucos.operacionesrest.pedido;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.carrito.Carrito;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoRepository;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoService;
import peru.edu.uls.ucos.operacionesrest.carrito.EstadoCarrito;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarrito;
import peru.edu.uls.ucos.operacionesrest.detallepedido.DetallePedido;
import peru.edu.uls.ucos.operacionesrest.detallepedido.DetallePedidoService;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.PedidoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.PedidoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoService;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// Proceso de negocio 1: GENERAR PEDIDO desde el carrito (con reserva de stock)
// y su cancelación. Finalizar la compra (pedido -> venta) está en VentaService.
@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final PedidoMapper pedidoMapper;
    private final ClienteRepository clienteRepository;
    private final CarritoRepository carritoRepository;
    private final CarritoService carritoService;
    private final DetallePedidoService detallePedidoService;
    private final ProductoService productoService;
    private final UsuarioActual usuarioActual;

    public PedidoService(PedidoRepository pedidoRepository,
                         PedidoMapper pedidoMapper,
                         ClienteRepository clienteRepository,
                         CarritoRepository carritoRepository,
                         CarritoService carritoService,
                         DetallePedidoService detallePedidoService,
                         ProductoService productoService,
                         UsuarioActual usuarioActual) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoMapper = pedidoMapper;
        this.clienteRepository = clienteRepository;
        this.carritoRepository = carritoRepository;
        this.carritoService = carritoService;
        this.detallePedidoService = detallePedidoService;
        this.productoService = productoService;
        this.usuarioActual = usuarioActual;
    }

    // ===================== Consultas =====================

    @Transactional(readOnly = true)
    public PedidoResponse consultarPedidoPorId(Long id) {
        Pedido pedido = pedidoRepository.buscarCompletoPorId(id)
                .orElseThrow(() -> new PedidoNoEncontradoException("Pedido no encontrado con ID: " + id));
        usuarioActual.validarDuenoOEmpleado(pedido.getCliente());
        return pedidoMapper.aRespuesta(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> consultarPorDocumentoCliente(String documento) {
        return pedidoRepository.buscarPorDocumentoCliente(documento)
                .stream()
                .map(pedidoMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> consultarTodosConDetallesYProductos() {
        return pedidoRepository.buscarTodosConDetallesYProductos()
                .stream()
                .map(pedidoMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> consultarPorEstado(String estado) {
        EstadoPedido estadoEnum = EstadoPedido.valueOf(estado.toUpperCase());
        return pedidoRepository.findByEstado(estadoEnum)
                .stream()
                .map(pedidoMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> consultarPorCliente(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con ID: " + clienteId));
        usuarioActual.validarDuenoOEmpleado(cliente);

        return pedidoRepository.findByClienteIdOrderByFechaDesc(clienteId)
                .stream()
                .map(pedidoMapper::aRespuesta)
                .toList();
    }

    // Pedidos del usuario con sesión, del más reciente al más antiguo.
    @Transactional(readOnly = true)
    public List<PedidoResponse> consultarMisPedidos() {
        Cliente cliente = usuarioActual.obtener();
        return pedidoRepository.findByClienteIdOrderByFechaDesc(cliente.getId())
                .stream()
                .map(pedidoMapper::aRespuesta)
                .toList();
    }

    // ===================== Proceso: generar pedido =====================

    // El cliente con sesión convierte su carrito ACTIVO en un pedido.
    @Transactional
    public PedidoResponse generarPedidoDesdeMiCarrito() {
        Cliente cliente = usuarioActual.obtener();
        // Solo se busca el ID: crearPedido() bloquea el carrito y lee su estado real.
        // Así, un doble clic no genera dos pedidos.
        Long carritoId = carritoRepository
                .buscarIdsPorClienteYEstado(cliente.getId(), EstadoCarrito.ACTIVO).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tu carrito está vacío."));
        return crearPedido(carritoId);
    }

    // Convierte un carrito en pedido. Pasos:
    // 1. Bloquea el carrito y valida que siga ACTIVO y que tenga productos.
    // 2. Reserva el stock de cada producto con bloqueo de fila (en orden de ID para evitar deadlocks).
    // 3. Copia las líneas al pedido con el precio vigente del catálogo.
    // 4. Marca el carrito como PROCESADO y crea un carrito ACTIVO nuevo para el cliente.
    @Transactional
    public PedidoResponse crearPedido(Long carritoId) {
        Carrito carrito = carritoRepository.buscarPorIdConBloqueo(carritoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Carrito no encontrado con ID: " + carritoId));
        usuarioActual.validarDuenoOEmpleado(carrito.getCliente());

        if (!carrito.estaActivo()) {
            throw new PedidoDuplicadoException("El carrito ya fue procesado y no puede generar otro pedido.");
        }
        if (carrito.getDetalles() == null || carrito.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe contener al menos un producto.");
        }

        Pedido pedido = new Pedido(0.0, carrito.getCliente());
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.PENDIENTE);

        List<DetalleCarrito> lineasOrdenadas = carrito.getDetalles().stream()
                .sorted(Comparator.comparing(detalle -> detalle.getProducto().getId()))
                .toList();

        for (DetalleCarrito linea : lineasOrdenadas) {
            // Si no hay stock suficiente se lanza StockInsuficienteException y se revierte todo el pedido.
            Producto producto = productoService.reducirStock(linea.getProducto().getId(), linea.getCantidad());
            detallePedidoService.agregarDetalleA(pedido, producto, linea.getCantidad(), producto.getPrecio());
        }

        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        carrito.setEstado(EstadoCarrito.PROCESADO);
        carritoService.crearCarritoActivo(carrito.getCliente());

        return pedidoMapper.aRespuesta(pedidoGuardado);
    }

    // ===================== Proceso: cancelar pedido =====================

    // Cancela un pedido PENDIENTE y devuelve al stock lo que se había reservado.
    // Lo puede hacer el dueño del pedido o un EMPLEADO.
    @Transactional
    public PedidoResponse cancelarPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.buscarPorIdConBloqueo(pedidoId)
                .orElseThrow(() -> new PedidoNoEncontradoException("Pedido no encontrado con ID: " + pedidoId));
        usuarioActual.validarDuenoOEmpleado(pedido.getCliente());

        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new OperacionNoPermitidaException(
                    "Solo se pueden cancelar pedidos PENDIENTES. Estado actual: " + pedido.getEstado());
        }

        pedido.getDetalles().stream()
                .sorted(Comparator.comparing(detalle -> detalle.getProducto().getId()))
                .forEach((DetallePedido detalle) ->
                        productoService.aumentarStock(detalle.getProducto().getId(), detalle.getCantidad()));

        pedido.setEstado(EstadoPedido.CANCELADO);
        return pedidoMapper.aRespuesta(pedidoRepository.save(pedido));
    }
}
