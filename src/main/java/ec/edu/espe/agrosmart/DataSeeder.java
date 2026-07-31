package ec.edu.espe.agrosmart;

import ec.edu.espe.agrosmart.entity.ProductoEntity;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 *  Siembra de datos. Idempotente: solo inserta si la tabla está
 * vacía, para no violar la restricción unique de nombre_producto en cada
 * reinicio de la aplicación.
 *
 */

@Component
public class DataSeeder implements CommandLineRunner {

    private final ProductoRepository repository;

    public DataSeeder(ProductoRepository repository) {
        this.repository = repository;
    }

    /**Categoría asignada según el último dígito de la cédula (7 =Flores).
     * Se siembran 3 productos válidos (precio > 0 y con correos) y 2
     * inválidos (uno con precio 0, otro con la lista de correos vacía).
     */
    @Override
    public void run(String... args) {
        if (repository.count() == 0) {
            repository.save(new ProductoEntity(
                    "Rosas de exportación", new BigDecimal("18.50"), 500,
                    "Flores", "ventas@agrosmart.ec,exportacion@agrosmart.ec"));

            repository.save(new ProductoEntity(
                    "Claveles premium", new BigDecimal("12.90"), 300,
                    "Flores", "ventas@agrosmart.ec"));

            repository.save(new ProductoEntity(
                    "Gypsophila (velo de novia)", new BigDecimal("9.75"), 200,
                    "Flores", "pedidos@agrosmart.ec"));

            // Inválido: precio_usd = 0 (con correos)
            repository.save(new ProductoEntity(
                    "Astromelias mixtas", BigDecimal.ZERO, 150,
                    "Flores", "ventas@agrosmart.ec"));

            // Inválido: lista de correos vacía (con precio > 0)
            repository.save(new ProductoEntity(
                    "Girasoles decorativos", new BigDecimal("7.40"), 100,
                    "Flores", ""));
        }
    }
}
