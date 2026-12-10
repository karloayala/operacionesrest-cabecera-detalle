package peru.edu.uls.ucos.operacionesrest.cuota;

// Estados posibles de una cuota.
// PENDIENTE -> aún no se registra su pago.
// PAGADA    -> ya tiene un pago registrado por el monto exacto.
public enum EstadoCuota {
    PENDIENTE,
    PAGADA
}
