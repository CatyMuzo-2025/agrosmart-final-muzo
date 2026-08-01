package ec.edu.espe.agrosmart.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductoTest {

    @Test
    void getters_conValoresDelConstructor_debenDevolverEsosMismosValores() {
        // Arrange
        List<String> correos = new ArrayList<>();
        correos.add("ventas@agrosmart.ec");
        Producto producto = new Producto(1L, "Rosas de exportación", "Flores",
                new BigDecimal("18.50"), correos);

        // Act & Assert
        assertEquals(1L, producto.getId());
        assertEquals("Rosas de exportación", producto.getNombre());
        assertEquals("Flores", producto.getCategoria());
        assertEquals(new BigDecimal("18.50"), producto.getPrecioUsd());
        assertEquals(1, producto.getCorreosNotificacion().size());
    }

    @Test
    void constructor_alMutarLaListaOriginalDespuesDeConstruir_noDebeAfectarAlProducto() {
        // Arrange
        List<String> correos = new ArrayList<>();
        correos.add("ventas@agrosmart.ec");
        Producto producto = new Producto(1L, "Rosas de exportación", "Flores",
                new BigDecimal("18.50"), correos);

        // Act: muto la lista original después de construir el Producto
        correos.add("intruso@mail.com");

        // Assert: el estado interno del Producto no debe verse afectado
        assertEquals(1, producto.getCorreosNotificacion().size());
    }

    @Test
    void getCorreosNotificacion_debeDevolverUnaCopiaDeSoloLectura() {
        // Arrange
        List<String> correos = new ArrayList<>();
        correos.add("ventas@agrosmart.ec");
        Producto producto = new Producto(1L, "Rosas de exportación", "Flores",
                new BigDecimal("18.50"), correos);

        // Act
        List<String> vistaExterna = producto.getCorreosNotificacion();

        // Assert: no es la misma referencia que la lista original
        assertNotSame(correos, vistaExterna);
        // y tampoco se puede modificar desde fuera
        assertThrows(UnsupportedOperationException.class, () -> vistaExterna.add("otro@mail.com"));
    }
}
