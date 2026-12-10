package peru.edu.uls.ucos.operacionesrest.venta;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.detallepedido.DetallePedido;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.pago.MetodoPago;
import peru.edu.uls.ucos.operacionesrest.pago.Pago;
import peru.edu.uls.ucos.operacionesrest.pago.PagoMapper;
import peru.edu.uls.ucos.operacionesrest.pago.PagoService;
import peru.edu.uls.ucos.operacionesrest.pedido.EstadoPedido;
import peru.edu.uls.ucos.operacionesrest.pedido.Pedido;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPago;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPagoMapper;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPagoService;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;
import peru.edu.uls.ucos.operacionesrest.ventadetalle.VentaDetalle;
import peru.edu.uls.ucos.operacionesrest.ventadetalle.VentaDetalleMapper;

import java.time.LocalDateTime;
import java.util.List;

// Proceso de negocio 2: FINALIZAR LA COMPRA (el pedido se convierte en venta).
// La concurrencia se controla con un bloqueo de fila sobre el pedido (SELECT ... FOR UPDATE),
// que dura hasta el commit de la transacción. Así funciona aunque haya varias instancias del backend.
@Service
public class VentaService {

    private final VentaRepository ventaRepository;
    private final VentaMapper ventaMapper;
    private final ClienteRepository clienteRepository;
    private final PedidoRepository pedidoRepository;
    private final VentaDetalleMapper ventaDetalleMapper;
    private final ProductoRepository productoRepository;
    private final PlanPagoService planPagoService;
    private final PlanPagoMapper planPagoMapper;
    private final PagoService pagoService;
    private final PagoMapper pagoMapper;
    private final UsuarioActual usuarioActual;

    public VentaService(VentaRepository ventaRepository,
                        VentaMapper ventaMapper,
                        ClienteRepository clienteRepository,
                        PedidoRepository pedidoRepository,
                        VentaDetalleMapper ventaDetalleMapper,
                        ProductoRepository productoRepository,
                        PlanPagoService planPagoService,
                        PlanPagoMapper planPagoMapper,
                        PagoService pagoService,
                        PagoMapper pagoMapper,
                        UsuarioActual usuarioActual) {
        this.ventaRepository = ventaRepository;
        this.ventaMapper = ventaMapper;
        this.clienteRepository = clienteRepository;
        this.pedidoRepository = pedidoRepository;
        this.ventaDetalleMapper = ventaDetalleMapper;
        this.productoRepository = productoRepository;
        this.planPagoService = planPagoService;
        this.planPagoMapper = planPagoMapper;
        this.pagoService = pagoService;
        this.pagoMapper = pagoMapper;
        this.usuarioActual = usuarioActual;
    }

    // ===================== Proceso: finalizar compra =====================

