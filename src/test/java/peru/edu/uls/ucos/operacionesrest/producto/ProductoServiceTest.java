package peru.edu.uls.ucos.operacionesrest.producto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import peru.edu.uls.ucos.operacionesrest.categoria.Categoria;
import peru.edu.uls.ucos.operacionesrest.categoria.CategoriaRepository;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoRepository;
import peru.edu.uls.ucos.operacionesrest.detallecompra.DetalleCompraRepository;
import peru.edu.uls.ucos.operacionesrest.detallepedido.DetallePedidoRepository;
import peru.edu.uls.ucos.operacionesrest.excepciones.ProductoEnUsoException;
import peru.edu.uls.ucos.operacionesrest.proveedor.ProveedorRepository;
import peru.edu.uls.ucos.operacionesrest.ventadetalle.VentaDetalleRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    @Mock
    private DetalleCarritoRepository detalleCarritoRepository;

    @Mock
    private DetalleCompraRepository detalleCompraRepository;

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @Mock
    private VentaDetalleRepository ventaDetalleRepository;

    private ProductoService service;

    @BeforeEach
    void setUp() {
        service = new ProductoService(
                productoRepository,
                new ProductoMapper(),
                categoriaRepository,
                proveedorRepository,
                detalleCarritoRepository,
                detalleCompraRepository,
                detallePedidoRepository,
                ventaDetalleRepository);
    }

    @Test
    void listarProductos_devuelveTodosLosProductos() {
        Producto producto = new Producto("Teclado", "Marca", 25.0, 4);
        producto.setId(1L);
        when(productoRepository.findAll()).thenReturn(List.of(producto));

        List<ProductoResponse> resultado = service.listarProductos();

        assertEquals(List.of(new ProductoResponse(1L, "Teclado", "Marca", 25.0, 4, null)), resultado);
    }

    @Test
    void actualizarProducto_actualizaTodosLosCamposIncluidaCategoria() {
        Producto producto = new Producto("Teclado", "Marca", 25.0, 4);
        producto.setId(1L);
        Categoria categoria = new Categoria("Accesorios", "Accesorios para PC");
        categoria.setId(2L);
        ProductoRequest request = new ProductoRequest("Teclado mecánico", "Marca X", 70.0, 8, 2L);

        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(categoria));
        when(productoRepository.save(producto)).thenReturn(producto);

        ProductoResponse resultado = service.actualizarProducto(1L, request);

        assertEquals(new ProductoResponse(1L, "Teclado mecánico", "Marca X", 70.0, 8, 2L), resultado);
    }

    @Test
    void eliminarProducto_borraCuandoNoTieneReferencias() {
        Producto producto = new Producto("Teclado", "Marca", 25.0, 4);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));

        service.eliminarProducto(1L);

        verify(productoRepository).delete(producto);
    }

    @Test
    void eliminarProducto_rechazaReferenciasEnCarrito() {
        verificarBorradoBloqueado(
                () -> when(detalleCarritoRepository.existsByProductoId(1L)).thenReturn(true));
    }

    @Test
    void eliminarProducto_rechazaReferenciasEnCompras() {
        verificarBorradoBloqueado(
                () -> when(detalleCompraRepository.existsByProductoId(1L)).thenReturn(true));
    }

    @Test
    void eliminarProducto_rechazaReferenciasEnPedidos() {
        verificarBorradoBloqueado(
                () -> when(detallePedidoRepository.existsByProductoId(1L)).thenReturn(true));
    }

    @Test
    void eliminarProducto_rechazaReferenciasEnVentas() {
        verificarBorradoBloqueado(
                () -> when(ventaDetalleRepository.existsByProductoId(1L)).thenReturn(true));
    }

    private void verificarBorradoBloqueado(Runnable configurarReferencia) {
        Producto producto = new Producto("Teclado", "Marca", 25.0, 4);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        configurarReferencia.run();

        ProductoEnUsoException exception = assertThrows(
                ProductoEnUsoException.class,
                () -> service.eliminarProducto(1L));

        assertEquals("No se puede eliminar el producto porque ya figura en carritos, pedidos, ventas o compras.",
                exception.getMessage());
        verify(productoRepository, never()).delete(producto);
    }
}
