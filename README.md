# 🌾 Universidad de las Fuerzas Armadas ESPE

## Examen Final Práctico — Programación Avanzada

### Caso integrador: **AgroSmart** — Plataforma de Comercialización Agrícola

# AgroSmart — Plataforma de Comercialización Agrícola

Backend reactivo desarrollado en Spring Boot (WebFlux + Netty) con persistencia
JPA/Hibernate sobre PostgreSQL y generación de publicidad mediante LangChain4j.


## Mi semilla personal

| Parámetro | Valor |
|---|---|
| NN (2 últimos dígitos de cédula) | 37 |
| Tabla | `tbl_productos_base_37` |
| Puerto | `8137` |
| Categoría | Flores |
| Audiencia del prompt de IA | floristerías premium |

## Requisitos

- Java 21
- Maven (o el wrapper `./mvnw` incluido)
- PostgreSQL corriendo localmente en `localhost:5432`

## Puesta en marcha

1. Crea la base de datos:
   ```bash
   createdb agrosmart_db
   ```
2. Ajusta usuario/clave en `src/main/resources/application-prod.properties` si tu
   instalación local de PostgreSQL no usa `postgres`/`postgres`.
3. Ejecuta la aplicación:
   ```bash
   ./mvnw spring-boot:run
   ```
   El log debe mostrar el perfil `prod` activo y el puerto `8137`.
4. La siembra de datos (3 productos válidos + 2 inválidos, categoría Flores) se ejecuta
   sola en el primer arranque.

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/api/productos` | Lista los productos comercializables (`Flux<Producto>`) |
| `GET` | `/api/productos/{id}` | Devuelve un producto por id; `404` si no existe |
| `GET` | `/api/agrosmart/publicidad?producto=...&audiencia=...` | Genera una frase publicitaria con LangChain4j |

Ejemplos:

```bash
curl http://localhost:8137/api/productos
curl http://localhost:8137/api/productos/1
curl -i http://localhost:8137/api/productos/9999
curl "http://localhost:8137/api/agrosmart/publicidad?producto=Rosas%20de%20exportaci%C3%B3n&audiencia=floristerias%20premium"
```

## Arquitectura reactiva

`AgroSmartController` (WebFlux) → `ProductoService` (Project Reactor) →
`Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())` → `ProductoRepository`
(JPA, bloqueante) / `AgroSmartAIService` (LangChain4j, bloqueante).

JPA/Hibernate y la llamada al modelo de lenguaje son bloqueantes por naturaleza; ambas
se aíslan del event loop de Netty con `Schedulers.boundedElastic()` para no degradar el
resto de peticiones concurrentes. Detalle de cada operador reactivo usado y su
justificación en [`DECISIONES.md`](./DECISIONES.md).

## Pruebas

```bash
./mvnw test
```

Cubre: modelo inmutable y sus dos copias defensivas, lógica funcional
(`ProductoFilters`), flujo reactivo con `StepVerifier` (3 casos) e integración con IA
en camino feliz y camino de fallo. Todas las pruebas mockean sus dependencias: no
requieren PostgreSQL ni conexión a internet para pasar.

## Evidencias

Ver `docs/evidencias/`.