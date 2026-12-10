package peru.edu.uls.ucos.operacionesrest.planpago;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.cuota.CuotaMapper;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.pedido.Pedido;
import peru.edu.uls.ucos.operacionesrest.pedido.PedidoRepository;
import peru.edu.uls.ucos.operacionesrest.venta.Venta;

// El plan de pago se crea al FINALIZAR LA COMPRA (ver VentaService.finalizarCompra).
// Aquí quedan: la regla para dividir el total en cuotas, la simulación previa y las consultas.
@Service
public class PlanPagoService {

    public static final int MINIMO_CUOTAS = 1;
    public static final int MAXIMO_CUOTAS = 12;

    private final PlanPagoRepository planPagoRepository;
    private final PlanPagoMapper planPagoMapper;
    private final CuotaMapper cuotaMapper;
    private final PedidoRepository pedidoRepository;
    private final UsuarioActual usuarioActual;

    public PlanPagoService(PlanPagoRepository planPagoRepository,
                           PlanPagoMapper planPagoMapper,
                           CuotaMapper cuotaMapper,
                           PedidoRepository pedidoRepository,
                           UsuarioActual usuarioActual) {
        this.planPagoRepository = planPagoRepository;
        this.planPagoMapper = planPagoMapper;
        this.cuotaMapper = cuotaMapper;
        this.pedidoRepository = pedidoRepository;
        this.usuarioActual = usuarioActual;
    }

    // ===================== Consultas =====================

    @Transactional(readOnly = true)
    public PlanPagoResponse consultarPorId(Long id) {
        PlanPago planPago = planPagoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Plan de pago no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(planPago.getVenta().getCliente());
        return planPagoMapper.aRespuesta(planPago);
    }

    @Transactional(readOnly = true)
    public PlanPagoResponse consultarPorVenta(Long ventaId) {
        PlanPago planPago = planPagoRepository.findByVentaId(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "La venta " + ventaId + " no tiene plan de pago."));
        usuarioActual.validarDuenoOEmpleado(planPago.getVenta().getCliente());
        return planPagoMapper.aRespuesta(planPago);
    }

    // ===================== Simulación (antes de pagar) =====================

    // Muestra cómo quedarían las cuotas de un pedido sin guardar nada.
    // El frontend la usa para mostrar "3 cuotas de S/ 33.34" antes de finalizar la compra.
    @Transactional(readOnly = true)
    public SimulacionPlanResponse simular(Long pedidoId, Integer cantCuotas) {
        validarCantidadCuotas(cantCuotas);
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado con ID: " + pedidoId));
        usuarioActual.validarDuenoOEmpleado(pedido.getCliente());

        List<Double> montos = dividirEnCuotas(pedido.getTotal(), cantCuotas);
        return new SimulacionPlanResponse(
                pedido.getId(),
                pedido.getTotal(),
                cantCuotas,
                cantCuotas == 1 ? "CONTADO" : "CUOTAS",
                montos);
    }

    // ===================== Uso interno: crear el plan al finalizar la compra =====================

    // Crea el plan con sus cuotas PENDIENTES y lo asocia a la venta.
    // Se llama dentro de la transacción de VentaService.finalizarCompra.
    public PlanPago crearPlan(Venta venta, Integer cantCuotas) {
        validarCantidadCuotas(cantCuotas);

        PlanPago planPago = planPagoMapper.aEntidad(cantCuotas, venta);
        venta.agregarPlanPago(planPago);

        List<Double> montos = dividirEnCuotas(venta.getTotal(), cantCuotas);
        for (int i = 0; i < cantCuotas; i++) {
            LocalDateTime vencimiento = cantCuotas == 1
                    ? venta.getFecha()                       // contado: se paga en el momento
                    : venta.getFecha().plusMonths(i);        // cuotas: la 1.ª hoy, luego una por mes
            planPago.agregarCuota(cuotaMapper.aEntidad(i + 1, montos.get(i), vencimiento, planPago));
        }
        return planPago;
    }

    // ===================== Reglas =====================

    public static void validarCantidadCuotas(Integer cantCuotas) {
        if (cantCuotas == null || cantCuotas < MINIMO_CUOTAS || cantCuotas > MAXIMO_CUOTAS) {
            throw new IllegalArgumentException(
                    "La cantidad de cuotas debe estar entre " + MINIMO_CUOTAS + " y " + MAXIMO_CUOTAS + ".");
        }
    }

    // Reparte el total en céntimos para que la suma de cuotas sea exactamente el total.
    // Los céntimos sobrantes se suman, uno por uno, a las primeras cuotas.
    // Ejemplo: S/ 100 en 3 cuotas = 33.34 + 33.33 + 33.33
    public static List<Double> dividirEnCuotas(Double total, int cantidadCuotas) {
        if (total == null || !Double.isFinite(total) || total <= 0) {
            throw new IllegalArgumentException("El total debe ser un número mayor que cero.");
        }
        BigDecimal totalEnCentimos = BigDecimal.valueOf(total)
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2);
        BigDecimal cantidad = BigDecimal.valueOf(cantidadCuotas);
        BigDecimal centimosBase = totalEnCentimos.divideToIntegralValue(cantidad);
        int cuotasConCentimoAdicional = totalEnCentimos.remainder(cantidad).intValueExact();

        if (centimosBase.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException(
                    "El total no alcanza para generar montos positivos para todas las cuotas.");
        }

        List<Double> montos = new ArrayList<>();
        for (int i = 0; i < cantidadCuotas; i++) {
            BigDecimal montoEnCentimos = centimosBase
                    .add(i < cuotasConCentimoAdicional ? BigDecimal.ONE : BigDecimal.ZERO);
            montos.add(montoEnCentimos.movePointLeft(2).doubleValue());
        }
        return montos;
    }
}
