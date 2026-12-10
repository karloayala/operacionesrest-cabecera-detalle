package peru.edu.uls.ucos.operacionesrest.config;

import java.util.List;
import java.util.concurrent.Callable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import peru.edu.uls.ucos.operacionesrest.carrito.CarritoItemRequest;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoService;
import peru.edu.uls.ucos.operacionesrest.categoria.Categoria;
import peru.edu.uls.ucos.operacionesrest.categoria.CategoriaRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteService;
import peru.edu.uls.ucos.operacionesrest.cliente.RegistroClienteRequest;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.compra.CompraRequest;
import peru.edu.uls.ucos.operacionesrest.compra.CompraService;
import peru.edu.uls.ucos.operacionesrest.compra.DetalleCompraRequest;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoService;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;
import peru.edu.uls.ucos.operacionesrest.proveedor.Proveedor;
import peru.edu.uls.ucos.operacionesrest.proveedor.ProveedorRepository;
import peru.edu.uls.ucos.operacionesrest.venta.FinalizarCompraRequest;
import peru.edu.uls.ucos.operacionesrest.venta.VentaService;

// Carga datos de prueba al arrancar, SOLO si:
//   1. app.datos-prueba=true (en el .env: DATOS_PRUEBA=true), y
//   2. la base está vacía (no hay clientes ni productos).
// Así nunca duplica ni pisa datos existentes.
//
// Los procesos (pedidos, ventas, pagos) se crean usando los mismos servicios que usa
// la API, así los datos cumplen todas las reglas de negocio (stock, estados, cuotas).
@Component
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class DatosDePrueba implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDePrueba.class);

    // Contraseña de todos los usuarios de prueba (solo para la demo).
    public static final String CLAVE = "Clave123!";

    private final ClienteRepository clienteRepository;
    private final ClienteService clienteService;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final CompraService compraService;
    private final CarritoService carritoService;
    private final PedidoService pedidoService;
    private final VentaService ventaService;

    public DatosDePrueba(ClienteRepository clienteRepository,
                         ClienteService clienteService,
                         CategoriaRepository categoriaRepository,
                         ProveedorRepository proveedorRepository,
                         ProductoRepository productoRepository,
                         CompraService compraService,
                         CarritoService carritoService,
                         PedidoService pedidoService,
                         VentaService ventaService) {
        this.clienteRepository = clienteRepository;
        this.clienteService = clienteService;
        this.categoriaRepository = categoriaRepository;
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
        this.compraService = compraService;
        this.carritoService = carritoService;
        this.pedidoService = pedidoService;
        this.ventaService = ventaService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (clienteRepository.count() > 0 || productoRepository.count() > 0) {
            log.info("Datos de prueba: la base ya tiene datos, no se carga nada.");
            return;
        }

        // ===================== 1. Catálogos =====================
        Categoria laptops = categoria("Laptops", "Portátiles y ultrabooks");
        Categoria monitores = categoria("Monitores", "Pantallas para oficina y gaming");
        Categoria perifericos = categoria("Periféricos", "Teclados, mouse y accesorios");
        Categoria almacenamiento = categoria("Almacenamiento", "Discos SSD, HDD y memorias USB");
        Categoria audio = categoria("Audio", "Audífonos y parlantes");

        Producto laptop = producto("Laptop IdeaPad 3", "Lenovo", 2199.00, 8, laptops);
        Producto laptopGamer = producto("Laptop TUF Gaming F15", "ASUS", 3899.00, 1, laptops); // última unidad
        Producto monitor = producto("Monitor 24\" Full HD", "LG", 549.90, 12, monitores);
        producto("Monitor 27\" 2K", "Samsung", 1099.00, 5, monitores);
        Producto teclado = producto("Teclado mecánico K552", "Redragon", 159.90, 20, perifericos);
        Producto mouse = producto("Mouse inalámbrico M185", "Logitech", 49.90, 30, perifericos);
        producto("Webcam C920 HD Pro", "Logitech", 299.00, 0, perifericos);                      // agotado
        Producto ssd = producto("SSD 1TB NVMe", "Kingston", 279.90, 15, almacenamiento);
        producto("Memoria USB 64GB", "SanDisk", 29.90, 40, almacenamiento);
        Producto audifonos = producto("Audífonos HyperX Cloud II", "HyperX", 349.00, 6, audio);

        // ===================== 2. Abastecimiento =====================
        Proveedor techSupply = proveedorRepository.save(new Proveedor("Tech Supply SAC", "Carlos Ramos", "054-215478"));
        proveedorRepository.save(new Proveedor("Importaciones Digitales EIRL", "Lucía Paredes", "054-998877"));
        compraService.registrarCompra(new CompraRequest(techSupply.getId(), List.of(
                new DetalleCompraRequest(teclado.getId(), 10, 110.00),
                new DetalleCompraRequest(mouse.getId(), 10, 30.00))));

        // ===================== 3. Usuarios =====================
        Cliente empleado = usuario("Admin", "40000001", "admin@gmail.com", RolUsuario.EMPLEADO);
        Cliente davis = usuario("Davis", "70000001", "davis@gmail.com", RolUsuario.CLIENTE);
        Cliente iben = usuario("Iben", "70000002", "iben@gmail.com", RolUsuario.CLIENTE);

        // ===================== 4. Procesos de negocio =====================
        // Davis: pedido PENDIENTE (stock reservado). En la demo puede finalizar la compra o cancelarlo.
        comoUsuario(davis, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(monitor.getId(), 1)));
        comoUsuario(davis, () -> carritoService.agregarAMiCarrito(new CarritoItemRequest(teclado.getId(), 1)));
        comoUsuario(davis, pedidoService::generarPedidoDesdeMiCarrito);

        // Iben: compra finalizada en 3 cuotas, con la 1.ª pagada al finalizar (venta EN_PAGO)
        comprar(iben, laptop, 1, 3, "YAPE");

        log.info("Datos de prueba cargados: 5 categorías, 10 productos, 2 proveedores, 3 usuarios "
                + "({}, {}, {}), 1 pedido pendiente y 1 venta en cuotas.",
                empleado.getEmail(), davis.getEmail(), iben.getEmail());
    }

    // ===================== Ayudantes =====================

    private Categoria categoria(String nombre, String descripcion) {
        return categoriaRepository.save(new Categoria(nombre, descripcion));
    }

    private Producto producto(String nombre, String marca, double precio, int stock, Categoria categoria) {
        Producto producto = new Producto(nombre, marca, precio, stock);
        producto.setCategoria(categoria);
        return productoRepository.save(producto);
    }

    // Registra al usuario igual que /api/auth/signup (con dirección y carrito ACTIVO).
    private Cliente usuario(String nombre, String documento, String email, RolUsuario rol) {
        clienteService.registrarCliente(new RegistroClienteRequest(
                nombre, documento, CLAVE, email, "Av. Ejército 123", "Arequipa", "04001"));
        Cliente cliente = clienteRepository.findByEmailIgnoreCase(email).orElseThrow();
        cliente.setRol(rol);
        return clienteRepository.save(cliente);
    }

    // Flujo completo del cliente: carrito -> generar pedido -> finalizar compra (plan + 1.ª cuota).
    private void comprar(Cliente cliente, Producto producto, int cantidad, int cantCuotas, String metodo)
            throws Exception {
        comoUsuario(cliente, () -> carritoService.agregarAMiCarrito(
                new CarritoItemRequest(producto.getId(), cantidad)));
        Long pedidoId = comoUsuario(cliente, pedidoService::generarPedidoDesdeMiCarrito).id();
        comoUsuario(cliente, () -> ventaService.finalizarCompra(
                new FinalizarCompraRequest(pedidoId, cantCuotas, metodo)));
    }

    // Ejecuta una acción como si el usuario hubiera iniciado sesión.
    private <T> T comoUsuario(Cliente usuario, Callable<T> accion) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))));
        try {
            return accion.call();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
