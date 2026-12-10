package peru.edu.uls.ucos.operacionesrest.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import peru.edu.uls.ucos.operacionesrest.DatosPrueba;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.cliente.ClienteRepository;
import peru.edu.uls.ucos.operacionesrest.cliente.RolUsuario;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Prueba el flujo LINEAL del cliente por HTTP, como lo haría un usuario real (sin esperar a nadie):
// 1. Generar pedido desde el carrito (reserva stock).
// 2. Finalizar compra: elige plan y paga la 1.ª cuota -> nace la venta.
// 3. Pagar las cuotas restantes -> la venta queda PAGADA.
@ActiveProfiles("test")
@SpringBootTest
class ProcesoPedidoTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ProductoRepository productoRepository;

    private MockMvc mockMvc;
    private Cliente cliente;
    private Cliente otroCliente;
    private Producto producto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        cliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        otroCliente = DatosPrueba.crearCliente(clienteRepository, RolUsuario.CLIENTE);
        producto = DatosPrueba.crearProducto(productoRepository, 100.0, 5);
    }

    @Test
    @DisplayName("Flujo completo: carrito -> pedido -> finalizar compra en 3 cuotas -> pagar cuotas restantes")
    void flujoCompleto() throws Exception {
        // 1. El cliente arma su carrito: el precio sale del catálogo
        agregarAlCarrito(cliente, producto.getId(), 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.total").value(300.0));

        // 2. Genera el pedido: se reserva el stock y el carrito queda vacío
        Long pedidoId = generarPedido(cliente);
        assertEquals(2, stockActual());
        mockMvc.perform(get("/api/carritos/mio").with(como(cliente)))
                .andExpect(jsonPath("$.detalles.length()").value(0));

        // 3. Antes de pagar, ve cómo quedarían las cuotas
        mockMvc.perform(get("/api/planes-pago/simulacion")
                        .param("pedidoId", pedidoId.toString()).param("cantCuotas", "3")
                        .with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoPago").value("CUOTAS"))
                .andExpect(jsonPath("$.montos[0]").value(100.0));

        // 4. Finaliza la compra en 3 cuotas: nace la venta con la 1.ª cuota pagada
        MvcResult compra = finalizarCompra(cliente, pedidoId, 3, "YAPE")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.venta.estado").value("EN_PAGO"))
                .andExpect(jsonPath("$.venta.pedidoId").value(pedidoId))
                .andExpect(jsonPath("$.planPago.tipoPago").value("CUOTAS"))
                .andExpect(jsonPath("$.planPago.cuotas.length()").value(3))
                .andExpect(jsonPath("$.planPago.cuotas[0].estado").value("PAGADA"))
                .andExpect(jsonPath("$.planPago.cuotas[1].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.primerPago.metodo").value("YAPE"))
                .andReturn();
        Long cuota2 = leerId(compra, "$.planPago.cuotas[1].id");
        Long cuota3 = leerId(compra, "$.planPago.cuotas[2].id");

        // El pedido quedó COMPLETADO y el stock no se volvió a descontar
        mockMvc.perform(get("/api/pedidos/{id}", pedidoId).with(como(cliente)))
                .andExpect(jsonPath("$.estado").value("COMPLETADO"));
        assertEquals(2, stockActual());

        // 5. Reglas de pago: en orden y por el monto exacto
        pagar(cliente, cuota3, 100.0).andExpect(status().isConflict());
        pagar(cliente, cuota2, 50.0).andExpect(status().isBadRequest());

        pagar(cliente, cuota2, 100.0).andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoVenta").value("EN_PAGO"));
        pagar(cliente, cuota2, 100.0).andExpect(status().isConflict()); // no se paga dos veces
        pagar(cliente, cuota3, 100.0).andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoVenta").value("PAGADA"));
    }

    @Test
    @DisplayName("Al contado: la venta nace PAGADA al finalizar la compra")
    void pagoAlContado() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 1).andExpect(status().isOk());
        Long pedidoId = generarPedido(cliente);

        finalizarCompra(cliente, pedidoId, 1, "tarjeta")   // el método no distingue mayúsculas
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.planPago.tipoPago").value("CONTADO"))
                .andExpect(jsonPath("$.planPago.cuotas.length()").value(1))
                .andExpect(jsonPath("$.venta.estado").value("PAGADA"));
    }

    @Test
    @DisplayName("Un pedido no se puede pagar dos veces ni cancelar después de pagado")
    void pedidoCompletadoNoSeRepiteNiSeCancela() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 1).andExpect(status().isOk());
        Long pedidoId = generarPedido(cliente);
        finalizarCompra(cliente, pedidoId, 2, "EFECTIVO").andExpect(status().isCreated());

        finalizarCompra(cliente, pedidoId, 2, "EFECTIVO").andExpect(status().isConflict());
        mockMvc.perform(put("/api/pedidos/{id}/cancelar", pedidoId).with(csrf()).with(como(cliente)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Cancelar un pedido PENDIENTE devuelve el stock y ya no se puede pagar")
    void cancelarPedidoDevuelveStock() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 2).andExpect(status().isOk());
        Long pedidoId = generarPedido(cliente);
        assertEquals(3, stockActual());

        mockMvc.perform(put("/api/pedidos/{id}/cancelar", pedidoId).with(csrf()).with(como(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));
        assertEquals(5, stockActual());

        finalizarCompra(cliente, pedidoId, 1, "YAPE").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Validaciones al finalizar la compra: cuotas de 1 a 12 y método de pago válido")
    void validacionesFinalizarCompra() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 1).andExpect(status().isOk());
        Long pedidoId = generarPedido(cliente);

        finalizarCompra(cliente, pedidoId, 0, "YAPE").andExpect(status().isBadRequest());
        finalizarCompra(cliente, pedidoId, 13, "YAPE").andExpect(status().isBadRequest());
        finalizarCompra(cliente, pedidoId, 3, "BITCOIN").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("No se puede generar un pedido con el carrito vacío")
    void pedidoConCarritoVacio() throws Exception {
        mockMvc.perform(post("/api/pedidos/mi-carrito").with(csrf()).with(como(cliente)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("No se puede agregar al carrito más unidades que el stock")
    void carritoRechazaCantidadMayorAlStock() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 6).andExpect(status().isUnprocessableContent());
    }

    @Test
    @DisplayName("Seguridad: un cliente no paga ni ve pedidos de otros, y sin sesión no hay acceso")
    void reglasDeSeguridad() throws Exception {
        agregarAlCarrito(cliente, producto.getId(), 1).andExpect(status().isOk());
        Long pedidoId = generarPedido(cliente);

        finalizarCompra(otroCliente, pedidoId, 1, "YAPE").andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pedidos/{id}", pedidoId).with(como(otroCliente)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pedidos/{id}", pedidoId))
                .andExpect(status().isUnauthorized());
    }

    // ===================== Ayudantes =====================

    private ResultActions agregarAlCarrito(Cliente usuario, Long productoId, int cantidad) throws Exception {
        return mockMvc.perform(post("/api/carritos/mio/items").with(csrf()).with(como(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productoId\":" + productoId + ",\"cantidad\":" + cantidad + "}"));
    }

    private Long generarPedido(Cliente usuario) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/pedidos/mi-carrito").with(csrf()).with(como(usuario)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn();
        return leerId(resultado, "$.id");
    }

    private ResultActions finalizarCompra(Cliente usuario, Long pedidoId, int cantCuotas, String metodo)
            throws Exception {
        return mockMvc.perform(post("/api/ventas/finalizar-compra").with(csrf()).with(como(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pedidoId\":" + pedidoId + ",\"cantCuotas\":" + cantCuotas
                        + ",\"metodo\":\"" + metodo + "\"}"));
    }

    private ResultActions pagar(Cliente usuario, Long cuotaId, double monto) throws Exception {
        return mockMvc.perform(post("/api/pagos").with(csrf()).with(como(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodo\":\"YAPE\",\"monto\":" + monto + ",\"cuotaId\":" + cuotaId + "}"));
    }

    private int stockActual() {
        return productoRepository.findById(producto.getId()).orElseThrow().getStock();
    }

    private static Long leerId(MvcResult resultado, String ruta) throws Exception {
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), ruta);
        return id.longValue();
    }
}
