package peru.edu.uls.ucos.operacionesrest.proveedor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
class TestProveedor {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProveedorRepository proveedorRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void testConsultarProveedorPorId() throws Exception {
        // Los tests usan una base H2 vacía: se crea el proveedor antes de consultarlo
        Proveedor proveedor = proveedorRepository.save(new Proveedor("Tech Supply", "Contacto", "999888777"));

        mockMvc.perform(get("/api/proveedores/{id}", proveedor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(proveedor.getId()));
    }
}
