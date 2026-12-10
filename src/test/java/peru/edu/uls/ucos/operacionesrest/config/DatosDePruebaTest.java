package peru.edu.uls.ucos.operacionesrest.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;

import peru.edu.uls.ucos.operacionesrest.categoria.CategoriaRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.pedido.EstadoPedido;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;
import peru.edu.uls.ucos.operacionesrest.venta.EstadoVenta;
import peru.edu.uls.ucos.operacionesrest.venta.VentaRepository;

// Comprueba que los datos de prueba se cargan completos sobre una base vacía
// (lo mismo que ocurre en Neon después de borrar la base).
@ActiveProfiles("test")
@SpringBootTest(properties = {
        "app.datos-prueba=true",
        "spring.datasource.url=jdbc:h2:mem:datos-prueba-test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
})
class DatosDePruebaTest {

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void cargaCatalogosUsuariosYProcesos() {
        assertThat(categoriaRepository.count()).isEqualTo(5);
        assertThat(productoRepository.count()).isEqualTo(10);
        assertThat(clienteRepository.count()).isEqualTo(3);

        var admin = clienteRepository.findByEmailIgnoreCase("admin@gmail.com").orElseThrow();
        assertThat(admin.getRol()).isEqualTo(RolUsuario.EMPLEADO);
        assertThat(passwordEncoder.matches(DatosDePrueba.CLAVE, admin.getPassword())).isTrue();

        assertThat(pedidoRepository.findAll())
                .extracting(pedido -> pedido.getEstado())
                .containsExactlyInAnyOrder(EstadoPedido.PENDIENTE, EstadoPedido.COMPLETADO);
        assertThat(ventaRepository.findAll())
                .extracting(venta -> venta.getEstado())
                .containsExactly(EstadoVenta.EN_PAGO);
    }
}
