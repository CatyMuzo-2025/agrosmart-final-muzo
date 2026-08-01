# 🧭 DECISIONES.md — Bitácora de diseño

> **Instrucciones.** Completa **una entrada por fase**, en **primera persona** y
> **refiriéndote a tu propio código**: nombres reales de tus clases, tu tabla, tus
> líneas, tu salida real de terminal.
>
> ❌ **No puntúa** una justificación genérica que podría pegarse en cualquier proyecto
> (ej.: *"usé boundedElastic porque es una buena práctica para operaciones bloqueantes"*).
> ✅ **Sí puntúa** una justificación anclada a tu código (ej.: *"en `ProductoService`
> línea 34 envolví `productoRepository.findAll()` porque Hibernate abre la conexión
> JDBC en el hilo llamante; al probarlo sin `subscribeOn` vi en el log el hilo
> `reactor-http-nio-2`, que es el event loop de Netty"*).
>
> Estas mismas preguntas se te harán en la **defensa oral**.

---

## Datos

- **Nombre:**Caterine Rocio Muzo Samueza
- **Cédula:**1720199437
- **NN (dos últimos dígitos):**37
- **Categoría asignada (según el último dígito):** Flores (ultimo digito 7)

---

## Fase 1 — Configuración y perfiles

**1.1** ¿Qué archivo activa el perfil `prod` y qué línea exacta lo hace?

>En src/main/resources/application.properties, la línea spring.profiles.active=prod activa el perfil prod, que carga application-prod.properties con mi puerto (8137), la conexión a PostgreSQL y la configuración de LangChain4j.

**1.2** Pega la línea del log de arranque donde se ve tu puerto y el perfil activo.

2026-07-31T13:02:56.249-05:00  INFO 4840 --- [agrosmart] [           main] e.e.espe.agrosmart.AgrosmartApplication  : The following 1 profile is active: "prod"
![Arranque con perfil prod](docs/evidencias/fase1_arranque-prod.png)

2026-07-31T13:03:00.780-05:00  INFO 4840 --- [agrosmart] [           main] o.s.b.web.embedded.netty.NettyWebServer  : Netty started on port 8137 (http)
![Arranque con puerto 8137](docs/evidencias/fase1_arranque-prod2.png)
**1.3** ¿Qué habría pasado si dejabas `ddl-auto=create-drop` en lugar de `update`?
Responde pensando en tus datos sembrados.

>Con create-drop, Hibernate borraría la tabla tbl_productos_base_37 al apagar la aplicación y la recrearía vacía en cada arranque, así que mi DataSeeder volvería a insertar los 5 productos cada vez (nunca entraría al if (repository.count() == 0) con datos previos, porque no existe o nunca hay datos previos). Con update, la tabla persiste entre reinicios y la siembra idempotente evita duplicados.

**1.4** ¿Levantaste PostgreSQL con `compose.yaml` (Opción A) o con una instalación local
(Opción B)? ¿Qué ventaja tiene la que elegiste?

>Utilice la Opción B (PostgreSQL instalado localmente en mi laptop), porque ya lo tenía instalado y no dependo de que Docker Desktop esté corriendo. La contrapartida es que declaro manualmente spring.datasource.url/username/password en application-prod.properties en lugar de que Docker Compose Support las inyecte solo.

---

## Fase 2 — Persistencia con JPA/Hibernate

**2.1** ¿Cuál es el nombre exacto de tu tabla y de dónde salió ese nombre?

>Mi tabla se nombra así: tbl_productos_base_37. Sale de tbl_productos_base_ + los dos últimos dígitos de mi cédula (NN = 37), tal como está mapeado en @Table(name = "tbl_productos_base_37") en ProductoEntity.

**2.2** Pega la salida de `psql -d agrosmart_db -c "\d tbl_productos_base_NN"` y
señala dónde se ve la restricción `unique` y el `length` de 120.

![Estructura de tabla-UNIQUE CONSTRAINT](docs/evidencias/fase2-estructura-tabla.png)
![Inserción de datos](docs/evidencias/fase2-datos-sembrados.png)



**2.3** ¿Por qué usaste `BigDecimal` y no `double` para `precio_usd`? Relaciónalo con el
tipo que generó Hibernate en PostgreSQL.

>Porque double usa representación binaria de punto flotante y puede introducir errores de redondeo en cálculos monetarios. BigDecimal con precision=10, scale=2 en @Column representa el valor de forma exacta y Hibernate lo mapea a numeric(10,2) en PostgreSQL, el tipo correcto para dinero.

**2.4** ¿Cómo hiciste idempotente tu siembra y qué pasaría en el segundo arranque si no
lo fuera? (piensa en la restricción `unique` de `nombre_producto`)

>En DataSeeder.run, envuelvo todos los repository.save() en if (repository.count() == 0) {  }. Si no fuera idempotente, en el segundo arranque intentaría volver a insertar "Rosas de exportación", "Claveles premium", etc., y chocaría con la restricción unique de nombre_producto, lanzando duplicate key value violates unique constraint.

---

## Fase 3 — Modelo inmutable y lógica funcional

**3.1** ¿Por qué tienes **dos** clases (`ProductoEntity` y `Producto`) en lugar de una?
¿Qué te impide hacer inmutable directamente la entidad de Hibernate?

>Hibernate necesita materializar objetos por reflexión: exige un constructor vacío y, para actualizar los campos de una fila ya cargada, setters (o acceso directo a campos). Eso es intrínsecamente mutable. Producto es mi modelo de dominio, sin esas ataduras del ORM, así que sí puede ser 100% inmutable (final, sin setters, con copias defensivas). Separarlas evita que la necesidad técnica de Hibernate contamine las garantías de mi dominio.

**3.2** Escribe el código exacto de **tus dos** copias defensivas e indica en qué línea
está cada una.

// Copia defensiva de ENTRADA — constructor de Producto.java
this.correosNotificacion = new ArrayList<>(correosNotificacion);
![Copia defensiva de entrada](docs/evidencias/fase3_copiadefensiva_entrada.png)
// Copia defensiva de SALIDA — getCorreosNotificacion() de Producto.java
return Collections.unmodifiableList(new ArrayList<>(correosNotificacion));
![Copia defensiva de salida](docs/evidencias/fase3_copiadefensiva_salida.png)


**3.3** ¿Por qué la copia defensiva **solo en el getter** no sería suficiente? Describe
el ataque concreto que quedaría abierto sobre **tu** clase.

>Si el constructor directamente guarda la referencia que recibe (sin copiarla), quien me pasó la lista original seguiría teniendo esa misma referencia y podría modificarla después de crear el Producto (correos.add("intruso@mail.com")), alterando el estado interno del objeto sin pasar nunca por ningún setter. Mi prueba constructor_alMutarLaListaOriginalDespuesDeConstruir_noDebeAfectarAlProducto  comprueba que ese ataque no funciona.

**3.4** ¿Cómo implementaste `A_MAYUSCULAS` para no mutar el `Producto` recibido?

```
public static final Function<Producto, Producto> A_MAYUSCULAS = producto ->
        new Producto(
                producto.getId(),
                producto.getNombre() == null ? null : producto.getNombre().toUpperCase(),
                producto.getCategoria(),
                producto.getPrecioUsd(),
                producto.getCorreosNotificacion()
        );

```
>Como Producto es inmutable, "cambiarlo" es imposible, por eso la función no modifica nada, construye un Producto nuevo con el nombre en mayúsculas y lo devuelve. Esa es la base de la programación funcional: transformar, no mutar.
---

## Fase 4 — Servicio reactivo y aislamiento del bloqueo

**4.1** Pega tu método `obtenerProductosComercializables()` completo.

```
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

```

**4.2** ¿Qué pasa **exactamente** si eliminas
`.subscribeOn(Schedulers.boundedElastic())` de ese método? Si lo probaste, indica qué
hilo aparecía en el log antes y después.

>Sin subscribeOn(boundedElastic), repository.findAll() se ejecuta en el hilo que arma la suscripción, que en un endpoint WebFlux es uno de los pocos hilos reactor-http-nio-N del event loop de Netty. Como findAll() bloquea (JDBC abre conexión y espera a PostgreSQL), ese hilo del event loop queda ocupado y no puede atender ninguna otra petición mientras dura la consulta.

**4.3** ¿Por qué `Mono.fromCallable(...)` y no `Mono.just(repository.findAll())`?
(pista: cuándo se ejecuta cada uno)

>Mono.just(x) evalúa x de forma inmediata, en el momento en que se construye la cadena, es decir, repository.findAll() se ejecutaría ya, antes de suscribirse y antes de que subscribeOn tenga oportunidad de mover la ejecución a otro hilo. Mono.fromCallable(...) difiere la llamada: el Callable solo se invoca cuando alguien se suscribe, momento en el que subscribeOn(boundedElastic()) ya está en efecto y la llamada bloqueante corre en el hilo correcto.

**4.4** En **tu** código, ¿dónde usaste `defaultIfEmpty` y dónde `switchIfEmpty`, y por
qué no son intercambiables en esos dos lugares?

>Use defaultIfEmpty(PRODUCTO_GENERICO) en obtenerProductosComercializables(): si tras el filter no queda ningún producto válido, el flujo emite un producto genérico como valor de reemplazo y continúa normalmente (no es un error, simplemente no hay comercializables). Use switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id))) en buscarPorId(id): aquí un resultado vacío sí es un error de negocio (el id no existe), así que en vez de un valor de reemplazo cambio a un publisher que termina en error. El defaultIfEmpty solo puede emitir un valor fijo, no puede señalar un error, por eso no sirve para el caso de buscarPorId.

