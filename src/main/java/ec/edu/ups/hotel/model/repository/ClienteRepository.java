package ec.edu.ups.hotel.model.repository;

import ec.edu.ups.hotel.model.Cliente;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends CrudRepository<Cliente, Long> {
    Optional<Cliente> findByNumeroDocumento(String numeroDocumento);

    Optional<Cliente> findByEmailIgnoreCase(String email);

    @Query("SELECT c FROM Cliente c WHERE LOWER(c.nombres) LIKE LOWER(CONCAT('%', :texto, '%')) "
            + "OR LOWER(c.apellidos) LIKE LOWER(CONCAT('%', :texto, '%'))")
    List<Cliente> buscarPorNombre(@Param("texto") String texto);
}
