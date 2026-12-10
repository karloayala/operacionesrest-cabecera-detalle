package peru.edu.uls.ucos.operacionesrest.carrito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static peru.edu.uls.ucos.operacionesrest.DatosPrueba.como;

import java.util.List;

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
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarrito;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoRepository;
import peru.edu.uls.ucos.operacionesrest.direccion.Direccion;
import peru.edu.uls.ucos.operacionesrest.direccion.DireccionRepository;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Pruebas del carrito ("mi carrito") y de las consultas protegidas por dueño.
@ActiveProfiles("test")
@SpringBootTest
class TestCarrito {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private DireccionRepository direccionRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private DetalleCarritoRepository detalleCarritoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    private MockMvc mockMvc;
    private Cliente cliente;
    private Cliente otroCliente;
    private Cliente empleado;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        cliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        otroCliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        empleado = DatosPrueba.crearCliente(clienteRepository, RolUsuario.EMPLEADO);
    }

    @Test
    void consultaClientePorId_soloDuenoOEmpleado() throws Exception {
        mockMvc.perform(get("/api/clientes/{id}", cliente.getId()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cliente.getId()));
        mockMvc.perform(get("/api/clientes/{id}", cliente.getId()).with(como(empleado)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/clientes/{id}", cliente.getId()).with(como(otroCliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultaDireccionPorId_soloDuenoOEmpleado() throws Exception {
        Direccion direccion = direccionRepository.save(
                new Direccion("Av. Ejército 123", "Arequipa", "04001", cliente));

        mockMvc.perform(get("/api/direcciones/{id}", direccion.getId()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clienteId").value(cliente.getId()));
        mockMvc.perform(get("/api/direcciones/{id}", direccion.getId()).with(como(otroCliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultaCarritoYDetallePorId_soloDuenoOEmpleado() throws Exception {
        Carrito carrito = carritoRepository.save(new Carrito(EstadoCarrito.ACTIVO, cliente));
        Producto producto = DatosPrueba.crearProducto(productoRepository, 25.0, 10);
        DetalleCarrito detalle = detalleCarritoRepository.save(new DetalleCarrito(carrito, producto, 2, 25.0));

        mockMvc.perform(get("/api/carritos/{id}", carrito.getId()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
        mockMvc.perform(get("/api/detalle-carrito/{id}", detalle.getId()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productoId").value(producto.getId()));

        mockMvc.perform(get("/api/carritos/{id}", carrito.getId()).with(como(otroCliente)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/detalle-carrito/{id}", detalle.getId()).with(como(otroCliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void miCarrito_agregarActualizarYQuitar() throws Exception {
        Producto teclado = DatosPrueba.crearProducto(productoRepository, 25.0, 10);

        // Agregar dos veces el mismo producto suma la cantidad en la misma línea
        agregar(teclado.getId(), 1);
        String respuesta = agregar(teclado.getId(), 2);
        Number detalleId = JsonPath.read(respuesta, "$.detalles[0].id");
        assertEquals(1, ((List<?>) JsonPath.read(respuesta, "$.detalles")).size());

        mockMvc.perform(put("/api/carritos/mio/items/{id}", detalleId).with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cantidad\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(100.0));

        mockMvc.perform(delete("/api/carritos/mio/items/{id}", detalleId).with(csrf()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles.length()").value(0))
                .andExpect(jsonPath("$.total").value(0.0));
    }

    @Test
    void empleadoRegistraCarritoConPrecioDelCatalogo() throws Exception {
        Producto teclado = DatosPrueba.crearProducto(productoRepository, 25.0, 10);
        Producto raton = DatosPrueba.crearProducto(productoRepository, 40.0, 10);
        String contenido = """
                {
                  "clienteId": %d,
                  "detalles": [
                    {"productoId": %d, "cantidad": 2},
                    {"productoId": %d, "cantidad": 1}
                  ]
                }
                """.formatted(cliente.getId(), teclado.getId(), raton.getId());

        mockMvc.perform(post("/api/carritos").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contenido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.total").value(90.0));

        // Un cliente no puede usar este endpoint
        mockMvc.perform(post("/api/carritos").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contenido))
                .andExpect(status().isForbidden());
    }

    private String agregar(Long productoId, int cantidad) throws Exception {
        return mockMvc.perform(post("/api/carritos/mio/items").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":" + productoId + ",\"cantidad\":" + cantidad + "}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}
