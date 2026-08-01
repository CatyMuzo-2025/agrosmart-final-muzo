package ec.edu.espe.agrosmart.service;

import ec.edu.espe.agrosmart.entity.ProductoEntity;
import ec.edu.espe.agrosmart.exception.ProductoNoEncontradoException;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;

class ProductoServiceTest {

    private List<ProductoEntity> datosDePrueba() {
        // 3 válidos + 2 inválidos, igual reparto que la siembra real (de la fase 2.3)
        return List.of(
                new ProductoEntity("Rosas de exportación", new BigDecimal("18.50"), 500,
                        "Flores", "ventas@agrosmart.ec"),
                new ProductoEntity("Claveles premium", new BigDecimal("12.90"), 300,
                        "Flores", "ventas@agrosmart.ec"),
                new ProductoEntity("Gypsophila (velo de novia)", new BigDecimal("9.75"), 200,
                        "Flores", "pedidos@agrosmart.ec"),
                new ProductoEntity("Astromelias mixtas", BigDecimal.ZERO, 150,
                        "Flores", "ventas@agrosmart.ec"),          // inválido: precio 0
                new ProductoEntity("Girasoles decorativos", new BigDecimal("7.40"), 100,
                        "Flores", "")                               // inválido: sin correos
        );
    }

    @Test
    void obtenerProductosComercializables_conTresValidosYDosInvalidos_debeEmitirSoloLosValidos() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        Mockito.when(repo.findAll()).thenReturn(datosDePrueba());
        ProductoService service = new ProductoService(repo, null);

        // Act
        Flux<ec.edu.espe.agrosmart.domain.Producto> flujo = service.obtenerProductosComercializables();

        // Assert
        StepVerifier.create(flujo)
                .expectNextCount(3)
                .verifyComplete();
    }

    @Test
    void obtenerProductosComercializables_conTodosLosProductosInvalidos_debeEmitirSoloElGenerico() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        Mockito.when(repo.findAll()).thenReturn(List.of(
                new ProductoEntity("Astromelias mixtas", BigDecimal.ZERO, 150, "Flores", "ventas@agrosmart.ec"),
                new ProductoEntity("Girasoles decorativos", new BigDecimal("7.40"), 100, "Flores", "")
        ));
        ProductoService service = new ProductoService(repo, null);

        // Act
        Flux<ec.edu.espe.agrosmart.domain.Producto> flujo = service.obtenerProductosComercializables();

        // Assert: el filtro deja el flujo vacío, así que defaultIfEmpty emite
        // exactamente UNA entrada: el producto genérico.
        StepVerifier.create(flujo)
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void buscarPorId_conIdInexistente_debeTerminarEnError() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        Mockito.when(repo.findById(anyLong())).thenReturn(Optional.empty());
        ProductoService service = new ProductoService(repo, null);

        // Act & Assert
        StepVerifier.create(service.buscarPorId(9999L))
                .expectError(ProductoNoEncontradoException.class)
                .verify();
    }
}