**4.5** ¿Por qué `doOnNext` no sirve para transformar el elemento, si aparentemente
"recibe" el producto?

>doOnNext es un side-effect hook (efecto lateral): recibe cada elemento para que yo mire (en mi caso, ProductoFilters.LOG_PRODUCTO imprime id y nombre), pero su firma es Consumer<T>, que no devuelve nada. El elemento que sigue fluyendo por la cadena es exactamente el mismo objeto que entró; doOnNext no puede sustituirlo por otro. Para transformar necesito map, cuya firma es Function<T,R> y sí devuelve el nuevo valor que continúa el flujo.

---

## Fase 5 — Módulo de IA con LangChain4j

**5.1** Pega tu interfaz `AgroSmartAIService` completa.

```java
@AiService
public interface AgroSmartAIService {

    @UserMessage("""
            Redacta una frase publicitaria de máximo 100 caracteres que invite \
            a regalar {{producto}} y convertir el momento en un recuerdo inolvidable, \
            dirigido a {{audiencia}}.""")
    String generarPublicidad(@V("producto") String producto,
                             @V("audiencia") String audiencia);
}

```

**5.2** ¿Qué hace `@V("producto")` y qué pasaría si lo quitaras dejando solo el
parámetro?

>@V("producto") liga el parámetro Java producto con la variable {{producto}} que aparece dentro de la plantilla de @UserMessage. LangChain4j usa esa anotación para saber qué valor sustituir en cada {{...}} del prompt. Si la quitara, el framework no tendría forma de mapear el parámetro posicional al nombre de variable dentro del texto y la generación fallaría o dejaría el placeholder sin resolver.

