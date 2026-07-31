package ec.edu.espe.agrosmart.mapper;

import ec.edu.espe.agrosmart.domain.Producto;
import ec.edu.espe.agrosmart.entity.ProductoEntity;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ProductoMapper {

    private ProductoMapper() {
        // utilitaria: no se instancia
    }

    public static Producto toDominio(ProductoEntity entity) {
        String crudo = entity.getCorreosNotificacion();
        List<String> correos = (crudo == null || crudo.isBlank())
                ? Collections.emptyList()
                : Arrays.asList(crudo.split("\\s*,\\s*"));

        return new Producto(
                entity.getIdProducto(),
                entity.getNombreProducto(),
                entity.getCategoria(),
                entity.getPrecioUsd(),
                correos
        );
    }
}
