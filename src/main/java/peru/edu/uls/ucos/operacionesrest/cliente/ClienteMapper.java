package peru.edu.uls.ucos.operacionesrest.cliente;

import org.springframework.stereotype.Component;

@Component
public class ClienteMapper {

    public Cliente aEntidad(ClienteRequest request) {
        return new Cliente(request.nombre(), request.documento(), request.email());
    }

    public Cliente aEntidad(RegistroClienteRequest request, String passwordCodificada) {
        Cliente cliente = new Cliente(request.nombre(), request.documento(), request.email());
        cliente.setPassword(passwordCodificada);
        return cliente;
    }

    public ClienteResponse aRespuesta(Cliente cliente) {
        return new ClienteResponse(cliente.getId(), cliente.getNombre(), cliente.getDocumento(), cliente.getEmail());
    }

    public RegistroClienteResponse aRegistroRespuesta(
            Cliente cliente,
            Long direccionId,
            Long carritoId) {
        return new RegistroClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getDocumento(),
                cliente.getEmail(),
                cliente.getRol(),
                direccionId,
                carritoId
        );
    }

    public ClienteRolResponse aRolRespuesta(Cliente cliente) {
        return new ClienteRolResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getDocumento(),
                cliente.getEmail(),
                cliente.getRol()
        );
    }
}