**5.3** ¿En qué archivo y con qué líneas configuraste el modelo? ¿Por qué **no** hizo
falta declarar un `@Bean`?

>En src/main/resources/application-prod.properties: langchain4j.open-ai.chat-model.api-key=demo, langchain4j.open-ai.chat-model.model-name=gpt-4o-mini y langchain4j.open-ai.chat-model.timeout=30s. No hizo falta un @Bean porque el starter langchain4j-open-ai-spring-boot-starter trae autoconfiguración de Spring Boot que lee esas propiedades y construye el ChatModel (y el proxy de AgroSmartAIService) automáticamente al arrancar el contexto.

**5.4** ¿Por qué la llamada a la IA también necesita `boundedElastic`, si no es una
consulta a base de datos?

>Porque aiService.generarPublicidad(...) hace, por debajo, una llamada HTTP síncrona al proveedor del modelo de lenguaje: el hilo que la invoca queda bloqueado esperando la respuesta de la red, exactamente el mismo problema que con JDBC. Cualquier llamada bloqueante, sea a una base de datos o a una API HTTP síncrona, tiene que aislarse de event loop de Netty con subscribeOn(Schedulers.boundedElastic()).

**5.5** Si tu proveedor devolvió un error durante el examen, pega el mensaje real y la
respuesta que produjo tu `onErrorResume`.

>En mi ejecución,el proveedor respondió correctamente sin errores, no se activó onErrorResume. La llamada a /api/agrosmart/publicidad?producto=Rosas de exportación&audiencia=floristerias premium devolvió el anuncio generado por el modelo (ver captura en docs/evidencias/fase6_curls.png). Si el proveedor hubiera fallado (por ejemplo, timeout o 429 por la api-key demo compartida entre estudiantes), mi onErrorResume habría devuelto: "Publicidad no disponible en este momento (NombreDeLaExcepcion)", evitando que el endpoint propague el error al cliente.

