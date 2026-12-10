package peru.edu.uls.ucos.operacionesrest.categoria;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// CRUD de categorías. Consultar: cualquier usuario con sesión. Crear/editar/eliminar: EMPLEADO.
@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    // 1. POST: Registrar una categoría (EMPLEADO)
    // curl -X POST http://localhost:8080/api/categorias -H "Content-Type: application/json" -d "{\"nombre\":\"Laptops\",\"descripcion\":\"Equipos portátiles\"}"
    @PostMapping
    public ResponseEntity<CategoriaResponse> registrar(@RequestBody CategoriaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarCategoria(request));
    }

    // 2. GET: Obtener una categoría por su ID
    // curl -X GET http://localhost:8080/api/categorias/1
    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponse> consultarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.consultarPorId(id));
    }

    // 3. GET: Listar todas las categorías en orden alfabético
    // curl -X GET http://localhost:8080/api/categorias
    @GetMapping
    public ResponseEntity<List<CategoriaResponse>> listarTodas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    // 4. GET: Buscar categorías por nombre
    // curl -X GET "http://localhost:8080/api/categorias/buscar?nombre=lap"
    @GetMapping("/buscar")
    public ResponseEntity<List<CategoriaResponse>> buscarPorNombre(@RequestParam("nombre") String nombre) {
        return ResponseEntity.ok(service.buscarPorNombre(nombre));
    }

    // 5. PUT: Actualizar una categoría (EMPLEADO)
    // curl -X PUT http://localhost:8080/api/categorias/1 -H "Content-Type: application/json" -d "{\"nombre\":\"Laptops\",\"descripcion\":\"Portátiles y ultrabooks\"}"
    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponse> actualizar(@PathVariable Long id, @RequestBody CategoriaRequest request) {
        return ResponseEntity.ok(service.actualizarCategoria(id, request));
    }

    // 6. DELETE: Eliminar una categoría sin productos (EMPLEADO). Si tiene productos responde 409.
    // curl -X DELETE http://localhost:8080/api/categorias/1
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminarCategoria(id);
        return ResponseEntity.noContent().build();
    }
}
