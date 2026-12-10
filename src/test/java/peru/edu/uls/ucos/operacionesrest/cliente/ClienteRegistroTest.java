package peru.edu.uls.ucos.operacionesrest.cliente;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.JsonPathExpectationsHelper;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import peru.edu.uls.ucos.operacionesrest.carrito.CarritoRepository;
import peru.edu.uls.ucos.operacionesrest.carrito.EstadoCarrito;
import peru.edu.uls.ucos.operacionesrest.direccion.DireccionRepository;
@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cliente-registro-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
class ClienteRegistroTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private DireccionRepository direccionRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        carritoRepository.deleteAll();
        direccionRepository.deleteAll();
        clienteRepository.deleteAll();
    }

    @Test
    void registraClienteConDireccionCarritoRolYPasswordCodificada() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("ana@example.test", "100")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.direccionId").isNumber())
                .andExpect(jsonPath("$.carritoId").isNumber())
                .andExpect(jsonPath("$.password").doesNotExist());

        Cliente cliente = clienteRepository.findByDocumento("100").orElseThrow();
        assertNotEquals("ClaveSegura123!", cliente.getPassword());
        assertTrue(passwordEncoder.matches("ClaveSegura123!", cliente.getPassword()));
        assertTrue(direccionRepository.findAll().stream()
                .anyMatch(direccion -> direccion.getCliente().getId().equals(cliente.getId())));
        assertTrue(carritoRepository.findAll().stream()
                .anyMatch(carrito -> carrito.getCliente().getId().equals(cliente.getId())
                        && carrito.getEstado() == EstadoCarrito.ACTIVO));
    }

    @Test
    void rechazaDocumentoYCorreoDuplicados() throws Exception {
        Cliente existente = new Cliente("Cliente existente", "200", "existente@example.test");
        clienteRepository.saveAndFlush(existente);

        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("existente@example.test", "201")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("nuevo@example.test", "200")))
                .andExpect(status().isConflict());
    }

    @Test
    void rechazaCamposObligatoriosVacios() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": " ",
                                  "documento": "300",
                                  "password": "ClaveSegura123!",
                                  "email": "nuevo@example.test",
                                  "calle": "Calle 1",
                                  "ciudad": "Arequipa",
                                  "codigoPostal": "04001"
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertTrue(clienteRepository.findAll().isEmpty());
        assertTrue(direccionRepository.findAll().isEmpty());
        assertTrue(carritoRepository.findAll().isEmpty());
    }

    @Test
    void rechazaDocumentoConLetras() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("letras@example.test", "123ABC")))
                .andExpect(status().isBadRequest());

        assertTrue(clienteRepository.findAll().isEmpty());
    }

    @Test
    void iniciaSesionConCorreoYRestringeRutasDeEmpleado() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("ana@example.test", "101")))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana@example.test",
                                  "password": "ClaveSegura123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.test"));

        mockMvc.perform(get("/api/proveedores").session(session))
                .andExpect(status().isForbidden());
        Long clienteId = clienteRepository.findByEmailIgnoreCase("ana@example.test")
                .orElseThrow().getId();
        mockMvc.perform(put("/api/clientes/{id}/rol/empleado", clienteId)
                        .with(csrf())
                        .session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void obtieneCsrfTokenParaUsarDesdeElFrontend() throws Exception {
        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String csrfResponse = csrfResult.getResponse().getContentAsString();
        String token = (String) new JsonPathExpectationsHelper("$.token").evaluateJsonPath(csrfResponse);
        MockHttpSession csrfSession = (MockHttpSession) csrfResult.getRequest().getSession(false);

        mockMvc.perform(post("/api/auth/signup")
                        .session(csrfSession)
                        .header("X-CSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("csrf@example.test", "102")))
                .andExpect(status().isCreated());
    }

    @Test
    void empleadoPuedeConsultarRutasExclusivasDeEmpleado() throws Exception {
        Cliente empleado = new Cliente("Empleado", "103", "empleado@example.test");
        empleado.setPassword(passwordEncoder.encode("ClaveEmpleado123!"));
        empleado.setRol(RolUsuario.EMPLEADO);
        clienteRepository.saveAndFlush(empleado);

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "empleado@example.test",
                                  "password": "ClaveEmpleado123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mockMvc.perform(get("/api/proveedores").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void empleadoPuedeConvertirClienteEnEmpleado() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro("cliente@example.test", "104")))
                .andExpect(status().isCreated());

        Cliente empleado = new Cliente("Empleado", "105", "empleado@example.test");
        empleado.setPassword(passwordEncoder.encode("ClaveEmpleado123!"));
        empleado.setRol(RolUsuario.EMPLEADO);
        clienteRepository.saveAndFlush(empleado);

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "empleado@example.test",
                                  "password": "ClaveEmpleado123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        Long clienteId = clienteRepository.findByEmailIgnoreCase("cliente@example.test")
                .orElseThrow().getId();

        mockMvc.perform(put("/api/clientes/{id}/rol/empleado", clienteId)
                        .with(csrf())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"));
    }

    @Test
    void rechazaCredencialesIncorrectas() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "noexiste@example.test",
                                  "password": "incorrecta"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    private String registro(String email, String documento) {
        return """
                {
                  "nombre": "Ana Torres",
                  "documento": "%s",
                  "password": "ClaveSegura123!",
                  "email": "%s",
                  "calle": "Av. Ejército 123",
                  "ciudad": "Arequipa",
                  "codigoPostal": "04001"
                }
                """.formatted(documento, email);
    }
}
