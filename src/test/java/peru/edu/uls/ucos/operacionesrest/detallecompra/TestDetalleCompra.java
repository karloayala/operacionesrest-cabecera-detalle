package peru.edu.uls.ucos.operacionesrest.detallecompra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;
import peru.edu.uls.ucos.operacionesrest.proveedor.Proveedor;
import peru.edu.uls.ucos.operacionesrest.proveedor.ProveedorRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
class TestDetalleCompra {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProveedorRepository proveedorRepository;

    @Autowired
    private ProductoRepository productoRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void testConsultarDetalleCompraPorId() throws Exception {
        // Se registra una compra para tener un detalle que consultar (la base H2 empieza vacía)
        Proveedor proveedor = proveedorRepository.save(new Proveedor("Tech Supply", "Contacto", "999888777"));
        Producto producto = DatosPrueba.crearProducto(productoRepository, 50.0, 1);
        String compra = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"proveedorId\":" + proveedor.getId()
                                + ",\"detalles\":[{\"productoId\":" + producto.getId()
                                + ",\"cantidad\":3,\"precioUnitario\":40.0}]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number compraId = JsonPath.read(compra, "$.id");

        String detalles = mockMvc.perform(get("/api/detalle-compras/compra/{id}", compraId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number detalleId = JsonPath.read(detalles, "$[0].id");

        mockMvc.perform(get("/api/detalle-compras/{id}", detalleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(detalleId));
    }
}
