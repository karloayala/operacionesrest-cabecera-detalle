package peru.edu.uls.ucos.operacionesrest.cliente;

public record ClienteRolResponse(
        Long id,
        String nombre,
        String documento,
        String email,
        RolUsuario rol
) {}
