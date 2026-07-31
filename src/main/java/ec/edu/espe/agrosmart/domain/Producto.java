package ec.edu.espe.agrosmart.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Producto {

    private final Long id;
    private final String nombre;
    private final String categoria;
    private final BigDecimal precioUsd;
    private final List<String> correosNotificacion;

    public Producto(Long id, String nombre, String categoria, BigDecimal precioUsd,
                    List<String> correosNotificacion) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precioUsd = precioUsd;
        // Copia defensiva de ENTRADA: si el llamador sigue teniendo una referencia
        // a la lista original y la modifica después de construir el Producto,
        // ese cambio no debe filtrarse a mi estado interno.
        this.correosNotificacion = new ArrayList<>(correosNotificacion);
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getPrecioUsd() {
        return precioUsd;
    }

    public List<String> getCorreosNotificacion() {
        // Copia defensiva de SALIDA: devuelvo una vista de solo lectura sobre una
        // copia nueva. Así, ni siquiera quien recibe la lista puede mutar el
        // estado interno del Producto, ni yo expongo la lista original.
        return Collections.unmodifiableList(new ArrayList<>(correosNotificacion));
    }
}

