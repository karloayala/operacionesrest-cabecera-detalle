package peru.edu.uls.ucos.operacionesrest.planpago;

import org.springframework.stereotype.Component;
import peru.edu.uls.ucos.operacionesrest.cuota.CuotaMapper;
import peru.edu.uls.ucos.operacionesrest.venta.Venta;

@Component
public class PlanPagoMapper {

    private final CuotaMapper cuotaMapper;

    public PlanPagoMapper(CuotaMapper cuotaMapper) {
        this.cuotaMapper = cuotaMapper;
    }

    public PlanPago aEntidad(Integer cantCuotas, Venta venta) {
        PlanPago planPago = new PlanPago();
        planPago.setCantCuotas(cantCuotas);
        planPago.setVenta(venta);
        return planPago;
    }

    public PlanPagoResponse aRespuesta(PlanPago planPago) {
        Venta venta = planPago.getVenta();
        return new PlanPagoResponse(
                planPago.getId(),
                planPago.esAlContado() ? "CONTADO" : "CUOTAS",
                planPago.getCantCuotas(),
                venta == null ? null : venta.getId(),
                venta == null ? null : venta.getTotal(),
                venta == null ? null : venta.getEstado(),
                planPago.getCuotas().stream().map(cuotaMapper::aRespuesta).toList()
        );
    }
}
