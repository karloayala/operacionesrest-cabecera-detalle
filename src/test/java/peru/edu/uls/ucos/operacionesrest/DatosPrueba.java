package peru.edu.uls.ucos.operacionesrest;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import peru.edu.uls.ucos.operacionesrest.categoria.Categoria;
import peru.edu.uls.ucos.operacionesrest.categoria.CategoriaRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Utilidades para crear datos de prueba con valores únicos (los tests comparten la misma base H2).
public final class DatosPrueba {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.currentTimeMillis() % 1_000_000_000L);

    private DatosPrueba() {}

    public static long siguiente() {
        return SECUENCIA.incrementAndGet();
    }

    public static Cliente crearCliente(ClienteRepository repository, RolUsuario rol) {
        long n = siguiente();
        Cliente cliente = new Cliente("Usuario " + n, String.valueOf(n), "usuario" + n + "@example.test");
        cliente.setRol(rol);
        return repository.saveAndFlush(cliente);
    }

    public static Producto crearProducto(ProductoRepository repository, double precio, int stock) {
        return repository.saveAndFlush(new Producto("Producto " + siguiente(), "Marca", precio, stock));
    }

    public static Categoria crearCategoria(CategoriaRepository repository) {
        return repository.saveAndFlush(new Categoria("Categoria " + siguiente(), "Descripción de prueba"));
    }

    // Para MockMvc: ejecuta la petición como si el usuario hubiera iniciado sesión.
    public static RequestPostProcessor como(Cliente usuario) {
        return SecurityMockMvcRequestPostProcessors.user(usuario.getEmail()).roles(usuario.getRol().name());
    }

    // Para llamar servicios directamente (por ejemplo, desde varios hilos): inicia sesión en el hilo actual.
    public static void iniciarSesion(Cliente usuario) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))));
    }

    public static void cerrarSesion() {
        SecurityContextHolder.clearContext();
    }
}
