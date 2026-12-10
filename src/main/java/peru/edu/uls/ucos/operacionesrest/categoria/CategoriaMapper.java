package peru.edu.uls.ucos.operacionesrest.categoria;

import org.springframework.stereotype.Component;

@Component
public class CategoriaMapper {

    public Categoria aEntidad(CategoriaRequest request) {
        return new Categoria(request.nombre().trim(), limpiar(request.descripcion()));
    }

    public void actualizarEntidad(Categoria categoria, CategoriaRequest request) {
        categoria.setNombre(request.nombre().trim());
        categoria.setDescripcion(limpiar(request.descripcion()));
    }

    public CategoriaResponse aRespuesta(Categoria categoria) {
        return new CategoriaResponse(
            categoria.getId(),
            categoria.getNombre(),
            categoria.getDescripcion()
        );
    }

    private String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
