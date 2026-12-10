package peru.edu.uls.ucos.operacionesrest.planpago;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlanPagoRepository extends JpaRepository<PlanPago, Long> {

    boolean existsByVentaId(Long ventaId);

    Optional<PlanPago> findByVentaId(Long ventaId);
}
