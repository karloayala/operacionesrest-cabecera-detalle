package peru.edu.uls.ucos.operacionesrest.direccion;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;

@Service
public class DireccionService {

    private final DireccionRepository repository;
    private final ClienteRepository clienteRepository;
    private final DireccionMapper mapper;
    private final UsuarioActual usuarioActual;

    public DireccionService(DireccionRepository repository, ClienteRepository clienteRepository,
                            DireccionMapper mapper, UsuarioActual usuarioActual) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.mapper = mapper;
        this.usuarioActual = usuarioActual;
    }

    // Un cliente solo puede registrar direcciones para sí mismo; un EMPLEADO, para cualquiera.
    @Transactional
    public DireccionResponse registrarDireccion(DireccionRequest request) {
        if (request == null || request.clienteId() == null) {
            throw new IllegalArgumentException("El ID del cliente es obligatorio.");
        }
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con el ID: " + request.clienteId()));
        usuarioActual.validarDuenoOEmpleado(cliente);

        Direccion nuevaDireccion = mapper.aEntidad(request, cliente);
        Direccion guardada = repository.save(nuevaDireccion);
        return mapper.aRespuesta(guardada);
    }

    // Un cliente solo puede ver sus propias direcciones.
    @Transactional(readOnly = true)
    public DireccionResponse consultarPorId(Long id) {
        Direccion direccion = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Dirección no encontrada con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(direccion.getCliente());
        return mapper.aRespuesta(direccion);
    }
}
