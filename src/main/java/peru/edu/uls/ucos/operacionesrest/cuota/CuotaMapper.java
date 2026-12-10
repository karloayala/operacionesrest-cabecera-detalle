package peru.edu.uls.ucos.operacionesrest.cuota;

import org.springframework.stereotype.Component;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPago;

import java.time.LocalDateTime;

@Component
public class CuotaMapper {

    // Las cuotas se generan automáticamente al crear el plan de pago y siempre nacen PENDIENTES.
    public Cuota aEntidad(int numeroCuota, double monto, LocalDateTime fechaVencimiento, PlanPago planPago) {
        Cuota cuota = new Cuota();
        cuota.setNumeroCuota(numeroCuota);
        cuota.setMonto(monto);
        cuota.setFechaVencimiento(fechaVencimiento);
        cuota.setEstado(EstadoCuota.PENDIENTE);
        cuota.setPlanPago(planPago);
        return cuota;
    }

    public CuotaResponse aRespuesta(Cuota cuota) {
        return new CuotaResponse(
                cuota.getId(),
                cuota.getNumeroCuota(),
                cuota.getMonto(),
                cuota.getFechaVencimiento(),
                cuota.getEstado(),
                cuota.getPlanPago() == null ? null : cuota.getPlanPago().getId(),
                cuota.getPago() == null ? null : cuota.getPago().getId()
        );
    }
}
