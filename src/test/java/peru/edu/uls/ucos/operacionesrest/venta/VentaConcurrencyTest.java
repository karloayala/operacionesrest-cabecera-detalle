package peru.edu.uls.ucos.operacionesrest.venta;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoItemRequest;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoService;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.PedidoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.StockInsuficienteException;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoService;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Pruebas de concurrencia: varios usuarios hacen la misma operación EXACTAMENTE al mismo tiempo.
// Cada hilo representa a un usuario con su propia sesión. Los bloqueos de fila
// (SELECT ... FOR UPDATE) garantizan que solo una de las operaciones en conflicto tenga éxito.
@ActiveProfiles("test")
@SpringBootTest
class VentaConcurrencyTest {

    @Autowired
    private CarritoService carritoService;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private VentaService ventaService;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
        DatosPrueba.cerrarSesion();
    }

    @Test
    @DisplayName("Concurrencia 1: dos clientes reservan la ÚLTIMA unidad al mismo tiempo -> solo uno la consigue")
    void dosClientesDisputanLaUltimaUnidad() throws Exception {
        Producto producto = DatosPrueba.crearProducto(productoRepository, 50.0, 1);
        Cliente ana = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        Cliente luis = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);

        // Ambos tienen la última unidad en su carrito (el stock aún no está reservado)
        comoUsuario(ana, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(producto.getId(), 1)));
        comoUsuario(luis, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(producto.getId(), 1)));

        // Ambos presionan "Generar pedido" a la vez
        List<Throwable> errores = ejecutarEnParalelo(
                () -> comoUsuario(ana, pedidoService::generarPedidoDesdeMiCarrito),
                () -> comoUsuario(luis, pedidoService::generarPedidoDesdeMiCarrito));

        assertThat(errores).hasSize(1);
        assertThat(errores.get(0)).isInstanceOf(StockInsuficienteException.class);
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock()).isZero();
        long pedidos = pedidoRepository.findByClienteId(ana.getId()).size()
                + pedidoRepository.findByClienteId(luis.getId()).size();
        assertThat(pedidos).isEqualTo(1);
    }

    @Test
    @DisplayName("Concurrencia 2: doble clic en 'Generar pedido' con el mismo carrito -> un solo pedido")
    void dobleClicNoDuplicaElPedido() throws Exception {
        Producto producto = DatosPrueba.crearProducto(productoRepository, 50.0, 10);
        Cliente ana = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        comoUsuario(ana, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(producto.getId(), 2)));

        // Mismo endpoint que usa el frontend: POST /api/pedidos/mi-carrito
        List<Throwable> errores = ejecutarEnParalelo(
                () -> comoUsuario(ana, pedidoService::generarPedidoDesdeMiCarrito),
                () -> comoUsuario(ana, pedidoService::generarPedidoDesdeMiCarrito));

        // El segundo clic encuentra el carrito ya PROCESADO, o el carrito nuevo vacío
        assertThat(errores).hasSize(1);
        assertThat(errores.get(0)).isInstanceOfAny(PedidoDuplicadoException.class, IllegalArgumentException.class);
        assertThat(pedidoRepository.findByClienteId(ana.getId())).hasSize(1);
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(8);
    }

    @Test
    @DisplayName("Concurrencia 3: doble clic en 'Pagar' (finalizar compra) -> una sola venta y un solo cobro")
    void dobleClicEnPagarNoDuplicaLaVenta() throws Exception {
        Producto producto = DatosPrueba.crearProducto(productoRepository, 50.0, 10);
        Cliente ana = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);

        comoUsuario(ana, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(producto.getId(), 1)));
        Long pedidoId = comoUsuario(ana, pedidoService::generarPedidoDesdeMiCarrito).id();
        FinalizarCompraRequest pago = new FinalizarCompraRequest(pedidoId, 1, "YAPE");

        List<Throwable> errores = ejecutarEnParalelo(
                () -> comoUsuario(ana, () -> ventaService.finalizarCompra(pago)),
                () -> comoUsuario(ana, () -> ventaService.finalizarCompra(pago)));

        assertThat(errores).hasSize(1);
        assertThat(errores.get(0)).isInstanceOfAny(RecursoDuplicadoException.class, OperacionNoPermitidaException.class);
        assertThat(ventaRepository.findByClienteIdOrderByFechaDesc(ana.getId())).hasSize(1);
        // El stock se reservó al generar el pedido; finalizar la compra no lo vuelve a descontar
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(9);
    }

    // ===================== Ayudantes =====================

    // Ejecuta una acción con la sesión de un usuario en el hilo actual.
    private <T> T comoUsuario(Cliente usuario, Callable<T> accion) throws Exception {
        DatosPrueba.iniciarSesion(usuario);
        try {
            return accion.call();
        } finally {
            DatosPrueba.cerrarSesion();
        }
    }

    // Lanza las tareas al mismo tiempo y devuelve los errores que ocurrieron.
    private List<Throwable> ejecutarEnParalelo(Callable<?>... tareas) throws InterruptedException {
        CountDownLatch salida = new CountDownLatch(1);
        CountDownLatch terminado = new CountDownLatch(tareas.length);
        List<Throwable> errores = new CopyOnWriteArrayList<>();

        for (Callable<?> tarea : tareas) {
            executor.submit(() -> {
                try {
                    salida.await();
                    tarea.call();
                } catch (Throwable error) {
                    errores.add(error);
                } finally {
                    terminado.countDown();
                }
            });
        }
        salida.countDown();
        assertThat(terminado.await(30, TimeUnit.SECONDS)).isTrue();
        return errores;
    }
}
