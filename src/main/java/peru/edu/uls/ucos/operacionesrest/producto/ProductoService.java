package peru.edu.uls.ucos.operacionesrest.producto;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.categoria.Categoria;
import peru.edu.uls.ucos.operacionesrest.categoria.CategoriaRepository;
import peru.edu.uls.ucos.operacionesrest.proveedor.ProveedorRepository;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.StockInsuficienteException;
import peru.edu.uls.ucos.operacionesrest.excepciones.ProductoEnUsoException;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarritoRepository;
import peru.edu.uls.ucos.operacionesrest.detallecompra.DetalleCompraRepository;
import peru.edu.uls.ucos.operacionesrest.detallepedido.DetallePedidoRepository;
import peru.edu.uls.ucos.operacionesrest.ventadetalle.VentaDetalleRepository;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repository;
    private final ProductoMapper mapper;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;
    private final DetalleCarritoRepository detalleCarritoRepository;
    private final DetalleCompraRepository detalleCompraRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final VentaDetalleRepository ventaDetalleRepository;

    public ProductoService(ProductoRepository repository,
                           ProductoMapper mapper,
                           CategoriaRepository categoriaRepository,
                           ProveedorRepository proveedorRepository,
                           DetalleCarritoRepository detalleCarritoRepository,
                           DetalleCompraRepository detalleCompraRepository,
                           DetallePedidoRepository detallePedidoRepository,
                           VentaDetalleRepository ventaDetalleRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.categoriaRepository = categoriaRepository;
        this.proveedorRepository = proveedorRepository;
        this.detalleCarritoRepository = detalleCarritoRepository;
        this.detalleCompraRepository = detalleCompraRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.ventaDetalleRepository = ventaDetalleRepository;
    }

    // Bloquea la fila del producto y deja en la entidad su stock REAL.
    // Si el producto ya estaba cargado en esta transacción (por ejemplo, al leer el carrito),
    // Hibernate tiene una copia en memoria con un stock que puede estar desactualizado.
    // Por eso el stock se lee directamente de la base con SELECT ... FOR UPDATE: la fila queda
    // bloqueada hasta el commit y el valor siempre es el último confirmado.
    // Sin esto, dos clientes podrían comprar la última unidad al mismo tiempo.
    private Producto bloquearProducto(Long productoId) {
        Producto producto = repository.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con ID: " + productoId));
        Integer stockReal = repository.leerStockConBloqueo(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con ID: " + productoId));
        producto.setStock(stockReal);
        return producto;
    }

    @Transactional
    public ProductoResponse registrarProductoNuevo(ProductoRequest request) {
        validarDatos(request);
        if (repository.existsByNombreIgnoreCase(request.nombre())) {
            throw new RecursoDuplicadoException("Ya existe un producto registrado con el nombre: " + request.nombre());
        }
        
        Categoria categoria = null;
        if (request.categoriaId() != null) {
            categoria = categoriaRepository.findById(request.categoriaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada con ID: " + request.categoriaId()));
        }

        Producto nuevoProducto = mapper.aEntidad(request, categoria);
        Producto productoGuardado = repository.save(nuevoProducto);
        return mapper.aRespuesta(productoGuardado);
    }

    @Transactional(readOnly = true)
    public ProductoResponse consultarProductoPorId(Long id) {
        return repository.findById(id)
                .map(mapper::aRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado con el ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarProductos() {
        return repository.findAll().stream().map(mapper::aRespuesta).toList();
    }

    @Transactional
    public ProductoResponse actualizarProducto(Long id, ProductoRequest request) {
        validarDatos(request);
        Producto producto = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con el ID: " + id));

        if (request.nombre() != null
                && repository.existsByNombreIgnoreCaseAndIdNot(request.nombre(), id)) {
            throw new RecursoDuplicadoException(
                    "Ya existe un producto registrado con el nombre: " + request.nombre());
        }

        Categoria categoria = null;
        if (request.categoriaId() != null) {
            categoria = categoriaRepository.findById(request.categoriaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Categoría no encontrada con ID: " + request.categoriaId()));
        }

        mapper.actualizarEntidad(producto, request, categoria);
        return mapper.aRespuesta(repository.save(producto));
    }

    @Transactional
    public void eliminarProducto(Long id) {
        Producto producto = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con el ID: " + id));

        if (detalleCarritoRepository.existsByProductoId(id)
                || detalleCompraRepository.existsByProductoId(id)
                || detallePedidoRepository.existsByProductoId(id)
                || ventaDetalleRepository.existsByProductoId(id)) {
            throw new ProductoEnUsoException(
                    "No se puede eliminar el producto porque ya figura en carritos, pedidos, ventas o compras.");
        }

        repository.delete(producto);
    }

    // Descuenta stock con bloqueo de fila. Se usa al reservar productos de un pedido.
    // Debe llamarse dentro de una transacción para que el bloqueo dure hasta el commit.
    @Transactional
    public Producto reducirStock(Long productoId, Integer cantidad) {
        if (productoId == null || productoId <= 0) {
            throw new IllegalArgumentException("El ID del producto debe ser mayor que cero.");
        }
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a descontar debe ser mayor que cero.");
        }

        Producto producto = bloquearProducto(productoId);
        int stockActual = producto.getStock() == null ? 0 : producto.getStock();
        if (stockActual < cantidad) {
            throw new StockInsuficienteException(
                    "Stock insuficiente para " + producto.getNombre()
                            + ". Disponible: " + stockActual + ", solicitado: " + cantidad + ".");
        }

        producto.setStock(stockActual - cantidad);
        return repository.save(producto);
    }
    
    @Transactional(readOnly = true)
    public List<ProductoResponse> consultarProductosPorCategoria(Long categoriaId) {
        return repository.findByCategoriaId(categoriaId)
                .stream().map(mapper::aRespuesta).toList();
    }
    
    // Nueva lógica: Ahora busca en el historial de abastecimiento usando el JPQL
    @Transactional(readOnly = true)
    public List<ProductoResponse> consultarProductosPorProveedor(Long proveedorId) {
        if (!proveedorRepository.existsById(proveedorId)) {
            throw new RecursoNoEncontradoException("Proveedor no encontrado con ID: " + proveedorId);
        }
        List<Producto> productos = repository.findProductosAbastecidosPorProveedor(proveedorId);
        return productos.stream().map(mapper::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoEstadisticaResponse> listarTop5ProductosMasAbastecidos() {
        List<ProductoEstadisticaProjection> filas = repository.findTop5ProductosMasAbastecidos();
        if (filas.isEmpty()) {
            throw new RecursoNoEncontradoException("No se han registrado compras a proveedores todavía.");
        }
        return filas.stream().map(mapper::aRespuestaEstadistica).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoEstadisticaResponse> listarEstadisticasPorProveedor(Long proveedorId) {
        if (!proveedorRepository.existsById(proveedorId)) {
            throw new RecursoNoEncontradoException("Proveedor no encontrado con ID: " + proveedorId);
        }
        List<ProductoEstadisticaProjection> filas = repository.findEstadisticasAbastecimientoPorProveedor(proveedorId);
        if (filas.isEmpty()) {
            throw new RecursoNoEncontradoException("El proveedor no tiene historial de abastecimiento.");
        }
        return filas.stream().map(mapper::aRespuestaEstadistica).toList();
    }

    @Transactional
    public Producto actualizarStock(Long productoId, Integer nuevoStock) {
        Producto producto = bloquearProducto(productoId);

        if (nuevoStock == null || nuevoStock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo ni nulo");
        }

        producto.setStock(nuevoStock);
        return repository.save(producto);
    }

    // Suma stock con bloqueo de fila. Se usa al registrar compras y al cancelar pedidos.
    @Transactional
    public void aumentarStock(Long productoId, Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a ingresar debe ser mayor que cero.");
        }
        Producto producto = bloquearProducto(productoId);

        int stockActual = (producto.getStock() != null) ? producto.getStock() : 0;
        producto.setStock(stockActual + cantidad);
        repository.save(producto);
    }

    // ===================== Validaciones privadas =====================

    private void validarDatos(ProductoRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del producto son obligatorios.");
        }
        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        }
        if (request.precio() == null || !Double.isFinite(request.precio()) || request.precio() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        if (request.stock() == null || request.stock() < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
    }
}