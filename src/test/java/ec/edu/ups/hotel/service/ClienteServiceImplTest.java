package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Cliente;
import ec.edu.ups.hotel.model.repository.ClienteRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clienteRepository;

    @InjectMocks
    private ClienteServiceImpl clienteService;

    private Cliente construirCliente(Long id, String tipoDoc, String numDoc, String nombres,
                                     String apellidos, String email, String telefono, String procedencia) {
        Cliente c = new Cliente();
        c.setId(id);
        c.setTipoDocumento(tipoDoc);
        c.setNumeroDocumento(numDoc);
        c.setNombres(nombres);
        c.setApellidos(apellidos);
        c.setEmail(email);
        c.setTelefono(telefono);
        c.setProcedencia(procedencia);
        return c;
    }

    @Test
    @DisplayName("consultar: retorna todos los clientes cuando el filtro es nulo o en blanco")
    void consultarSinFiltroRetornaTodos() {
        Cliente c1 = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@ups.edu.ec", "0991234567", "Cuenca");
        Cliente c2 = construirCliente(2L, "PASAPORTE", "AB123456", "Carlos", "Andrade",
                "carlos@ups.edu.ec", null, "Quito");
        when(clienteRepository.findAll()).thenReturn(List.of(c1, c2));

        ResponseRest<Cliente> resNull = clienteService.consultar(null);
        ResponseRest<Cliente> resBlank = clienteService.consultar("   ");

        assertThat(resNull.getErrors()).isEmpty();
        assertThat(resNull.getData()).hasSize(2).containsExactly(c1, c2);
        assertThat(resBlank.getData()).hasSize(2).containsExactly(c1, c2);
        verify(clienteRepository, times(2)).findAll();
        verify(clienteRepository, never()).buscarPorNombre(any());
    }

    @Test
    @DisplayName("consultar: busca por nombre recortando espacios cuando se envía texto")
    void consultarConTextoInvocaBuscarPorNombre() {
        Cliente c1 = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@ups.edu.ec", "0991234567", "Cuenca");
        when(clienteRepository.buscarPorNombre("Pérez")).thenReturn(List.of(c1));

        ResponseRest<Cliente> res = clienteService.consultar("  Pérez  ");

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1).containsExactly(c1);
        verify(clienteRepository, times(1)).buscarPorNombre("Pérez");
        verify(clienteRepository, never()).findAll();
    }

    @Test
    @DisplayName("consultarPorId: retorna el cliente cuando existe")
    void consultarPorIdEncontrado() {
        Cliente c1 = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@ups.edu.ec", "0991234567", "Cuenca");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(c1));

        ResponseRest<Cliente> res = clienteService.consultarPorId(1L);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getNumeroDocumento()).isEqualTo("0102030405");
        verify(clienteRepository, times(1)).findById(1L);
    }

    @Test
    @DisplayName("consultarPorId: retorna error 404 cuando el cliente no existe")
    void consultarPorIdNoEncontrado() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseRest<Cliente> res = clienteService.consultarPorId(99L);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(404, "id"));
    }

    @Test
    @DisplayName("consultarPorDocumento: rechaza documento nulo o vacío con 400 sin consultar BD")
    void consultarPorDocumentoInvalido() {
        ResponseRest<Cliente> resNull = clienteService.consultarPorDocumento(null);
        ResponseRest<Cliente> resBlank = clienteService.consultarPorDocumento("   ");

        assertThat(resNull.getData()).isEmpty();
        assertThat(resNull.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "numeroDocumento"));
        assertThat(resBlank.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "numeroDocumento"));
        verify(clienteRepository, never()).findByNumeroDocumento(any());
    }

    @Test
    @DisplayName("consultarPorDocumento: normaliza documento y retorna cliente cuando existe")
    void consultarPorDocumentoEncontrado() {
        Cliente c1 = construirCliente(1L, "PASAPORTE", "AB-12345", "Ana", "Torres",
                "ana@ups.edu.ec", null, "Bogotá");
        when(clienteRepository.findByNumeroDocumento("AB-12345")).thenReturn(Optional.of(c1));

        ResponseRest<Cliente> res = clienteService.consultarPorDocumento(" ab-12345 ");

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1).containsExactly(c1);
        verify(clienteRepository, times(1)).findByNumeroDocumento("AB-12345");
    }

    @Test
    @DisplayName("consultarPorDocumento: retorna 404 cuando no existe el documento")
    void consultarPorDocumentoNoEncontrado() {
        when(clienteRepository.findByNumeroDocumento("9999999999")).thenReturn(Optional.empty());

        ResponseRest<Cliente> res = clienteService.consultarPorDocumento("9999999999");

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(404, "numeroDocumento"));
    }

    @Test
    @DisplayName("crear: persiste cliente válido normalizando datos y limpiando id y teléfono vacío")
    void crearClienteValidoNormalizaYGuarda() {
        Cliente entrada = construirCliente(50L, " cedula ", " 0102030405 ", " María José ",
                " Pérez Gómez ", " Maria.Perez@UPS.EDU.EC ", "   ", " Cuenca, Ecuador ");
        when(clienteRepository.findByNumeroDocumento("0102030405")).thenReturn(Optional.empty());
        when(clienteRepository.findByEmailIgnoreCase("maria.perez@ups.edu.ec")).thenReturn(Optional.empty());
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente guardado = inv.getArgument(0);
            guardado.setId(1L);
            return guardado;
        });

        ResponseRest<Cliente> res = clienteService.crear(entrada);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        Cliente guardado = res.getData().get(0);
        assertThat(guardado.getId()).isEqualTo(1L);
        assertThat(guardado.getTipoDocumento()).isEqualTo("CEDULA");
        assertThat(guardado.getNumeroDocumento()).isEqualTo("0102030405");
        assertThat(guardado.getNombres()).isEqualTo("María José");
        assertThat(guardado.getApellidos()).isEqualTo("Pérez Gómez");
        assertThat(guardado.getEmail()).isEqualTo("maria.perez@ups.edu.ec");
        assertThat(guardado.getTelefono()).isNull();
        assertThat(guardado.getProcedencia()).isEqualTo("Cuenca, Ecuador");
        verify(clienteRepository, times(1)).save(entrada);
    }

    @Test
    @DisplayName("crear: acepta documentos válidos de tipo PASAPORTE y RUC")
    void crearClienteValidoPasaporteYRuc() {
        Cliente pasaporte = construirCliente(null, "PASAPORTE", "EC-987654", "Luis", "Vega",
                "luis@hotel.com", "+593 998877665", "Lima, Perú");
        Cliente ruc = construirCliente(null, "RUC", "0102030405001", "Empresa", "Turismo",
                "contacto@turismo.ec", "07-2881234", "Quito, Ecuador");
        when(clienteRepository.findByNumeroDocumento(any())).thenReturn(Optional.empty());
        when(clienteRepository.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseRest<Cliente> resPas = clienteService.crear(pasaporte);
        ResponseRest<Cliente> resRuc = clienteService.crear(ruc);

        assertThat(resPas.getErrors()).isEmpty();
        assertThat(resPas.getData()).hasSize(1);
        assertThat(resRuc.getErrors()).isEmpty();
        assertThat(resRuc.getData()).hasSize(1);
        verify(clienteRepository, times(2)).save(any(Cliente.class));
    }

    @Test
    @DisplayName("crear: rechaza cliente nulo con 400 sin invocar save")
    void crearClienteNuloRetorna400() {
        ResponseRest<Cliente> res = clienteService.crear(null);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "cliente"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear: rechaza campos obligatorios vacíos, correo y teléfono inválidos sin guardar")
    void crearDatosInvalidosRetorna400() {
        Cliente invalido = construirCliente(null, "OTRO", "", "", "", "correo-invalido", "abc", "");

        ResponseRest<Cliente> res = clienteService.crear(invalido);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .contains(
                        tuple(400, "tipoDocumento"),
                        tuple(400, "numeroDocumento"),
                        tuple(400, "nombres"),
                        tuple(400, "apellidos"),
                        tuple(400, "email"),
                        tuple(400, "telefono"),
                        tuple(400, "procedencia")
                );
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear: rechaza formatos inválidos de cédula, RUC y pasaporte")
    void crearFormatosDocumentoInvalidos() {
        Cliente cedulaMala = construirCliente(null, "CEDULA", "12345", "Juan", "Salamea",
                "juan@hotel.com", "0991112222", "Cuenca");
        Cliente rucMalo = construirCliente(null, "RUC", "0102030405", "Juan", "Salamea",
                "juan@hotel.com", "0991112222", "Cuenca");
        Cliente pasaporteMalo = construirCliente(null, "PASAPORTE", "A$1", "Juan", "Salamea",
                "juan@hotel.com", "0991112222", "Cuenca");

        assertThat(clienteService.crear(cedulaMala).getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "numeroDocumento"));
        assertThat(clienteService.crear(rucMalo).getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "numeroDocumento"));
        assertThat(clienteService.crear(pasaporteMalo).getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(400, "numeroDocumento"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear: rechaza documento duplicado con 409 Conflict sin invocar save")
    void crearDocumentoDuplicadoRetorna409() {
        Cliente existente = construirCliente(10L, "CEDULA", "0102030405", "Existente", "Uno",
                "existente@hotel.com", "0990001111", "Cuenca");
        Cliente nuevo = construirCliente(null, "CEDULA", "0102030405", "Nuevo", "Cliente",
                "nuevo@hotel.com", "0992223333", "Quito");
        when(clienteRepository.findByNumeroDocumento("0102030405")).thenReturn(Optional.of(existente));
        when(clienteRepository.findByEmailIgnoreCase("nuevo@hotel.com")).thenReturn(Optional.empty());

        ResponseRest<Cliente> res = clienteService.crear(nuevo);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(409, "numeroDocumento"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear: rechaza correo duplicado (case-insensitive) con 409 Conflict sin invocar save")
    void crearEmailDuplicadoRetorna409() {
        Cliente existente = construirCliente(10L, "CEDULA", "0102030405", "Existente", "Uno",
                "dup@hotel.com", "0990001111", "Cuenca");
        Cliente nuevo = construirCliente(null, "CEDULA", "0109998887", "Nuevo", "Cliente",
                "DUP@HOTEL.COM", "0992223333", "Quito");
        when(clienteRepository.findByNumeroDocumento("0109998887")).thenReturn(Optional.empty());
        when(clienteRepository.findByEmailIgnoreCase("dup@hotel.com")).thenReturn(Optional.of(existente));

        ResponseRest<Cliente> res = clienteService.crear(nuevo);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(409, "email"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar: retorna 404 cuando el cliente a actualizar no existe")
    void actualizarClienteInexistenteRetorna404() {
        Cliente cambios = construirCliente(null, "CEDULA", "0102030405", "María", "Pérez",
                "maria@hotel.com", "0991234567", "Cuenca");
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseRest<Cliente> res = clienteService.actualizar(99L, cambios);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(404, "id"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar: rechaza datos inválidos con 400 sin guardar")
    void actualizarDatosInvalidosRetorna400() {
        Cliente existente = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@hotel.com", "0991234567", "Cuenca");
        Cliente cambios = construirCliente(null, "CEDULA", "123", "", "Pérez",
                "malo", "0991234567", "");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));

        ResponseRest<Cliente> res = clienteService.actualizar(1L, cambios);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(4);
        assertThat(res.getErrors()).allMatch(e -> e.getCodigo() == 400);
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar: rechaza correo perteneciente a otro cliente con 409 Conflict")
    void actualizarEmailDeOtroClienteRetorna409() {
        Cliente existente = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@hotel.com", "0991234567", "Cuenca");
        Cliente otroCliente = construirCliente(2L, "CEDULA", "0105556667", "Carlos", "Díaz",
                "carlos@hotel.com", "0998887776", "Loja");
        Cliente cambios = construirCliente(null, "CEDULA", "0102030405", "María", "Pérez",
                "carlos@hotel.com", "0991234567", "Quito");

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(clienteRepository.findByNumeroDocumento("0102030405")).thenReturn(Optional.of(existente));
        when(clienteRepository.findByEmailIgnoreCase("carlos@hotel.com")).thenReturn(Optional.of(otroCliente));

        ResponseRest<Cliente> res = clienteService.actualizar(1L, cambios);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(409, "email"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar: actualiza correctamente manteniendo el propio documento y correo")
    void actualizarExitosoMismoDocumentoYCorreo() {
        Cliente existente = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@hotel.com", "0991234567", "Cuenca");
        Cliente cambios = construirCliente(null, "CEDULA", "0102030405", "María Elena", "Pérez",
                "MARIA@HOTEL.COM", "0987654321", "Quito");

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(clienteRepository.findByNumeroDocumento("0102030405")).thenReturn(Optional.of(existente));
        when(clienteRepository.findByEmailIgnoreCase("maria@hotel.com")).thenReturn(Optional.of(existente));
        when(clienteRepository.save(existente)).thenReturn(existente);

        ResponseRest<Cliente> res = clienteService.actualizar(1L, cambios);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getNombres()).isEqualTo("María Elena");
        assertThat(res.getData().get(0).getTelefono()).isEqualTo("0987654321");
        assertThat(res.getData().get(0).getProcedencia()).isEqualTo("Quito");
        verify(clienteRepository, times(1)).save(existente);
    }

    @Test
    @DisplayName("eliminar: retorna 404 cuando el cliente no existe y no invoca delete")
    void eliminarClienteInexistenteRetorna404() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseRest<Cliente> res = clienteService.eliminar(99L);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .hasSize(1)
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactly(tuple(404, "id"));
        verify(clienteRepository, never()).delete(any());
    }

    @Test
    @DisplayName("eliminar: elimina y retorna el cliente existente")
    void eliminarClienteExistente() {
        Cliente existente = construirCliente(1L, "CEDULA", "0102030405", "María", "Pérez",
                "maria@hotel.com", "0991234567", "Cuenca");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));

        ResponseRest<Cliente> res = clienteService.eliminar(1L);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1).containsExactly(existente);
        verify(clienteRepository, times(1)).delete(existente);
    }
}
