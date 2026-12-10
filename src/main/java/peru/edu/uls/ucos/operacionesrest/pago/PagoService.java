package peru.edu.uls.ucos.operacionesrest.pago;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.cuota.Cuota;
import peru.edu.uls.ucos.operacionesrest.cuota.CuotaRepository;
import peru.edu.uls.ucos.operacionesrest.cuota.EstadoCuota;
import peru.edu.uls.ucos.operacionesrest.excepciones.OperacionNoPermitidaException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.planpago.PlanPago;
import peru.edu.uls.ucos.operacionesrest.venta.EstadoVenta;
import peru.edu.uls.ucos.operacionesrest.venta.Venta;

import java.util.Optional;

// Proceso de negocio 3: PAGAR LAS CUOTAS RESTANTES (la 1.ª se paga al finalizar la compra).
// Reglas: monto exacto, cuotas en orden, una cuota solo se paga una vez.
// Cuando se paga la última cuota, la venta pasa a PAGADA.
@Service
public class PagoService {

    // Tolerancia para comparar montos en soles (medio céntimo).
    private static final double TOLERANCIA_MONTO = 0.005;

    private final PagoRepository pagoRepository;
    private final PagoMapper pagoMapper;
    private final CuotaRepository cuotaRepository;
    private final UsuarioActual usuarioActual;

    public PagoService(PagoRepository pagoRepository,
                       PagoMapper pagoMapper,
                       CuotaRepository cuotaRepository,
                       UsuarioActual usuarioActual) {
        this.pagoRepository = pagoRepository;
        this.pagoMapper = pagoMapper;
        this.cuotaRepository = cuotaRepository;
        this.usuarioActual = usuarioActual;
    }

    @Transactional(readOnly = true)
    public PagoResponse consultarPorId(Long id) {
        Pago pago = pagoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pago no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(pago.getCuota().getPlanPago().getVenta().getCliente());
        return pagoMapper.aRespuesta(pago);
    }

    // Registra el pago de una cuota. La cuota se bloquea (SELECT ... FOR UPDATE) para que
    // dos pagos simultáneos de la misma cuota no puedan pasar: el segundo recibe HTTP 409.
    @Transactional
    public PagoResponse registrarPago(PagoRequest request) {
        MetodoPago metodo = validarDatos(request);

        Cuota cuota = cuotaRepository.buscarPorIdConBloqueo(request.cuotaId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Cuota no encontrada con ID: " + request.cuotaId()));
        PlanPago planPago = cuota.getPlanPago();
        Venta venta = planPago.getVenta();
        usuarioActual.validarDuenoOEmpleado(venta.getCliente());

        // 1. La cuota no debe estar pagada.
        if (cuota.estaPagada() || pagoRepository.existsByCuotaId(cuota.getId())) {
            throw new RecursoDuplicadoException("La cuota " + cuota.getNumeroCuota() + " ya fue pagada.");
        }

        // 2. La venta debe estar en proceso de pago.
        if (venta.getEstado() != EstadoVenta.EN_PAGO) {
            throw new OperacionNoPermitidaException(
                    "La venta no admite pagos en su estado actual: " + venta.getEstado());
        }

        // 3. Las cuotas se pagan en orden: no puede quedar una anterior pendiente.
        Optional<Cuota> anteriorPendiente = planPago.getCuotas().stream()
                .filter(otra -> otra.getNumeroCuota() < cuota.getNumeroCuota())
                .filter(otra -> !otra.estaPagada())
                .findFirst();
        if (anteriorPendiente.isPresent()) {
            throw new OperacionNoPermitidaException(
                    "Primero debes pagar la cuota " + anteriorPendiente.get().getNumeroCuota() + ".");
        }

        // 4. El monto debe ser exactamente el de la cuota.
        if (Math.abs(request.monto() - cuota.getMonto()) > TOLERANCIA_MONTO) {
            throw new IllegalArgumentException(String.format(
                    "El monto debe ser exactamente S/ %.2f (monto de la cuota %d).",
                    cuota.getMonto(), cuota.getNumeroCuota()));
        }

        // 5. Se registra el pago y se actualizan los estados.
        return pagoMapper.aRespuesta(pagarCuota(cuota, metodo));
    }

    // Registra el pago de una cuota y actualiza los estados:
    // la cuota pasa a PAGADA y, si era la última, la venta pasa a PAGADA.
    // También se usa al finalizar la compra para pagar la 1.ª cuota (ver VentaService).
    public Pago pagarCuota(Cuota cuota, MetodoPago metodo) {
        Pago pago = pagoMapper.aEntidad(metodo, cuota);
        cuota.setPago(pago);
        cuota.setEstado(EstadoCuota.PAGADA);
        Pago pagoGuardado = pagoRepository.save(pago);

        if (cuota.getPlanPago().todasLasCuotasPagadas()) {
            cuota.getPlanPago().getVenta().setEstado(EstadoVenta.PAGADA);
        }
        return pagoGuardado;
    }

    // ===================== Validaciones privadas =====================

    private MetodoPago validarDatos(PagoRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Los datos del pago son obligatorios.");
        }
        if (request.cuotaId() == null || request.cuotaId() <= 0) {
            throw new IllegalArgumentException("El ID de la cuota debe ser mayor que cero.");
        }
        if (request.monto() == null || !Double.isFinite(request.monto()) || request.monto() <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser un número mayor que cero.");
        }
        return MetodoPago.desde(request.metodo());
    }
}
