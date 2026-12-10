package peru.edu.uls.ucos.operacionesrest.detallepedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {
    List<DetallePedido> findByPedidoId(Long pedidoId);

    boolean existsByProductoId(Long productoId);
}
