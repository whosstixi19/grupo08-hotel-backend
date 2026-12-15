package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Cliente;
import ec.edu.ups.hotel.model.repository.ClienteRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ClienteServiceImpl implements ClienteService {

    private static final Set<String> TIPOS_DOCUMENTO_VALIDOS = Set.of("CEDULA", "PASAPORTE", "RUC");
    private static final Pattern PATRON_CEDULA = Pattern.compile("^\\d{10}$");
    private static final Pattern PATRON_RUC = Pattern.compile("^\\d{13}$");
    private static final Pattern PATRON_PASAPORTE = Pattern.compile("^[A-Z0-9-]{5,20}$");
    private static final Pattern PATRON_EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PATRON_TELEFONO = Pattern.compile("^[+]?[0-9\\s-]{7,20}$");

    private final ClienteRepository clienteRepository;

    public ClienteServiceImpl(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Override
    public ResponseRest<Cliente> consultar(String texto) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        if (texto == null || texto.isBlank()) {
            clienteRepository.findAll().forEach(response.getData()::add);
        } else {
            response.getData().addAll(clienteRepository.buscarPorNombre(texto.trim()));
        }
        return response;
    }

    @Override
    public ResponseRest<Cliente> consultarPorId(Long id) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        Optional<Cliente> cliente = clienteRepository.findById(id);
        if (cliente.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Cliente no encontrado con id: " + id, "id"));
            return response;
        }
        response.getData().add(cliente.get());
        return response;
    }

    @Override
    public ResponseRest<Cliente> consultarPorDocumento(String numeroDocumento) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            response.getErrors().add(new ErrorRest(400, "El número de documento es obligatorio", "numeroDocumento"));
            return response;
        }
        String docNormalizado = numeroDocumento.trim().toUpperCase();
        Optional<Cliente> cliente = clienteRepository.findByNumeroDocumento(docNormalizado);
        if (cliente.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Cliente no encontrado con documento: " + docNormalizado, "numeroDocumento"));
            return response;
        }
        response.getData().add(cliente.get());
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Cliente> crear(Cliente cliente) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        validarDatos(cliente, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        normalizarDatos(cliente);
        validarUnicidad(cliente, null, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        cliente.setId(null);
        response.getData().add(clienteRepository.save(cliente));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Cliente> actualizar(Long id, Cliente cliente) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        Optional<Cliente> existenteOpt = clienteRepository.findById(id);
        if (existenteOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Cliente no encontrado con id: " + id, "id"));
            return response;
        }

        validarDatos(cliente, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        normalizarDatos(cliente);
        validarUnicidad(cliente, id, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        Cliente existente = existenteOpt.get();
        existente.setTipoDocumento(cliente.getTipoDocumento());
        existente.setNumeroDocumento(cliente.getNumeroDocumento());
        existente.setNombres(cliente.getNombres());
        existente.setApellidos(cliente.getApellidos());
        existente.setEmail(cliente.getEmail());
        existente.setTelefono(cliente.getTelefono());
        existente.setProcedencia(cliente.getProcedencia());

        response.getData().add(clienteRepository.save(existente));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Cliente> eliminar(Long id) {
        ResponseRest<Cliente> response = new ResponseRest<>();
        Optional<Cliente> existenteOpt = clienteRepository.findById(id);
        if (existenteOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Cliente no encontrado con id: " + id, "id"));
            return response;
        }
        Cliente eliminado = existenteOpt.get();
        clienteRepository.delete(eliminado);
        response.getData().add(eliminado);
        return response;
    }

    private void validarDatos(Cliente cliente, List<ErrorRest> errors) {
        if (cliente == null) {
            errors.add(new ErrorRest(400, "Los datos del cliente son obligatorios", "cliente"));
            return;
        }

        String tipo = limpiar(cliente.getTipoDocumento()).toUpperCase();
        String documento = limpiar(cliente.getNumeroDocumento()).toUpperCase();
        String nombres = limpiar(cliente.getNombres());
        String apellidos = limpiar(cliente.getApellidos());
        String email = limpiar(cliente.getEmail());
        String telefono = limpiar(cliente.getTelefono());
        String procedencia = limpiar(cliente.getProcedencia());

        if (!TIPOS_DOCUMENTO_VALIDOS.contains(tipo)) {
            errors.add(new ErrorRest(400, "Tipo de documento inválido. Permitidos: CEDULA, PASAPORTE, RUC", "tipoDocumento"));
        }

        if (documento.isEmpty()) {
            errors.add(new ErrorRest(400, "El número de documento es obligatorio", "numeroDocumento"));
        } else if (documento.length() > 20) {
            errors.add(new ErrorRest(400, "El número de documento no puede superar 20 caracteres", "numeroDocumento"));
        } else if ("CEDULA".equals(tipo) && !PATRON_CEDULA.matcher(documento).matches()) {
            errors.add(new ErrorRest(400, "La cédula debe contener exactamente 10 dígitos numéricos", "numeroDocumento"));
        } else if ("RUC".equals(tipo) && !PATRON_RUC.matcher(documento).matches()) {
            errors.add(new ErrorRest(400, "El RUC debe contener exactamente 13 dígitos numéricos", "numeroDocumento"));
        } else if ("PASAPORTE".equals(tipo) && !PATRON_PASAPORTE.matcher(documento).matches()) {
            errors.add(new ErrorRest(400, "El pasaporte debe tener entre 5 y 20 caracteres alfanuméricos", "numeroDocumento"));
        }

        if (nombres.isEmpty()) {
            errors.add(new ErrorRest(400, "Los nombres del cliente son obligatorios", "nombres"));
        } else if (nombres.length() > 60) {
            errors.add(new ErrorRest(400, "Los nombres no pueden superar 60 caracteres", "nombres"));
        }

        if (apellidos.isEmpty()) {
            errors.add(new ErrorRest(400, "Los apellidos del cliente son obligatorios", "apellidos"));
        } else if (apellidos.length() > 60) {
            errors.add(new ErrorRest(400, "Los apellidos no pueden superar 60 caracteres", "apellidos"));
        }

        if (email.isEmpty()) {
            errors.add(new ErrorRest(400, "El correo electrónico es obligatorio", "email"));
        } else if (email.length() > 100 || !PATRON_EMAIL.matcher(email).matches()) {
            errors.add(new ErrorRest(400, "El formato del correo electrónico es inválido", "email"));
        }

        if (!telefono.isEmpty() && !PATRON_TELEFONO.matcher(telefono).matches()) {
            errors.add(new ErrorRest(400, "El teléfono debe tener entre 7 y 20 dígitos/caracteres válidos", "telefono"));
        }

        if (procedencia.isEmpty()) {
            errors.add(new ErrorRest(400, "La procedencia del huésped es obligatoria (RF-03)", "procedencia"));
        } else if (procedencia.length() > 60) {
            errors.add(new ErrorRest(400, "La procedencia no puede superar 60 caracteres", "procedencia"));
        }
    }

    private void validarUnicidad(Cliente cliente, Long idActual, List<ErrorRest> errors) {
        Optional<Cliente> porDocumento = clienteRepository.findByNumeroDocumento(cliente.getNumeroDocumento());
        if (porDocumento.isPresent() && !porDocumento.get().getId().equals(idActual)) {
            errors.add(new ErrorRest(409,
                    "Ya existe un cliente registrado con el documento: " + cliente.getNumeroDocumento(),
                    "numeroDocumento"));
        }

        Optional<Cliente> porEmail = clienteRepository.findByEmailIgnoreCase(cliente.getEmail());
        if (porEmail.isPresent() && !porEmail.get().getId().equals(idActual)) {
            errors.add(new ErrorRest(409,
                    "Ya existe un cliente registrado con el correo: " + cliente.getEmail(),
                    "email"));
        }
    }

    private void normalizarDatos(Cliente cliente) {
        cliente.setTipoDocumento(limpiar(cliente.getTipoDocumento()).toUpperCase());
        cliente.setNumeroDocumento(limpiar(cliente.getNumeroDocumento()).toUpperCase());
        cliente.setNombres(limpiar(cliente.getNombres()));
        cliente.setApellidos(limpiar(cliente.getApellidos()));
        cliente.setEmail(limpiar(cliente.getEmail()).toLowerCase());
        String telefono = limpiar(cliente.getTelefono());
        cliente.setTelefono(telefono.isEmpty() ? null : telefono);
        cliente.setProcedencia(limpiar(cliente.getProcedencia()));
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
