package ec.edu.espe.agrosmart.domain;

import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;


public final class ProductoFilters {

    private ProductoFilters() {
        // utilitaria: no se instancia
    }

    public static final Predicate<Producto> IS_VALID = producto ->
            producto.getPrecioUsd() != null
                    && producto.getPrecioUsd().compareTo(BigDecimal.ZERO) > 0
                    && !producto.getCorreosNotificacion().isEmpty();

    public static final Consumer<Producto> LOG_PRODUCTO = producto ->
            System.out.println("[AgroSmart] procesado -> id=" + producto.getId()
                    + ", nombre=" + producto.getNombre());

    // A_MAYUSCULAS NO muta el Producto recibido: Producto es inmutable, así que
    // la única forma de "cambiarlo" es construir uno nuevo con el nombre en
    // mayúsculas y devolver esa nueva instancia.
    public static final Function<Producto, Producto> A_MAYUSCULAS = producto ->
            new Producto(
                    producto.getId(),
                    producto.getNombre() == null ? null : producto.getNombre().toUpperCase(),
                    producto.getCategoria(),
                    producto.getPrecioUsd(),
                    producto.getCorreosNotificacion()
            );
}
