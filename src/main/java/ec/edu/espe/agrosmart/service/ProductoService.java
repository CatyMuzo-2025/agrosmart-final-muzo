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
import java.util.Collections;
import java.util.List;

@Service
public class ProductoService {

    // Producto genérico devuelto por defaultIfEmpty cuando, tras el filtro,
    // no queda ningún producto comercializable.
    private static final Producto PRODUCTO_GENERICO = new Producto(
            0L, "PRODUCTO GENÉRICO", "N/A", BigDecimal.ZERO, Collections.emptyList());

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
          }

    /**
     * Fase 4.1 : Flujo reactivo no bloqueante de productos comercializables.
     */
    public Flux<Producto> obtenerProductosComercializables() {

        return Mono.fromCallable(repository::findAll)

                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .map(ProductoMapper::toDominio)
                .map(ProductoFilters.A_MAYUSCULAS)
                .filter(ProductoFilters.IS_VALID)
                .doOnNext(ProductoFilters.LOG_PRODUCTO)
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
                .flatMap(Mono::justOrEmpty)
                .map(ProductoMapper::toDominio)
                .switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id)));
    }


}
