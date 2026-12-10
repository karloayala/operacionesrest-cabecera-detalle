package peru.edu.uls.ucos.operacionesrest.carrito;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CarritoRepository extends JpaRepository<Carrito, Long> {

    // Bloquea la fila del carrito (SELECT ... FOR UPDATE) hasta que termine la transacción.
    // Evita que dos solicitudes simultáneas generen dos pedidos con el mismo carrito.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Carrito c WHERE c.id = :id")
    Optional<Carrito> buscarPorIdConBloqueo(@Param("id") Long id);

    // Devuelve solo los IDs (sin cargar la entidad). Se usa antes de bloquear el carrito:
    // si la entidad ya estuviera cargada, el bloqueo devolvería la copia en memoria
    // (posiblemente desactualizada) en lugar de la fila real.
    @Query("SELECT c.id FROM Carrito c WHERE c.cliente.id = :clienteId AND c.estado = :estado ORDER BY c.id DESC")
    List<Long> buscarIdsPorClienteYEstado(@Param("clienteId") Long clienteId, @Param("estado") EstadoCarrito estado);

    // Carrito más reciente de un cliente en el estado indicado (normalmente ACTIVO).
    Optional<Carrito> findFirstByClienteIdAndEstadoOrderByIdDesc(Long clienteId, EstadoCarrito estado);

    // Carrito más reciente de un cliente, buscado por su número de documento.
    Optional<Carrito> findFirstByClienteDocumentoAndEstadoOrderByIdDesc(String documento, EstadoCarrito estado);
}
