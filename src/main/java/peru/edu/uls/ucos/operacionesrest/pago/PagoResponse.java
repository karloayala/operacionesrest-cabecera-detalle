package peru.edu.uls.ucos.operacionesrest.pago;

import peru.edu.uls.ucos.operacionesrest.cuota.EstadoCuota;
import peru.edu.uls.ucos.operacionesrest.venta.EstadoVenta;

import java.time.LocalDateTime;

// Incluye el estado de la cuota y de la venta para que el frontend
// sepa si la venta quedó PAGADA sin hacer otra consulta.
public record PagoResponse(
    Long id,
    String metodo,
    Double monto,
    LocalDateTime fechaPago,
    Long cuotaId,
    EstadoCuota estadoCuota,
    EstadoVenta estadoVenta
) {}
