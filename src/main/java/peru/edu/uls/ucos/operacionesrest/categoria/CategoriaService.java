package peru.edu.uls.ucos.operacionesrest.categoria;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import peru.edu.uls.ucos.operacionesrest.excepciones.CategoriaEnUsoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoDuplicadoException;
import peru.edu.uls.ucos.operacionesrest.excepciones.RecursoNoEncontradoException;
import peru.edu.uls.ucos.operacionesrest.producto.ProductoRepository;

import java.util.List;
import java.util.stream.Collectors;

// CRUD del catálogo de categorías de productos.
@Service
public class CategoriaService {

    private final CategoriaRepository repository;
    private final CategoriaMapper mapper;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository repository,
                            CategoriaMapper mapper,
                            ProductoRepository productoRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.productoRepository = productoRepository;
    }

    // CREATE
    @Transactional
    public CategoriaResponse registrarCategoria(CategoriaRequest request) {
        validarDatos(request);
        if (repository.existsByNombreIgnoreCase(request.nombre().trim())) {
            throw new RecursoDuplicadoException("Ya existe una categoría registrada con el nombre: " + request.nombre());
        }
        Categoria categoria = mapper.aEntidad(request);
        Categoria guardada = repository.save(categoria);
        return mapper.aRespuesta(guardada);
    }

    // READ (por ID)
    @Transactional(readOnly = true)
    public CategoriaResponse consultarPorId(Long id) {
        return mapper.aRespuesta(buscarCategoria(id));
    }

    // READ (todas, en orden alfabético)
    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarTodas() {
        return repository.findAllByOrderByNombreAsc().stream()
                .map(mapper::aRespuesta)
                .collect(Collectors.toList());
    }

    // READ (búsqueda por nombre)
    @Transactional(readOnly = true)
    public List<CategoriaResponse> buscarPorNombre(String nombre) {
        List<Categoria> resultados = repository.findByNombreContainingIgnoreCase(nombre);
        if (resultados.isEmpty()) {
            throw new RecursoNoEncontradoException("No se encontraron categorías que coincidan con: " + nombre);
        }
        return resultados.stream().map(mapper::aRespuesta).collect(Collectors.toList());
    }

    // UPDATE
    @Transactional
    public CategoriaResponse actualizarCategoria(Long id, CategoriaRequest request) {
        validarDatos(request);
        Categoria categoria = buscarCategoria(id);

        if (repository.existsByNombreIgnoreCaseAndIdNot(request.nombre().trim(), id)) {
            throw new RecursoDuplicadoException("Ya existe otra categoría con el nombre: " + request.nombre());
        }

        mapper.actualizarEntidad(categoria, request);
        return mapper.aRespuesta(repository.save(categoria));
    }

    // DELETE: solo si ningún producto usa la categoría
    @Transactional
    public void eliminarCategoria(Long id) {
        Categoria categoria = buscarCategoria(id);

        long productosAsociados = productoRepository.countByCategoriaId(id);
        if (productosAsociados > 0) {
            throw new CategoriaEnUsoException("No se puede eliminar la categoría porque tiene "
                    + productosAsociados + " producto(s) asociado(s). Reasígnalos primero.");
        }

        repository.delete(categoria);
    }

    // ===================== Métodos privados =====================

    private Categoria buscarCategoria(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada con el ID: " + id));
    }

    private void validarDatos(CategoriaRequest request) {
        if (request == null || request.nombre() == null || request.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        if (request.nombre().trim().length() < 3 || request.nombre().trim().length() > 60) {
            throw new IllegalArgumentException("El nombre de la categoría debe tener entre 3 y 60 caracteres.");
        }
        if (request.descripcion() != null && request.descripcion().length() > 255) {
            throw new IllegalArgumentException("La descripción no puede superar los 255 caracteres.");
        }
    }
}