---

## Fase 6 — API reactiva con WebFlux

**6.1** Pega la salida real de tus cuatro `curl`.


![Evidencia de la terminal curl](docs/evidencias/fase6_curls.png)


**6.2** ¿Cómo lograste que el id inexistente responda **404** y no 500?

>ProductoNoEncontradoException está anotada con @ResponseStatus(HttpStatus.NOT_FOUND). Cuando buscarPorId termina en error con esa excepción (vía switchIfEmpty), WebFlux la detecta y traduce automáticamente la respuesta a HTTP 404, sin que yo tenga que capturarla manualmente en el controlador.

**6.3** ¿Qué pasaría si tu controlador devolviera `List<Producto>` en lugar de
`Flux<Producto>`? ¿Seguiría compilando? ¿Seguiría siendo no bloqueante?

>Compilaría (siempre que en algún punto convirtiera el Flux a List, por ejemplo con .collectList().block()), pero ese block() es exactamente lo que el examen prohíbe: obligaría a esperar a que todo el flujo termine antes de poder armar la respuesta, bloqueando el hilo del event loop hasta tener la lista completa. Dejaría de ser no bloqueante y perdería la ventaja de WebFlux/Netty.

---

## Fase 7 — Pruebas unitarias

**7.1** Pega la salida real de tus pruebas (`./mvnw test` o `./gradlew test`).

![Evidencia de Test](docs/evidencias/fase7_test%20(pruebas_unitarias).png)



**7.2** ¿Cuántos productos espera tu `expectNextCount(...)` y por qué ese número
concreto? Relaciónalo con tu semilla.

>Espero expectNextCount(3). La siembra ( de la fase 2.3) es fija para todos (nuestro NRC): 3 productos válidos y 2 inválidos, sin importar la categoría de cada quien. Como IS_VALID descarta los 2 inválidos, el flujo final siempre emite 3 elementos.

**7.3** ¿Por qué mockeaste `ProductoRepository` en lugar de dejar que la prueba consulte
PostgreSQL?

>Para que la prueba sea rápida, determinista y no dependa de que PostgreSQL esté corriendo ni de que la tabla tbl_productos_base_37 tenga exactamente esos datos. Con Mockito.mock(ProductoRepository.class) controlo exactamente qué devuelve findAll()/findById(), aislando la prueba de la infraestructura externa.

**7.4** ¿Qué demuestra `assertNotSame` que `assertEquals` **no** demuestra en tu prueba
de copia defensiva?

>assertEquals solo compara contenido (¿tienen los mismos elementos?), así que pasaría igual aunque getCorreosNotificacion() devolviera la referencia original. assertNotSame compara identidad de objeto (¿son la misma referencia en memoria?): demuestra que el getter realmente devolvió una copia nueva y no la lista interna, que es justo la garantía que quiero probar.

**7.5** ¿Por qué una prueba de un `Flux` que no llama a `verifyComplete()` (o a
`verify()`) no está probando nada?

>Un Flux/Mono es lazy entonces no ejecuta nada hasta que alguien se suscribe. StepVerifier.create(flujo) arma las expectativas pero no dispara la suscripción por sí solo, verifyComplete()/verify() es lo que efectivamente se suscribe y bloquea el hilo de la prueba hasta comprobar que todas las señales esperadas ocurrieron. Sin esa llamada final, el flujo nunca se ejecuta y la prueba pasa sin haber comprobado nada real.

---

## Fase 8 — Integración y cierre

**8.1** Pega tu `git log --oneline --graph --all`.

