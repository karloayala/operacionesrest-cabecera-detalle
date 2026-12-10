package peru.edu.uls.ucos.operacionesrest.planpago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static peru.edu.uls.ucos.operacionesrest.DatosPrueba.como;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoItemRequest;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoService;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoService;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Pruebas del plan de pago: simulación, división en cuotas, consultas y permisos.
@ActiveProfiles("test")
@SpringBootTest
class PlanPagoCuotaPagoIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CarritoService carritoService;

    @Autowired
    private PedidoService pedidoService;

    private MockMvc mockMvc;
    private Cliente cliente;
    private Cliente otroCliente;
    private Long pedidoId;

    @BeforeEach
    void prepararDatos() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        cliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        otroCliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);

        // Pedido PENDIENTE de S/ 100.00 listo para finalizar la compra
        Producto producto = DatosPrueba.crearProducto(productoRepository, 100.0, 10);
        DatosPrueba.iniciarSesion(cliente);
        carritoService.agregarAMiCarrito(new CarritoItemRequest(producto.getId(), 1));
        pedidoId = pedidoService.generarPedidoDesdeMiCarrito().id();
        DatosPrueba.cerrarSesion();
    }

    @AfterEach
    void limpiarSesion() {
        DatosPrueba.cerrarSesion();
    }

    @Test
    @DisplayName("La simulación divide el total sin perder céntimos (100 / 3) y no guarda nada")
    void simulacionDivideSinPerderCentimos() throws Exception {
        String respuesta = simular(cliente, 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.montos[0]").value(33.34))
                .andExpect(jsonPath("$.montos[1]").value(33.33))
                .andReturn().getResponse().getContentAsString();

        List<Number> montos = JsonPath.read(respuesta, "$.montos");
        double suma = montos.stream().mapToDouble(Number::doubleValue).sum();
        assertThat(suma).isCloseTo(100.0, offset(0.001));

        // Simular no cambia el pedido: sigue PENDIENTE
        mockMvc.perform(get("/api/pedidos/{id}", pedidoId).with(como(cliente)))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("Simulación: rechaza cuotas fuera de 1 a 12 y pedidos ajenos")
    void simulacionValidaCuotasYDueno() throws Exception {
        simular(cliente, 0).andExpect(status().isBadRequest());
        simular(cliente, 13).andExpect(status().isBadRequest());
        simular(otroCliente, 3).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Después de finalizar la compra se consulta el plan por ID, por venta y cada cuota")
    void consultasDelPlan() throws Exception {
        String respuesta = finalizarCompra(cliente, 2).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number planId = JsonPath.read(respuesta, "$.planPago.id");
        Number ventaId = JsonPath.read(respuesta, "$.venta.id");
        Number cuotaId = JsonPath.read(respuesta, "$.planPago.cuotas[1].id");

        mockMvc.perform(get("/api/planes-pago/{id}", planId).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantCuotas").value(2));
        mockMvc.perform(get("/api/planes-pago/venta/{id}", ventaId).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(planId));
        mockMvc.perform(get("/api/cuotas/{id}", cuotaId).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroCuota").value(2))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        // Otro cliente no puede ver las cuotas ajenas
        mockMvc.perform(get("/api/cuotas/{id}", cuotaId).with(como(otroCliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rechaza métodos de pago no válidos al pagar una cuota")
    void rechazaMetodoDePagoInvalido() throws Exception {
        String respuesta = finalizarCompra(cliente, 2).andReturn().getResponse().getContentAsString();
        Number cuotaId = JsonPath.read(respuesta, "$.planPago.cuotas[1].id");

        mockMvc.perform(post("/api/pagos").with(csrf()).with(como(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metodo\":\"BITCOIN\",\"monto\":50.0,\"cuotaId\":" + cuotaId + "}"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions simular(Cliente usuario, int cantCuotas) throws Exception {
        return mockMvc.perform(get("/api/planes-pago/simulacion")
                .param("pedidoId", pedidoId.toString())
                .param("cantCuotas", String.valueOf(cantCuotas))
                .with(como(usuario)));
    }

    private ResultActions finalizarCompra(Cliente usuario, int cantCuotas) throws Exception {
        return mockMvc.perform(post("/api/ventas/finalizar-compra").with(csrf()).with(como(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pedidoId\":" + pedidoId + ",\"cantCuotas\":" + cantCuotas + ",\"metodo\":\"YAPE\"}"));
    }
}
