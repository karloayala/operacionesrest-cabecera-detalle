package peru.edu.uls.ucos.operacionesrest.cliente;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.carrito.Carrito;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoService;
import peru.edu.uls.ucos.operacionesrest.direccion.Direccion;
import peru.edu.uls.ucos.operacionesrest.direccion.DireccionMapper;
import peru.edu.uls.ucos.operacionesrest.direccion.DireccionRepository;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.SinResultadosException;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.venta.VentaRepository;


@Service
public class ClienteService {

    private final ClienteRepository repository;
    private final ClienteMapper mapper;
    private final DireccionRepository direccionRepository;
    private final DireccionMapper direccionMapper;
    private final CarritoService carritoService;
    private final PedidoRepository pedidoRepository;
    private final VentaRepository ventaRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioActual usuarioActual;

    public ClienteService(
            ClienteRepository repository,
            ClienteMapper mapper,
            DireccionRepository direccionRepository,
            DireccionMapper direccionMapper,
            CarritoService carritoService,
            PedidoRepository pedidoRepository,
            VentaRepository ventaRepository,
            PasswordEncoder passwordEncoder,
            UsuarioActual usuarioActual) {
        this.repository = repository;
        this.mapper = mapper;
        this.direccionRepository = direccionRepository;
        this.direccionMapper = direccionMapper;
        this.carritoService = carritoService;
        this.pedidoRepository = pedidoRepository;
        this.ventaRepository = ventaRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioActual = usuarioActual;
    }

    @Transactional
    public RegistroClienteResponse registrarCliente(RegistroClienteRequest request) {
        validarRegistro(request);

        String documento = request.documento().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (repository.existsByDocumento(documento)) {
            throw new RecursoDuplicadoException(
                    "Ya existe un cliente registrado con el documento: " + documento);
        }
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new RecursoDuplicadoException(
                    "Ya existe un cliente registrado con el correo: " + email);
        }

        RegistroClienteRequest datosNormalizados = new RegistroClienteRequest(
                request.nombre().trim(),
                documento,
                request.password(),
                email,
                request.calle().trim(),
                request.ciudad().trim(),
                request.codigoPostal().trim()
        );

        Cliente cliente = repository.save(mapper.aEntidad(
                datosNormalizados,
                passwordEncoder.encode(request.password())));

        Direccion direccion = direccionRepository.save(
                direccionMapper.aEntidad(datosNormalizados, cliente));
        // Todo cliente nuevo empieza con un carrito ACTIVO vacío.
        Carrito carrito = carritoService.crearCarritoActivo(cliente);

        return mapper.aRegistroRespuesta(cliente, direccion.getId(), carrito.getId());
    }

    private void validarRegistro(RegistroClienteRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del cliente son obligatorios.");
        }
        validarObligatorio(request.nombre(), "El nombre es obligatorio.");
        validarObligatorio(request.documento(), "El documento es obligatorio.");
        if (!request.documento().trim().matches("[0-9]+")) {
            throw new IllegalArgumentException("El documento debe contener solo números.");
        }
        validarObligatorio(request.password(), "La contraseña es obligatoria.");
        validarObligatorio(request.email(), "El correo es obligatorio.");
        validarObligatorio(request.calle(), "La calle es obligatoria.");
        validarObligatorio(request.ciudad(), "La ciudad es obligatoria.");
        validarObligatorio(request.codigoPostal(), "El código postal es obligatorio.");
        if (!request.email().trim().contains("@")) {
            throw new IllegalArgumentException("El correo no tiene un formato válido.");
        }
    }

    private void validarObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    public ClienteResponse registrarClienteNuevo(ClienteRequest request) {
        if (repository.existsByDocumento(request.documento())) {
            throw new RecursoDuplicadoException("Ya existe un cliente registrado con el documento: " + request.documento());
        }
        Cliente nuevoCliente = mapper.aEntidad(request);
        Cliente clienteGuardado = repository.save(nuevoCliente);
        return mapper.aRespuesta(clienteGuardado);
    }

    // Un cliente solo puede ver sus propios datos; un EMPLEADO puede ver a cualquiera.
    @Transactional(readOnly = true)
    public ClienteResponse consultarClientePorId(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(cliente);
        return mapper.aRespuesta(cliente);
    }

    public ClienteResponse consultarClientePorDocumento(String documento) {
        return repository.findByDocumento(documento)
                .map(mapper::aRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con el documento: " + documento));
    }

    public List<ClienteResponse> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::aRespuesta)
                .collect(Collectors.toList());
    }

    @Transactional
    public ClienteResponse actualizarCliente(Long id, ClienteRequest request) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(cliente);

        if (request == null || request.nombre() == null || request.nombre().isBlank()
                || request.documento() == null || request.documento().isBlank()
                || request.email() == null || request.email().isBlank()) {
            throw new IllegalArgumentException("Nombre, documento y correo son obligatorios.");
        }

        String documento = request.documento().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (!cliente.getDocumento().equals(documento) && repository.existsByDocumento(documento)) {
            throw new RecursoDuplicadoException("Ya existe otro cliente con el documento: " + documento);
        }
        if (!email.equalsIgnoreCase(cliente.getEmail()) && repository.existsByEmailIgnoreCase(email)) {
            throw new RecursoDuplicadoException("Ya existe otro cliente con el correo: " + email);
        }

        cliente.setNombre(request.nombre().trim());
        cliente.setDocumento(documento);
        cliente.setEmail(email);

        return mapper.aRespuesta(repository.save(cliente));
    }

    // Solo se eliminan clientes sin historial. Sus direcciones y carritos se borran en cascada.
    @Transactional
    public void eliminarCliente(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con el ID: " + id));

        if (pedidoRepository.existsByClienteId(id) || ventaRepository.existsByClienteId(id)) {
            throw new OperacionNoPermitidaException(
                    "No se puede eliminar el cliente porque tiene pedidos o ventas registrados.");
        }
        repository.delete(cliente);
    }

    @Transactional
    public ClienteRolResponse convertirClienteAEmpleado(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Cliente no encontrado con el ID: " + id));
        cliente.setRol(RolUsuario.EMPLEADO);
        return mapper.aRolRespuesta(repository.save(cliente));
    }

    public List<Map<String, Object>> obtenerClientesConVentasMayoresA(Double monto) {
        List<Object[]> resultados = repository.obtenerClientesConVentasMayoresA(monto);
        if (resultados.isEmpty()) {
            throw new SinResultadosException("No se encontraron registros de clientes con ventas mayores a: " + monto);
        }

        return resultados
            .stream()
            .map(columna -> {
                Map<String, Object> map = new HashMap<>();
                map.put("idCliente", columna[0]);
                map.put("nombre", columna[1]);
                map.put("documento", columna[2]);
                map.put("idVenta", columna[3]);
                map.put("totalVenta", columna[4]);
                return map;
            })
            .collect(Collectors.toList());
    }


    public List<Map<String, Object>> obtenerClientesQueCompraronProducto(Long idProducto) {
        List<Object[]> resultados = repository.obtenerClientesQueCompraronProducto(idProducto);
        if (resultados.isEmpty()) {
            throw new SinResultadosException("No se encontraron clientes que hayan comprado el producto con ID: " + idProducto);
        }

        return resultados
            .stream()
            .map(columna -> {
                Map<String, Object> map = new HashMap<>();
                map.put("idCliente", columna[0]);
                map.put("nombreCliente", columna[1]);
                map.put("documento", columna[2]);
                map.put("idPedido", columna[3]);
                map.put("nombreProducto", columna[4]);
                return map;
            })
            .collect(Collectors.toList());
    }
}