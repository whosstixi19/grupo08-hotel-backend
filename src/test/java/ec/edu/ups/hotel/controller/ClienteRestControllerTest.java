package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Cliente;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.ClienteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteRestControllerTest {

    @Mock
    private ClienteService clienteService;

    @InjectMocks
    private ClienteRestController clienteRestController;

    private Cliente cliente1;
    private Cliente cliente2;

    @BeforeEach
    void setUp() {
        cliente1 = new Cliente();
        cliente1.setId(1L);
        cliente1.setTipoDocumento("CEDULA");
        cliente1.setNumeroDocumento("0102030405");
        cliente1.setNombres("María José");
        cliente1.setApellidos("Pérez Gómez");
        cliente1.setEmail("maria.perez@ups.edu.ec");
        cliente1.setTelefono("0991234567");
        cliente1.setProcedencia("Cuenca, Ecuador");

        cliente2 = new Cliente();
        cliente2.setId(2L);
        cliente2.setTipoDocumento("PASAPORTE");
        cliente2.setNumeroDocumento("AB987654");
        cliente2.setNombres("Ana");
        cliente2.setApellidos("Torres");
        cliente2.setEmail("ana.torres@hotel.com");
        cliente2.setProcedencia("Quito, Ecuador");
    }

    private ResponseRest<Cliente> respuestaExitosa(Cliente... items) {
        ResponseRest<Cliente> res = new ResponseRest<>();
        res.getData().addAll(List.of(items));
        return res;
    }

    private ResponseRest<Cliente> respuestaError(int codigo, String mensaje, String campo) {
        ResponseRest<Cliente> res = new ResponseRest<>();
        res.getErrors().add(new ErrorRest(codigo, mensaje, campo));
        return res;
    }

    @Test
    @DisplayName("GET /api/v1/clientes: retorna 200 OK con lista de clientes")
    void consultarRetorna200ConLista() {
        when(clienteService.consultar("Pérez")).thenReturn(respuestaExitosa(cliente1, cliente2));

        ResponseEntity<ResponseRest<Cliente>> response = clienteRestController.consultar("Pérez");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrors()).isEmpty();
        assertThat(response.getBody().getData()).hasSize(2).containsExactly(cliente1, cliente2);
        verify(clienteService, times(1)).consultar("Pérez");
    }

    @Test
    @DisplayName("GET /api/v1/clientes/{id}: retorna 200 OK cuando existe")
    void consultarPorIdRetorna200() {
        when(clienteService.consultarPorId(1L)).thenReturn(respuestaExitosa(cliente1));

        ResponseEntity<ResponseRest<Cliente>> response = clienteRestController.consultarPorId(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).containsExactly(cliente1);
        assertThat(response.getBody().getErrors()).isEmpty();
        verify(clienteService, times(1)).consultarPorId(1L);
    }

    @Test
    @DisplayName("GET /api/v1/clientes/{id}: retorna 404 NOT_FOUND cuando no existe")
    void consultarPorIdRetorna404() {
        when(clienteService.consultarPorId(99L))
                .thenReturn(respuestaError(404, "Cliente no encontrado con id: 99", "id"));

        ResponseEntity<ResponseRest<Cliente>> response = clienteRestController.consultarPorId(99L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isEmpty();
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getCampo()).isEqualTo("id");
        verify(clienteService, times(1)).consultarPorId(99L);
    }

    @Test
    @DisplayName("GET /api/v1/clientes/documento/{doc}: retorna 200 OK, 400 y 404 según el servicio")
    void consultarPorDocumentoRetornaCodigosEsperados() {
        when(clienteService.consultarPorDocumento("0102030405")).thenReturn(respuestaExitosa(cliente1));
        when(clienteService.consultarPorDocumento(" "))
                .thenReturn(respuestaError(400, "El número de documento es obligatorio", "numeroDocumento"));
        when(clienteService.consultarPorDocumento("9999999999"))
                .thenReturn(respuestaError(404, "Cliente no encontrado", "numeroDocumento"));

        ResponseEntity<ResponseRest<Cliente>> ok = clienteRestController.consultarPorDocumento("0102030405");
        ResponseEntity<ResponseRest<Cliente>> bad = clienteRestController.consultarPorDocumento(" ");
        ResponseEntity<ResponseRest<Cliente>> notFound = clienteRestController.consultarPorDocumento("9999999999");

        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().getData()).containsExactly(cliente1);
        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(bad.getBody().getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFound.getBody().getErrors().get(0).getCodigo()).isEqualTo(404);
    }

    @Test
    @DisplayName("POST /api/v1/clientes: retorna 201 CREATED cuando el cliente es válido")
    void crearRetorna201() {
        when(clienteService.crear(any(Cliente.class))).thenReturn(respuestaExitosa(cliente1));

        ResponseEntity<ResponseRest<Cliente>> response = clienteRestController.crear(cliente1);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrors()).isEmpty();
        assertThat(response.getBody().getData()).containsExactly(cliente1);
        verify(clienteService, times(1)).crear(cliente1);
    }

    @Test
    @DisplayName("POST /api/v1/clientes: retorna 400 BAD_REQUEST y 409 CONFLICT según errores")
    void crearRetorna400Y409() {
        when(clienteService.crear(cliente1))
                .thenReturn(respuestaError(400, "El formato del correo electrónico es inválido", "email"));
        when(clienteService.crear(cliente2))
                .thenReturn(respuestaError(409, "Ya existe un cliente con ese documento", "numeroDocumento"));

        ResponseEntity<ResponseRest<Cliente>> bad = clienteRestController.crear(cliente1);
        ResponseEntity<ResponseRest<Cliente>> conflict = clienteRestController.crear(cliente2);

        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(bad.getBody().getErrors().get(0).getCampo()).isEqualTo("email");
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(conflict.getBody().getErrors().get(0).getCampo()).isEqualTo("numeroDocumento");
    }

    @Test
    @DisplayName("PUT /api/v1/clientes/{id}: retorna 200 OK, 404 y 409 según el servicio")
    void actualizarRetorna200Y404Y409() {
        when(clienteService.actualizar(eq(1L), any(Cliente.class))).thenReturn(respuestaExitosa(cliente1));
        when(clienteService.actualizar(eq(99L), any(Cliente.class)))
                .thenReturn(respuestaError(404, "Cliente no encontrado", "id"));
        when(clienteService.actualizar(eq(2L), any(Cliente.class)))
                .thenReturn(respuestaError(409, "Correo duplicado", "email"));

        ResponseEntity<ResponseRest<Cliente>> ok = clienteRestController.actualizar(1L, cliente1);
        ResponseEntity<ResponseRest<Cliente>> notFound = clienteRestController.actualizar(99L, cliente1);
        ResponseEntity<ResponseRest<Cliente>> conflict = clienteRestController.actualizar(2L, cliente2);

        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().getData()).containsExactly(cliente1);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("DELETE /api/v1/clientes/{id}: retorna 200 OK cuando existe y 404 cuando no existe")
    void eliminarRetorna200Y404() {
        when(clienteService.eliminar(1L)).thenReturn(respuestaExitosa(cliente1));
        when(clienteService.eliminar(99L))
                .thenReturn(respuestaError(404, "Cliente no encontrado con id: 99", "id"));

        ResponseEntity<ResponseRest<Cliente>> ok = clienteRestController.eliminar(1L);
        ResponseEntity<ResponseRest<Cliente>> notFound = clienteRestController.eliminar(99L);

        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().getData()).containsExactly(cliente1);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFound.getBody().getErrors().get(0).getCodigo()).isEqualTo(404);
        verify(clienteService, times(1)).eliminar(1L);
        verify(clienteService, times(1)).eliminar(99L);
    }
}
