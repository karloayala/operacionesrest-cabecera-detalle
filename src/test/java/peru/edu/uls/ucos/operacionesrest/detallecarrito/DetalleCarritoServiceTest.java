package peru.edu.uls.ucos.operacionesrest.detallecarrito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.carrito.Carrito;
import peru.edu.uls.ucos.operacionesrest.carrito.CarritoRepository;
import peru.edu.uls.ucos.operacionesrest.carrito.EstadoCarrito;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.excepciones.CarritoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.StockInsuficienteException;
import peru.edu.uls.ucos.operacionesrest.producto.Producto;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

// Pruebas unitarias de las reglas del carrito (sin base de datos).
@ExtendWith(MockitoExtension.class)
class DetalleCarritoServiceTest {

    @Mock
    private DetalleCarritoRepository detalleRepository;

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private UsuarioActual usuarioActual;

    private DetalleCarritoService service;
    private Carrito carrito;
    private Producto teclado;

    @BeforeEach
    void setUp() {
        service = new DetalleCarritoService(
                detalleRepository, new DetalleCarritoMapper(), carritoRepository, productoRepository, usuarioActual);

        carrito = new Carrito(EstadoCarrito.ACTIVO, new Cliente("Ana", "100", "ana@example.test"));
        carrito.setId(5L);

        teclado = new Producto("Teclado", "Marca", 25.0, 3);
        teclado.setId(10L);
    }

    @Test
    void agregarDetalle_lanzaExcepcionCuandoCarritoNoExiste() {
        when(carritoRepository.buscarPorIdConBloqueo(99L)).thenReturn(Optional.empty());

        assertThrows(CarritoNoEncontradoException.class,
                () -> service.agregarDetalle(new DetalleCarritoRequest(99L, 10L, 2)));
    }

    @Test
    void agregarProducto_usaElPrecioDelCatalogo() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(teclado));

        DetalleCarrito detalle = service.agregarProducto(carrito, 10L, 2);

        assertEquals(25.0, detalle.getPrecioUnitario());
        assertEquals(2, detalle.getCantidad());
        assertEquals(50.0, carrito.calcularTotal());
    }

    @Test
    void agregarProducto_sumaCantidadSiElProductoYaEstaEnElCarrito() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(teclado));

        service.agregarProducto(carrito, 10L, 1);
        service.agregarProducto(carrito, 10L, 2);

        assertEquals(1, carrito.getDetalles().size());
        assertEquals(3, carrito.getDetalles().get(0).getCantidad());
    }

    @Test
    void agregarProducto_rechazaCantidadMayorAlStock() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(teclado));

        assertThrows(StockInsuficienteException.class, () -> service.agregarProducto(carrito, 10L, 4));
    }

    @Test
    void agregarProducto_rechazaCantidadCeroONegativa() {
        assertThrows(IllegalArgumentException.class, () -> service.agregarProducto(carrito, 10L, 0));
    }

    @Test
    void agregarProducto_rechazaCarritoProcesado() {
        carrito.setEstado(EstadoCarrito.PROCESADO);

        assertThrows(OperacionNoPermitidaException.class, () -> service.agregarProducto(carrito, 10L, 1));
    }
}
