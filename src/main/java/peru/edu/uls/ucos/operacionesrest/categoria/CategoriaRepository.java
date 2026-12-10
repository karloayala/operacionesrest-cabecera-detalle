package peru.edu.uls.ucos.operacionesrest.categoria;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    // Valida nombre duplicado al editar, sin contar a la propia categoría.
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Categoria> findByNombreContainingIgnoreCase(String nombre);

    // Lista ordenada alfabéticamente para mostrar en tablas y selects del frontend.
    List<Categoria> findAllByOrderByNombreAsc();
}
