package peru.edu.uls.ucos.operacionesrest.venta;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {
    List<Venta> findByEstado(EstadoVenta estado);

    // Todas las ventas, de la más reciente a la más antigua (para la pantalla del empleado).
    List<Venta> findAllByOrderByFechaDesc();

    // Ventas de un cliente, de la más reciente a la más antigua (para "mis compras").
    List<Venta> findByClienteIdOrderByFechaDesc(Long clienteId);

    boolean existsByClienteId(Long clienteId);

    // Bloquea la fila de la venta hasta que termine la transacción.
    // Evita que dos solicitudes creen dos planes de pago para la misma venta.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Venta v WHERE v.id = :id")
    Optional<Venta> buscarPorIdConBloqueo(@Param("id") Long id);

    // 6.  todas las ventas realizadas por un cliente utilizando su ID.
    @Query("""
        SELECT v
        FROM Venta v
        JOIN v.cliente c
        WHERE c.id = :clienteId
        """)
    List<Venta> buscarPorClienteId(@Param("clienteId") Long clienteId);

    // 7. Consulta JPQL con parámetro: Busca todas las ventas realizadas por un cliente utilizando su número de documento.
    @Query("""
        SELECT v
        FROM Venta v
        JOIN v.cliente c
        WHERE c.documento = :documento
        """)
    List<Venta> buscarPorDocumentoCliente(@Param("documento") String documento);

    // 8. Consulta JPQL con parámetro: Busca todas las ventas que contienen un producto específico en alguno de sus detalles.
    @Query("""
        SELECT DISTINCT v
        FROM Venta v
        JOIN v.detalles d
        JOIN d.producto p
        WHERE p.id = :productoId
        """)
    List<Venta> buscarPorProducto(@Param("productoId") Long productoId);

    // 9. Consulta JPQL sin parámetro: Obtiene todas las ventas junto con sus detalles y los productos asociados a cada detalle.
    @Query("""
        SELECT DISTINCT v
        FROM Venta v
        LEFT JOIN FETCH v.detalles d
        LEFT JOIN FETCH d.producto
        """)
    List<Venta> buscarTodasConDetallesYProductos();

    // 10. Consulta JPQL con parámetro: Obtiene una venta específica junto con su cliente, sus
    // detalles y los productos asociados a cada detalle (venta + cliente + detalle_venta + producto).
    @Query("""
        SELECT DISTINCT v
        FROM Venta v
        LEFT JOIN FETCH v.cliente
        LEFT JOIN FETCH v.detalles d
        LEFT JOIN FETCH d.producto
        WHERE v.id = :id
        """)
    List<Venta> buscarCompletaPorId(@Param("id") Long id);
}
