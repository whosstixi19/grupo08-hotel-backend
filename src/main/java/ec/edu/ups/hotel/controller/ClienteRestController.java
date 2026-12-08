package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Cliente;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes", description = "Registro, consulta, actualización y eliminación de huéspedes (RF-03)")
public class ClienteRestController {

    private final ClienteService clienteService;

    public ClienteRestController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    @Operation(summary = "Listar o buscar clientes", description = "Retorna todos los huéspedes o filtra por nombre/apellido usando el parámetro opcional 'q'.")
    public ResponseEntity<ResponseRest<Cliente>> consultar(
            @Parameter(description = "Texto opcional para filtrar por nombres o apellidos", example = "Pérez")
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(clienteService.consultar(q));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar cliente por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado")
    })
    public ResponseEntity<ResponseRest<Cliente>> consultarPorId(@PathVariable Long id) {
        return toResponseEntity(clienteService.consultarPorId(id), HttpStatus.OK);
    }

    @GetMapping("/documento/{numeroDocumento}")
    @Operation(summary = "Consultar cliente por documento", description = "Busca un huésped por su número único de cédula, pasaporte o RUC (RF-03).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "400", description = "Número de documento vacío"),
            @ApiResponse(responseCode = "404", description = "No existe un cliente con ese documento")
    })
    public ResponseEntity<ResponseRest<Cliente>> consultarPorDocumento(@PathVariable String numeroDocumento) {
        return toResponseEntity(clienteService.consultarPorDocumento(numeroDocumento), HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Registrar cliente", description = "Registra un nuevo huésped validando campos obligatorios, formato y unicidad de documento y correo (RF-03).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente registrado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o incompletos"),
            @ApiResponse(responseCode = "409", description = "Ya existe un cliente con ese número de documento o correo")
    })
    public ResponseEntity<ResponseRest<Cliente>> crear(@RequestBody Cliente cliente) {
        return toResponseEntity(clienteService.crear(cliente), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar cliente", description = "Actualiza los datos de un huésped existente manteniendo validaciones de formato y unicidad.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado"),
            @ApiResponse(responseCode = "409", description = "Documento o correo ya registrado en otro cliente")
    })
    public ResponseEntity<ResponseRest<Cliente>> actualizar(@PathVariable Long id, @RequestBody Cliente cliente) {
        return toResponseEntity(clienteService.actualizar(id, cliente), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar cliente", description = "Elimina un cliente registrado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente eliminado correctamente"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado")
    })
    public ResponseEntity<ResponseRest<Cliente>> eliminar(@PathVariable Long id) {
        return toResponseEntity(clienteService.eliminar(id), HttpStatus.OK);
    }

    private <T> ResponseEntity<ResponseRest<T>> toResponseEntity(ResponseRest<T> res, HttpStatus okStatus) {
        if (!res.getErrors().isEmpty()) {
            int code = res.getErrors().get(0).getCodigo();
            return ResponseEntity.status(code).body(res);
        }
        return ResponseEntity.status(okStatus).body(res);
    }
}
