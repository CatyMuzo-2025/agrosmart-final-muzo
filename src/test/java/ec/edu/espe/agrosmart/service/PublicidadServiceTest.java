package ec.edu.espe.agrosmart.service;

import ec.edu.espe.agrosmart.service.AgroSmartAIService;
import ec.edu.espe.agrosmart.service.ProductoService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;

class PublicidadServiceTest {

    @Test
    void generarPublicidad_conRespuestaDelModelo_debeEmitirElTextoTalCual() {
        // Arrange
        AgroSmartAIService ia = Mockito.mock(AgroSmartAIService.class);
        Mockito.when(ia.generarPublicidad(any(), any()))
                .thenReturn("Rosas de exportación, frescura que enamora a tu floristería.");
        ProductoService service = new ProductoService(null, ia);

        // Act & Assert
        StepVerifier.create(service.generarPublicidad("Rosas de exportación", "floristerías premium"))
                .expectNextMatches(texto -> texto.contains("Rosas"))
                .verifyComplete();
    }

    @Test
    void generarPublicidad_cuandoElProveedorFalla_debeEmitirMensajeDeRespaldo() {
        // Arrange
        AgroSmartAIService ia = Mockito.mock(AgroSmartAIService.class);
        Mockito.when(ia.generarPublicidad(any(), any()))
                .thenThrow(new RuntimeException("429 Too Many Requests"));
        ProductoService service = new ProductoService(null, ia);

        // Act & Assert — onErrorResume debe absorber el error y emitir el
        // mensaje de respaldo, SIN propagar la excepción al suscriptor.
        StepVerifier.create(service.generarPublicidad("Rosas de exportación", "floristerías premium"))
                .expectNextMatches(texto -> texto.contains("no disponible"))
                .verifyComplete();
    }
}
