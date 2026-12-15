package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Cliente;
import ec.edu.ups.hotel.response.ResponseRest;

public interface ClienteService {
    ResponseRest<Cliente> consultar(String texto);

    ResponseRest<Cliente> consultarPorId(Long id);

    ResponseRest<Cliente> consultarPorDocumento(String numeroDocumento);

    ResponseRest<Cliente> crear(Cliente cliente);

    ResponseRest<Cliente> actualizar(Long id, Cliente cliente);

    ResponseRest<Cliente> eliminar(Long id);
}
