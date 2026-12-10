package peru.edu.uls.ucos.operacionesrest.pedido;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByEstado(EstadoPedido estado);
    List<Pedido> findByClienteId(Long clienteId);
    List<Pedido> findByClienteIdOrderByFechaDesc(Long clienteId);
    boolean existsByClienteId(Long clienteId);

    // Bloquea la fila del pedido (SELECT ... FOR UPDATE) hasta que termine la transacción.
    // Evita que el mismo pedido se pague dos veces (doble clic) o se pague y cancele a la vez.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> buscarPorIdConBloqueo(@Param("id") Long id);

    // 1. JPQL con parámetro: Busca todos los pedidos asociados a un cliente a partir de su número de documento.
    @Query("""
        SELECT p
        FROM Pedido p
        JOIN p.cliente c
        WHERE c.documento = :documento
        """)
    List<Pedido> buscarPorDocumentoCliente(@Param("documento") String documento);

    // 2. JPQL con parámetro: Busca un pedido específico por su ID y devuelve el pedido junto con la información
    @Query("""
        SELECT DISTINCT p
        FROM Pedido p
        LEFT JOIN FETCH p.cliente
        LEFT JOIN FETCH p.detalles d
        LEFT JOIN FETCH d.producto
        WHERE p.id = :id
        """)
    Optional<Pedido> buscarCompletoPorId(@Param("id") Long id);

    // 3. JPQL sin parámetro: Obtiene todos los pedidos junto con sus detalles y los productos asociados a cada detalle.
    @Query("""
        SELECT DISTINCT p
        FROM Pedido p
        LEFT JOIN FETCH p.detalles d
        LEFT JOIN FETCH d.producto
        """)
    List<Pedido> buscarTodosConDetallesYProductos();
}