```
PS C:\Users\PC-CATY\Documents\ESPE\6_7 SEMESTRE_2026\PROGRAMACION_AVANZADA\agrosmart-final-muzo> git log --oneline --graph --all
* e118267 (HEAD -> feature/pruebas, origin/feature/pruebas) test: agrega pruebas del modelo, logica funcional, flujo reactivo e ia
* d0648a3 (origin/feature/api-reactiva, feature/api-reactiva) feat: expone endpoints reactivos y de publicidad; fix: corrige placeholders del prompt de IA
* a159a0a (origin/feature/ia-langchain4j, feature/ia-langchain4j) feat: integra langchain4j para publicidad de productos
* 29eb0c1 (origin/feature/servicio-reactivo, feature/servicio-reactivo) feat: implementa servicio reactivo con boundedElastic y operadores
* 02560e9 (origin/feature/modelo-inmutable, feature/modelo-inmutable) feat: agrega modelo inmutable de producto y logica funcional
* 8a020b4 (origin/feature/persistencia-jpa, feature/persistencia-jpa) feat: agrega entidad jpa de productos y siembra de datos
| * 3204d4d (origin/main, origin/HEAD, main) revert: configura perfil prod con postgresql y puerto propio, evidencia de arranque
|/  
* baecef9 (origin/feature/config-perfiles, feature/config-perfiles) chore: configura perfil prod con postgresql y puerto propio, evidencia de arranque
* 449af4c chore: inicializa proyecto agrosmart con webflux, jpa y langchain4j
* 92d2d16 chore:regitra identidad del examen
:...skipping...
* e118267 (HEAD -> feature/pruebas, origin/feature/pruebas) test: agrega pruebas del modelo, logica funcional, flujo reactivo e ia
* d0648a3 (origin/feature/api-reactiva, feature/api-reactiva) feat: expone endpoints reactivos y de publicidad; fix: corrige placeholders del prompt de IA
* a159a0a (origin/feature/ia-langchain4j, feature/ia-langchain4j) feat: integra langchain4j para publicidad de productos
* 29eb0c1 (origin/feature/servicio-reactivo, feature/servicio-reactivo) feat: implementa servicio reactivo con boundedElastic y operadores
* 02560e9 (origin/feature/modelo-inmutable, feature/modelo-inmutable) feat: agrega modelo inmutable de producto y logica funcional
* 8a020b4 (origin/feature/persistencia-jpa, feature/persistencia-jpa) feat: agrega entidad jpa de productos y siembra de datos
| * 3204d4d (origin/main, origin/HEAD, main) revert: configura perfil prod con postgresql y puerto propio, evidencia de arranque
|/  
* baecef9 (origin/feature/config-perfiles, feature/config-perfiles) chore: configura perfil prod con postgresql y puerto propio, evidencia de arranque
* 449af4c chore: inicializa proyecto agrosmart con webflux, jpa y langchain4j
* 92d2d16 chore:regitra identidad del examen
* 74ed913 Initial commit
```

**8.2** ¿Qué fase te tomó más tiempo del previsto y por qué?

>Fue la fase 1 y 2, mas allá del contenido, fue la demora por no trabajar por ramas y permanecer en main. No supe como revertir siendo que la intruccion del examen era no hacer git push --force, entonces preferí dejarlo asi y seguir con las demas fases. Para las demas fases fui mas cuidadosa de en donde estaba trabajando, y mas las consultas, la propia documentación del readme.md todas las fases fueron bien,aunue en general todas me tomaron tiempo.

**8.3** Si tuvieras 30 minutos más, ¿qué mejorarías **primero** de tu entrega y por qué
esa y no otra?

>Podría ser: 
> Existe validación solo en tiempo de lectura, no de escritura
IS_VALID filtra productos inválidos al leerlos, pero el DataSeeder/ProductoEntity permite insertar precio=0 o correos vacíos sin ninguna restricción a nivel de BD ni de Bean Validation (@Positive, @NotEmpty). Ahora mismo un producto "inválido" vive tranquilamente en la tabla; solo se filtra después. Con más tiempo, agregaría validación en el punto de entrada.
> 
>No hay nada de seguridad/autenticación
Cualquiera con la URL puede pegarle a todos los endpoints, incluido el que gasta cuota de la API de IA. Con más tiempo, algo como una API key propia o rate-limiting por IP.

**8.4** Declara honestamente qué herramientas consultaste durante el examen
(documentación, apuntes, asistentes de IA) y para qué. **Esta declaración no descuenta
puntaje**; su omisión o falsedad sí constituye falta de honestidad académica.

>Las herramientas que utilice fueron, la propia documentacion del readme, tambien la documentacion web de Srping Boot y como asistentes de IA, se usó: Claude, Gemini y Chat gpt. Debia tener explicación del código que hiba haciendo y a la vez la IA ayuda a corregir y explicar, es notable el uso de varias IAs para complementar tanto el codigo como la explicación, el uso de IA es más por cuestión de tiempo, pues tiene la capacidad de ser rápida.Además las explicaciones de los asistentes de IA me permitio colocar alguno comentarios dentro del código.
