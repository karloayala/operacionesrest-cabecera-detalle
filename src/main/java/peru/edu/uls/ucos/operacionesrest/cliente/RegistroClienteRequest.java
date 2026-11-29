package peru.edu.uls.ucos.operacionesrest.cliente;

public record RegistroClienteRequest(
        String nombre,
        String documento,
        String password,
        String email,
        String calle,
        String ciudad,
        String codigoPostal
) {}
