package peru.edu.uls.ucos.operacionesrest.pago;

import org.springframework.stereotype.Component;
import peru.edu.uls.ucos.operacionesrest.cuota.Cuota;

import java.time.LocalDateTime;

@Component
public class PagoMapper {

    // El monto pagado es siempre el monto de la cuota (ya validado en PagoService).
    public Pago aEntidad(MetodoPago metodo, Cuota cuota) {
        Pago pago = new Pago();
        pago.setMetodo(metodo.name());
        pago.setMonto(cuota.getMonto());
        pago.setFechaPago(LocalDateTime.now());
        pago.setCuota(cuota);
        return pago;
    }

    public PagoResponse aRespuesta(Pago pago) {
        Cuota cuota = pago.getCuota();
        return new PagoResponse(
            pago.getId(),
            pago.getMetodo(),
            pago.getMonto(),
            pago.getFechaPago(),
            cuota == null ? null : cuota.getId(),
            cuota == null ? null : cuota.getEstado(),
            cuota == null ? null : cuota.getPlanPago().getVenta().getEstado()
        );
    }
}
