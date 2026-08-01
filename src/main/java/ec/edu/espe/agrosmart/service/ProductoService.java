package ec.edu.espe.agrosmart.service;

import ec.edu.espe.agrosmart.domain.Producto;
import ec.edu.espe.agrosmart.domain.ProductoFilters;
import ec.edu.espe.agrosmart.exception.ProductoNoEncontradoException;
import ec.edu.espe.agrosmart.mapper.ProductoMapper;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Service
public class ProductoService {

    // Producto genérico devuelto por defaultIfEmpty cuando, tras el filtro,
    // no queda ningún producto comercializable.
    private static final Producto PRODUCTO_GENERICO = new Producto(
            0L, "PRODUCTO GENÉRICO", "N/A", BigDecimal.ZERO, Collections.emptyList());

    private final ProductoRepository repository;
    private final AgroSmartAIService aiService;

    public ProductoService(ProductoRepository repository, AgroSmartAIService aiService) {
        this.repository = repository;
        this.aiService = aiService;
    }

    /**
     * Fase 4.1 — Flujo reactivo no bloqueante de productos comercializables.
     */
    public Flux<Producto> obtenerProductosComercializables() {
        // fromCallable difiere la consulta: nada se ejecuta hasta que alguien se
        // suscriba. Si usara Mono.just(repository.findAll()), findAll() se
        // ejecutaría YA, en el hilo que arma el pipeline (potencialmente el
        // event loop), antes de que exista ninguna suscripción.
        return Mono.fromCallable(repository::findAll)
                // boundedElastic: JPA/Hibernate bloquea el hilo (abre conexión JDBC,
                // espera la respuesta de PostgreSQL). Si esto corriera en el event
                // loop de Netty (pool pequeño y compartido), un solo bloqueo
                // degradaría TODAS las peticiones concurrentes de la aplicación.
                .subscribeOn(Schedulers.boundedElastic())
                // Convierte la List<ProductoEntity> materializada en un Flux
                .flatMapMany(Flux::fromIterable)
                // Entidad del ORM -> modelo de dominio inmutable
                .map(ProductoMapper::toDominio)
                // Nombre a mayúsculas sin mutar el Producto original (nueva instancia)
                .map(ProductoFilters.A_MAYUSCULAS)
                // Descarta los productos no comercializables (precio<=0 o sin correos)
                .filter(ProductoFilters.IS_VALID)
                // Efecto lateral de trazabilidad; NO transforma el elemento que pasa
                .doOnNext(ProductoFilters.LOG_PRODUCTO)
                // Si el filtro dejó el flujo vacío, emite un producto genérico en
                // lugar de un Flux vacío silencioso
                .defaultIfEmpty(PRODUCTO_GENERICO);
    }

    /**
     * Fase 4.2 — Búsqueda por id. El caso "no existe" se resuelve DENTRO del
     * flujo reactivo con switchIfEmpty, sin sacar el valor a un if imperativo
     * (eso obligaría a bloquear para poder evaluarlo).
     */
    public Mono<Producto> buscarPorId(Long id) {
        return Mono.fromCallable(() -> repository.findById(id))
                .subscribeOn(Schedulers.boundedElastic())
                // Optional vacío -> Mono vacío; Optional con valor -> Mono con valor
                .flatMap(Mono::justOrEmpty)
                .map(ProductoMapper::toDominio)
                // switchIfEmpty: si el Mono llegó vacío (id inexistente), CAMBIA a
                // otro publisher -- en este caso, uno que termina en error. A
                // diferencia de defaultIfEmpty, no emite un valor de reemplazo:
                // decide señalar un fallo.
                .switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id)));
    }

    /**
     * Fase 5.3 — Puente reactivo hacia LangChain4j. La llamada al modelo es
     * bloqueante (HTTP síncrono) y puede fallar (cuota agotada, timeout, sin
     * red), así que también se aísla en boundedElastic y se protege con
     * timeout + onErrorResume.
     */
    public Mono<String> generarPublicidad(String producto, String audiencia) {
        return Mono.fromCallable(() -> aiService.generarPublicidad(producto, audiencia))
                .subscribeOn(Schedulers.boundedElastic())
                .timeout(Duration.ofSeconds(30))
                // onErrorResume: un fallo del proveedor externo de IA no puede
                // tumbar el endpoint; se recupera con un mensaje de respaldo en
                // lugar de propagar la excepción al cliente HTTP.
                .onErrorResume(e -> Mono.just(
                        "Publicidad no disponible en este momento (" + e.getClass().getSimpleName() + ")"));
    }

    // Getter de apoyo, útil en pruebas si se necesita inspeccionar la lista genérica.
    List<String> correosGenerico() {
        return PRODUCTO_GENERICO.getCorreosNotificacion();
    }
}
