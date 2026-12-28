package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Habitacion;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.HabitacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class) // Activa Mockito
class HabitacionRestControllerTest {

    // Servicio falso: nosotros decidimos qué responde
    @Mock
    private HabitacionService habitacionService;

    // Controlador real que probamos
    @InjectMocks
    private HabitacionRestController habitacionController;

    private Habitacion habitacion;

    // Se ejecuta antes de cada prueba: crea una habitación de ejemplo
    @BeforeEach
    void setUp() {
        habitacion = new Habitacion();
        habitacion.setId(1L);
        habitacion.setNumero("101");
        habitacion.setTipo("DOBLE");
        habitacion.setCapacidad(2);
        habitacion.setPrecioPorNoche(new BigDecimal("50.00"));
        habitacion.setEstadoFisico("LIMPIA");
    }

    // ===== Métodos de ayuda =====

    // Respuesta del servicio cuando todo sale bien
    private ResponseRest<Habitacion> respuestaExitosa() {
        ResponseRest<Habitacion> res = new ResponseRest<>();
        res.getData().add(habitacion);
        return res;
    }

    // Respuesta del servicio cuando hay un error
    private ResponseRest<Habitacion> respuestaConError(int codigo, String campo) {
        ResponseRest<Habitacion> res = new ResponseRest<>();
        res.getErrors().add(new ErrorRest(codigo, "Mensaje de error", campo));
        return res;
    }

    // Comprueba el código HTTP y que la habitación venga en la respuesta
    private void comprobarExito(ResponseEntity<ResponseRest<Habitacion>> respuesta, int codigoHttp) {
        assertThat(respuesta.getStatusCode().value()).isEqualTo(codigoHttp);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getErrors()).isEmpty();
        assertThat(respuesta.getBody().getData()).containsExactly(habitacion);
    }

    // Comprueba el código HTTP, el campo con error y que no haya datos
    private void comprobarError(ResponseEntity<ResponseRest<Habitacion>> respuesta, int codigoHttp, String campo) {
        assertThat(respuesta.getStatusCode().value()).isEqualTo(codigoHttp);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getData()).isEmpty();
        assertThat(respuesta.getBody().getErrors()).hasSize(1);
        assertThat(respuesta.getBody().getErrors().get(0).getCodigo()).isEqualTo(codigoHttp);
        assertThat(respuesta.getBody().getErrors().get(0).getCampo()).isEqualTo(campo);
    }

    // ===== CONSULTAR =====

    @Test
    void consultar_retorna200ConLaLista() {
        when(habitacionService.consultar("DOBLE", 2)).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.consultar("DOBLE", 2), 200);

        verify(habitacionService, times(1)).consultar("DOBLE", 2);
    }

    @Test
    void consultarConCapacidadInvalida_retorna400() {
        when(habitacionService.consultar(null, 0)).thenReturn(respuestaConError(400, "capacidad"));

        comprobarError(habitacionController.consultar(null, 0), 400, "capacidad");
    }

    @Test
    void consultarPorId_retorna200() {
        when(habitacionService.consultarPorId(1L)).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.consultarPorId(1L), 200);
    }

    @Test
    void consultarPorIdInexistente_retorna404() {
        when(habitacionService.consultarPorId(99L)).thenReturn(respuestaConError(404, "id"));

        comprobarError(habitacionController.consultarPorId(99L), 404, "id");
    }

    @Test
    void consultarPorEstado_retorna200() {
        when(habitacionService.consultarPorEstado("LIMPIA")).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.consultarPorEstado("LIMPIA"), 200);
    }

    @Test
    void consultarPorEstadoInvalido_retorna400() {
        when(habitacionService.consultarPorEstado("ROTA")).thenReturn(respuestaConError(400, "estadoFisico"));

        comprobarError(habitacionController.consultarPorEstado("ROTA"), 400, "estadoFisico");
    }

    // ===== CREAR =====

    @Test
    void crearValida_retorna201() {
        when(habitacionService.crear(habitacion)).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.crear(habitacion), 201);

        verify(habitacionService, times(1)).crear(habitacion);
    }

    @Test
    void crearConPrecioInvalido_retorna400() {
        when(habitacionService.crear(habitacion)).thenReturn(respuestaConError(400, "precioPorNoche"));

        comprobarError(habitacionController.crear(habitacion), 400, "precioPorNoche");
    }

    @Test
    void crearConNumeroRepetido_retorna409() {
        when(habitacionService.crear(habitacion)).thenReturn(respuestaConError(409, "numero"));

        comprobarError(habitacionController.crear(habitacion), 409, "numero");
    }

    // ===== ACTUALIZAR =====

    @Test
    void actualizar_retorna200() {
        when(habitacionService.actualizar(1L, habitacion)).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.actualizar(1L, habitacion), 200);
    }

    @Test
    void actualizarInexistente_retorna404() {
        when(habitacionService.actualizar(99L, habitacion)).thenReturn(respuestaConError(404, "id"));

        comprobarError(habitacionController.actualizar(99L, habitacion), 404, "id");
    }

    // ===== CAMBIAR ESTADO FÍSICO (RF-09) =====

    @Test
    void cambiarEstado_retorna200() {
        when(habitacionService.cambiarEstado(1L, "LIMPIA")).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.cambiarEstado(1L, "LIMPIA"), 200);
    }

    @Test
    void cambiarEstadoInvalido_retorna400() {
        when(habitacionService.cambiarEstado(1L, "ROTA")).thenReturn(respuestaConError(400, "estadoFisico"));

        comprobarError(habitacionController.cambiarEstado(1L, "ROTA"), 400, "estadoFisico");
    }

    // ===== ELIMINAR =====

    @Test
    void eliminar_retorna200() {
        when(habitacionService.eliminar(1L)).thenReturn(respuestaExitosa());

        comprobarExito(habitacionController.eliminar(1L), 200);
    }

    @Test
    void eliminarInexistente_retorna404() {
        when(habitacionService.eliminar(99L)).thenReturn(respuestaConError(404, "id"));

        comprobarError(habitacionController.eliminar(99L), 404, "id");
    }
}