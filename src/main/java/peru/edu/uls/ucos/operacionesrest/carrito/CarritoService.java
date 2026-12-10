package peru.edu.uls.ucos.operacionesrest.carrito;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoService;
import peru.edu.uls.ucos.operacionesrest.excepciones.CarritoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.CarritoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;

// Reglas de negocio del carrito de compras.
// Las operaciones "mi carrito" usan siempre al usuario con sesión, nunca un clienteId enviado por el frontend.
@Service
public class CarritoService {

    private final CarritoRepository repository;
    private final ClienteRepository clienteRepository;
    private final CarritoMapper mapper;
    private final DetalleCarritoService detalleCarritoService;
    private final UsuarioActual usuarioActual;

    public CarritoService(CarritoRepository repository,
                          ClienteRepository clienteRepository,
                          CarritoMapper mapper,
                          DetalleCarritoService detalleCarritoService,
                          UsuarioActual usuarioActual) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.mapper = mapper;
        this.detalleCarritoService = detalleCarritoService;
        this.usuarioActual = usuarioActual;
    }

    // ===================== Operaciones del cliente con sesión =====================

    // Devuelve el carrito ACTIVO del usuario. Si no tiene uno, lo crea.
    @Transactional
    public CarritoResponse consultarMiCarrito() {
        Cliente cliente = usuarioActual.obtener();
        Carrito carrito = repository
                .findFirstByClienteIdAndEstadoOrderByIdDesc(cliente.getId(), EstadoCarrito.ACTIVO)
                .orElseGet(() -> crearCarritoActivo(cliente));
        return mapper.aRespuesta(carrito);
    }

    // Agrega un producto al carrito del usuario (si ya estaba, suma la cantidad).
    @Transactional
    public CarritoResponse agregarAMiCarrito(CarritoItemRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del producto son obligatorios.");
        }
        Carrito carrito = obtenerMiCarritoBloqueado();
        detalleCarritoService.agregarProducto(carrito, request.productoId(), request.cantidad());
        return mapper.aRespuesta(repository.saveAndFlush(carrito));
    }

    // Cambia la cantidad de una línea del carrito del usuario.
    @Transactional
    public CarritoResponse actualizarCantidadEnMiCarrito(Long detalleId, CarritoCantidadRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La cantidad es obligatoria.");
        }
        Carrito carrito = obtenerMiCarritoBloqueado();
        detalleCarritoService.actualizarCantidad(carrito, detalleId, request.cantidad());
        return mapper.aRespuesta(repository.saveAndFlush(carrito));
    }

    // Quita una línea del carrito del usuario.
    @Transactional
    public CarritoResponse quitarDeMiCarrito(Long detalleId) {
        Carrito carrito = obtenerMiCarritoBloqueado();
        detalleCarritoService.quitarProducto(carrito, detalleId);
        return mapper.aRespuesta(repository.saveAndFlush(carrito));
    }

    // ===================== Operaciones de consulta / empleado =====================

    // Un EMPLEADO registra un carrito para un cliente (el cliente no debe tener otro ACTIVO).
    @Transactional
    public CarritoResponse registrarCarrito(CarritoRequest request) {
        if (request == null || request.clienteId() == null) {
            throw new IllegalArgumentException("El ID del cliente es obligatorio.");
        }
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Cliente no encontrado con el ID: " + request.clienteId()));

        if (repository.findFirstByClienteIdAndEstadoOrderByIdDesc(cliente.getId(), EstadoCarrito.ACTIVO).isPresent()) {
            throw new CarritoDuplicadoException("El cliente ya tiene un carrito activo.");
        }

        Carrito nuevoCarrito = mapper.aEntidad(cliente);
        if (request.detalles() != null) {
            request.detalles().forEach(item -> detalleCarritoService.agregarProducto(
                    nuevoCarrito, item.productoId(), item.cantidad()));
        }
        return mapper.aRespuesta(repository.save(nuevoCarrito));
    }

    @Transactional(readOnly = true)
    public CarritoResponse consultarPorId(Long id) {
        Carrito carrito = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Carrito no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(carrito.getCliente());
        return mapper.aRespuesta(carrito);
    }

    @Transactional(readOnly = true)
    public CarritoResponse consultarPorDocumentoCliente(String documento) {
        return repository.findFirstByClienteDocumentoAndEstadoOrderByIdDesc(documento, EstadoCarrito.ACTIVO)
                .map(mapper::aRespuesta)
                .orElseThrow(() -> new CarritoNoEncontradoException(
                        "No se encontró un carrito activo para el cliente con documento: " + documento));
    }

    // ===================== Utilidades usadas por otros servicios =====================

    // Crea un carrito ACTIVO vacío. Se usa al registrar un cliente y después de generar un pedido.
    @Transactional
    public Carrito crearCarritoActivo(Cliente cliente) {
        return repository.save(mapper.aEntidad(cliente));
    }

    // Obtiene el carrito ACTIVO del usuario con bloqueo de fila para modificarlo de forma segura.
    private Carrito obtenerMiCarritoBloqueado() {
        Cliente cliente = usuarioActual.obtener();
        // Solo se busca el ID para que el bloqueo lea la fila real (ver CarritoRepository).
        Long carritoId = repository
                .buscarIdsPorClienteYEstado(cliente.getId(), EstadoCarrito.ACTIVO).stream()
                .findFirst()
                .orElseGet(() -> crearCarritoActivo(cliente).getId());
        return repository.buscarPorIdConBloqueo(carritoId)
                .orElseThrow(() -> new CarritoNoEncontradoException("Carrito no encontrado con ID: " + carritoId));
    }
}
