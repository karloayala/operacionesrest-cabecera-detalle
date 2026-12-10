package peru.edu.uls.ucos.operacionesrest.ventadetalle;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import peru.edu.uls.ucos.operacionesrest.auth.UsuarioActual;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;

// Consultas de las líneas de una venta.
// El stock ya no se descuenta aquí: se reserva al generar el pedido (ver PedidoService).
@Service
public class VentaDetalleService {

    private final VentaDetalleRepository repository;
    private final VentaDetalleMapper mapper;
    private final UsuarioActual usuarioActual;

    public VentaDetalleService(VentaDetalleRepository repository,
                               VentaDetalleMapper mapper,
                               UsuarioActual usuarioActual) {
        this.repository = repository;
        this.mapper = mapper;
        this.usuarioActual = usuarioActual;
    }

    @Transactional(readOnly = true)
    public VentaDetalleResponse consultarPorId(Long id) {
        VentaDetalle detalle = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Detalle de venta no encontrado con el ID: " + id));
        usuarioActual.validarDuenoOEmpleado(detalle.getVenta().getCliente());
        return mapper.aRespuesta(detalle);
    }
}
