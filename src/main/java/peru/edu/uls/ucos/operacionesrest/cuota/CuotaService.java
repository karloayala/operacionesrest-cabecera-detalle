package peru.edu.uls.ucos.operacionesrest.cuota;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;

// Consultas de cuotas. Las cuotas no se registran a mano:
// se generan al crear el plan de pago (PlanPagoService) y se pagan con PagoService.
@Service
public class CuotaService {

    private final CuotaRepository cuotaRepository;
    private final CuotaMapper cuotaMapper;
    private final UsuarioActual usuarioActual;

    public CuotaService(CuotaRepository cuotaRepository,
                        CuotaMapper cuotaMapper,
                        UsuarioActual usuarioActual) {
        this.cuotaRepository = cuotaRepository;
        this.cuotaMapper = cuotaMapper;
        this.usuarioActual = usuarioActual;
    }

    @Transactional(readOnly = true)
    public CuotaResponse consultarPorId(Long id) {
        Cuota cuota = cuotaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Cuota no encontrada con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(cuota.getPlanPago().getVenta().getCliente());
        return cuotaMapper.aRespuesta(cuota);
    }
}
