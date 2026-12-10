package peru.edu.uls.ucos.operacionesrest.categoria;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.jayway.jsonpath.JsonPath;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// CRUD de Categoría (catálogo): solo el EMPLEADO crea, edita y elimina; todos pueden consultar.
@ActiveProfiles("test")
@SpringBootTest
class TestCategoria {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CategoriaRepository categoriaRepository;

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
    void crudCompletoComoEmpleado() throws Exception {
        String nombre = "Monitores " + DatosPrueba.siguiente();

        // Crear
        String creada = mockMvc.perform(post("/api/categorias").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(nombre, "Pantallas")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(creada, "$.id");

        // Consultar
        mockMvc.perform(get("/api/categorias/{id}", id).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(nombre));

        // Actualizar
        mockMvc.perform(put("/api/categorias/{id}", id).with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(nombre + " LED", "Pantallas LED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("Pantallas LED"));

        // Eliminar
        mockMvc.perform(delete("/api/categorias/{id}", id).with(csrf()).with(como(empleado)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/categorias/{id}", id).with(como(empleado)))
                .andExpect(status().isNotFound());
    }

    @Test
    void validaNombreObligatorioYDuplicado() throws Exception {
        Categoria existente = DatosPrueba.crearCategoria(categoriaRepository);

        mockMvc.perform(post("/api/categorias").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  ", "Sin nombre")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/categorias").with(csrf()).with(como(empleado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(existente.getNombre().toUpperCase(), "Duplicada")))
                .andExpect(status().isConflict());
    }

    @Test
    void noEliminaCategoriaConProductos() throws Exception {
        Categoria categoria = DatosPrueba.crearCategoria(categoriaRepository);
        Producto producto = DatosPrueba.crearProducto(productoRepository, 10.0, 1);
        producto.setCategoria(categoria);
        productoRepository.saveAndFlush(producto);

        mockMvc.perform(delete("/api/categorias/{id}", categoria.getId()).with(csrf()).with(como(empleado)))
                .andExpect(status().isConflict());
    }

    @Test
    void clienteNoPuedeModificarElCatalogo() throws Exception {
        mockMvc.perform(post("/api/categorias").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Intento " + DatosPrueba.siguiente(), "No permitido")))
                .andExpect(status().isForbidden());
    }

    private static String json(String nombre, String descripcion) {
        return "{\"nombre\":\"" + nombre + "\",\"descripcion\":\"" + descripcion + "\"}";
    }
}