    // El cliente finaliza la compra de su pedido PENDIENTE en un solo paso:
    //   1. Se crea la venta con los productos y precios del pedido.
    //   2. Se crea el plan de pago (1 = contado, 2 a 12 = cuotas) con sus cuotas.
    //   3. Se paga la 1.ª cuota con el método elegido.
    //   4. El pedido pasa a COMPLETADO. La venta queda EN_PAGO, o PAGADA si fue al contado.
    // Todo ocurre en una sola transacción: si algo falla, no se guarda nada.
    // El stock ya fue reservado al generar el pedido, por eso aquí no se vuelve a descontar.
    // Si llegan dos solicitudes a la vez (doble clic en "Pagar"), el pedido está bloqueado:
    // la segunda espera, lo ve COMPLETADO y recibe HTTP 409. Así nunca se cobra dos veces.
    @Transactional
    public CompraFinalizadaResponse finalizarCompra(FinalizarCompraRequest request) {
        if (request == null || request.pedidoId() == null) {
            throw new IllegalArgumentException("El ID del pedido es obligatorio.");
        }
        PlanPagoService.validarCantidadCuotas(request.cantCuotas());
        MetodoPago metodo = MetodoPago.desde(request.metodo());

        Pedido pedido = pedidoRepository.buscarPorIdConBloqueo(request.pedidoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Pedido no encontrado con ID: " + request.pedidoId()));
        usuarioActual.validarDuenoOEmpleado(pedido.getCliente());

        if (pedido.getVenta() != null || pedido.getEstado() == EstadoPedido.COMPLETADO) {
            throw new RecursoDuplicadoException("La compra de este pedido ya fue finalizada.");
        }
        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new OperacionNoPermitidaException(
                    "Solo se puede pagar un pedido PENDIENTE. Estado actual: " + pedido.getEstado());
        }

        // 1. Venta
        Venta venta = crearVentaDesde(pedido);

        // 2. Plan de pago y cuotas (se guardan en cascada con la venta)
        PlanPago planPago = planPagoService.crearPlan(venta, request.cantCuotas());
        Venta ventaGuardada = ventaRepository.saveAndFlush(venta);

        // 3. Pago de la 1.ª cuota (si es al contado, la venta queda PAGADA)
        Pago primerPago = pagoService.pagarCuota(planPago.getCuotas().get(0), metodo);

        // 4. El pedido se completa
        pedido.setVenta(ventaGuardada);
        pedido.setEstado(EstadoPedido.COMPLETADO);

        return new CompraFinalizadaResponse(
                ventaMapper.aRespuesta(ventaGuardada),
                planPagoMapper.aRespuesta(planPago),
                pagoMapper.aRespuesta(primerPago));
    }

    // Crea la venta copiando los productos y precios del pedido.
    private Venta crearVentaDesde(Pedido pedido) {
        Venta venta = new Venta(pedido.getTotal(), EstadoVenta.EN_PAGO, pedido.getCliente());
        venta.setFecha(LocalDateTime.now());
        venta.setPedido(pedido);

        for (DetallePedido detallePedido : pedido.getDetalles()) {
            VentaDetalle detalleVenta = ventaDetalleMapper.aEntidad(
                    venta,
                    detallePedido.getProducto(),
                    detallePedido.getCantidad(),
                    detallePedido.getPrecioUnitario()
            );
            venta.agregarDetalle(detalleVenta);
        }
        return venta;
    }

    // ===================== Consultas =====================

    @Transactional(readOnly = true)
    public VentaResponse consultarVentaPorId(Long id) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada con ID: " + id));
        usuarioActual.validarDuenoOEmpleado(venta.getCliente());
        return ventaMapper.aRespuesta(venta);
    }

    // Todas las ventas (EMPLEADO).
    @Transactional(readOnly = true)
    public List<VentaResponse> consultarTodas() {
        return ventaRepository.findAllByOrderByFechaDesc()
                .stream()
                .map(ventaMapper::aRespuesta)
                .toList();
    }

    // Ventas del usuario con sesión.
    @Transactional(readOnly = true)
    public List<VentaResponse> consultarMisVentas() {
        Cliente cliente = usuarioActual.obtener();
        return ventaRepository.findByClienteIdOrderByFechaDesc(cliente.getId())
                .stream()
                .map(ventaMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> consultarPorEstado(String estado) {
        EstadoVenta estadoEnum = EstadoVenta.valueOf(estado.toUpperCase());
        return ventaRepository.findByEstado(estadoEnum)
                .stream()
                .map(ventaMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> consultarPorCliente(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con ID: " + clienteId));
        usuarioActual.validarDuenoOEmpleado(cliente);

        return ventaRepository.findByClienteIdOrderByFechaDesc(clienteId)
                .stream()
                .map(ventaMapper::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> consultarPorProducto(Long productoId) {
        if (!productoRepository.existsById(productoId)) {
            throw new RecursoNoEncontradoException("Producto no encontrado con ID: " + productoId);
        }
        return ventaRepository.buscarPorProducto(productoId)
                .stream()
                .map(ventaMapper::aRespuesta)
                .toList();
    }
}
