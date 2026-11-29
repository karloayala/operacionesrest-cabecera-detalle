package peru.edu.uls.ucos.operacionesrest.cliente;

public record RegistroClienteResponse(
        Long id,
        String nombre,
        String documento,
        String email,
        RolUsuario rol,
        Long direccionId,
        Long carritoId
) {}
