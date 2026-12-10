package peru.edu.uls.ucos.operacionesrest.producto;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static peru.edu.uls.ucos.operacionesrest.DatosPrueba.como;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;

// CRUD de Producto (catálogo): consultas para todos, cambios solo para EMPLEADO.
@ActiveProfiles("test")
@SpringBootTest
class TestProducto {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    private MockMvc mockMvc;
    private Cliente empleado;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        empleado = DatosPrueba.crearCliente(clienteRepository, RolUsuario.EMPLEADO);
        cliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
    }

    @Test
    void testConsultarProductoPorId() throws Exception {
        Producto producto = DatosPrueba.crearProducto(productoRepository, 25.0, 4);

        mockMvc.perform(get("/api/productos/{id}", producto.getId()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(producto.getId()));
    }

    @Test
    void testRechazaPrecioYStockInvalidos() throws Exception {
        mockMvc.perform(post("/api/productos").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mouse\",\"marca\":\"X\",\"precio\":0,\"stock\":5}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/productos").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mouse\",\"marca\":\"X\",\"precio\":10,\"stock\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testClienteNoPuedeCrearProductos() throws Exception {
        mockMvc.perform(post("/api/productos").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mouse\",\"marca\":\"X\",\"precio\":10,\"stock\":5}"))
                .andExpect(status().isForbidden());
    }
}
