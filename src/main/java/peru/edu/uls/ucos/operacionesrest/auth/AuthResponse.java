package peru.edu.uls.ucos.operacionesrest.auth;

import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;

public record AuthResponse(
        Long id,
        String nombre,
        String email,
        RolUsuario rol
) {}
