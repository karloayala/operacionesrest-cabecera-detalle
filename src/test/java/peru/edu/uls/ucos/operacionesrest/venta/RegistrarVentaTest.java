package peru.edu.uls.ucos.operacionesrest.venta;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static peru.edu.uls.ucos.operacionesrest.DatosPrueba.como;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;

@ActiveProfiles("test")
@SpringBootTest
class RegistrarVentaTest {

    private static final String CUERPO = "{\"pedidoId\":9999,\"cantCuotas\":1,\"metodo\":\"YAPE\"}";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteRepository clienteRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    @DisplayName("Finalizar la compra de un pedido que no existe responde 404")
    void finalizarCompraPedidoInexistente() throws Exception {
        var cliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        mockMvc.perform(post("/api/ventas/finalizar-compra").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Finalizar la compra sin sesión responde 401")
    void finalizarCompraSinSesion() throws Exception {
        mockMvc.perform(post("/api/ventas/finalizar-compra").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized());
    }
}
