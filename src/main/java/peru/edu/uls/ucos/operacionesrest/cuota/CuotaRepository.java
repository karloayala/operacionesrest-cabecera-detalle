package peru.edu.uls.ucos.operacionesrest.cuota;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CuotaRepository extends JpaRepository<Cuota, Long> {

    // Bloquea la fila de la cuota (SELECT ... FOR UPDATE) hasta que termine la transacción.
    // Si dos personas pagan la misma cuota a la vez, la segunda la verá PAGADA y recibirá HTTP 409.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cuota c WHERE c.id = :id")
    Optional<Cuota> buscarPorIdConBloqueo(@Param("id") Long id);
}
