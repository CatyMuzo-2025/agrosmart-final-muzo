package ec.edu.espe.agrosmart.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductoFiltersTest {

    @Test
    void isValid_conPrecioPositivoYCorreos_debeSerTrue() {
        // Arrange
        Producto producto = new Producto(1L, "Rosas de exportación", "Flores",
                new BigDecimal("18.50"), List.of("ventas@agrosmart.ec"));

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertTrue(resultado);
    }

    @Test
    void isValid_conPrecioCero_debeSerFalse() {
        // Arrange
        Producto producto = new Producto(2L, "Astromelias mixtas", "Flores",
                BigDecimal.ZERO, List.of("ventas@agrosmart.ec"));

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertFalse(resultado);
    }

    @Test
    void isValid_conListaDeCorreosVacia_debeSerFalse() {
        // Arrange
        Producto producto = new Producto(3L, "Girasoles decorativos", "Flores",
                new BigDecimal("7.40"), Collections.emptyList());

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertFalse(resultado);
    }

    @Test
    void aMayusculas_debeDevolverUnaNuevaInstanciaSinMutarLaOriginal() {
        // Arrange
        Producto original = new Producto(1L, "rosas de exportación", "Flores",
                new BigDecimal("18.50"), List.of("ventas@agrosmart.ec"));

        // Act
        Producto transformado = ProductoFilters.A_MAYUSCULAS.apply(original);

        // Assert
        assertEquals("rosas de exportación", original.getNombre()); // el original no cambió
        assertEquals("ROSAS DE EXPORTACIÓN", transformado.getNombre());
    }
}
