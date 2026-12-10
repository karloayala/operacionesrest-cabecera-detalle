package peru.edu.uls.ucos.operacionesrest.auth;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.excepciones.AccesoDenegadoException;

// Componente que obtiene el usuario que inició sesión.
// Los servicios lo usan para no confiar en el "clienteId" que envía el frontend
// y para validar que un cliente solo vea o modifique sus propios datos.
@Component
public class UsuarioActual {

    private final ClienteRepository clienteRepository;

    public UsuarioActual(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    // Devuelve el cliente/empleado con sesión iniciada.
    public Cliente obtener() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccesoDenegadoException("Debes iniciar sesión para realizar esta operación.");
        }
        return clienteRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new AccesoDenegadoException("No se encontró el usuario autenticado."));
    }

    // Indica si el usuario con sesión tiene el rol EMPLEADO.
    public boolean esEmpleado() {
        return obtener().getRol() == RolUsuario.EMPLEADO;
    }

    // Permite el acceso si el usuario es EMPLEADO o si es el dueño del recurso.
    public void validarDuenoOEmpleado(Cliente dueno) {
        Cliente usuario = obtener();
        if (usuario.getRol() == RolUsuario.EMPLEADO) {
            return;
        }
        if (dueno == null || !usuario.getId().equals(dueno.getId())) {
            throw new AccesoDenegadoException("No tienes permiso para acceder a este recurso.");
        }
    }
}
