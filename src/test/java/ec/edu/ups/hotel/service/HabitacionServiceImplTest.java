package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Habitacion;
import ec.edu.ups.hotel.model.repository.HabitacionRepository;
import ec.edu.ups.hotel.response.ResponseRest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class) // Activa Mockito
class HabitacionServiceImplTest {

    // Repositorio falso: no usa la base de datos
    @Mock
    private HabitacionRepository habitacionRepository;

    // Servicio real que probamos, con el repositorio falso adentro
    @InjectMocks
    private HabitacionServiceImpl habitacionService;

    // Ayuda a crear habitaciones de ejemplo sin repetir código
    private Habitacion nuevaHabitacion(String numero, String tipo, int capacidad, String precio) {
        Habitacion h = new Habitacion();
        h.setNumero(numero);
        h.setTipo(tipo);
        h.setCapacidad(capacidad);
        h.setPrecioPorNoche(new BigDecimal(precio));
        return h;
    }

    // ===== CREAR =====

    @Test
    void crearHabitacionValida_guardaYDevuelveLosDatos() {
        // Preparar: el número 101 está libre y save() devuelve lo que recibe
        Habitacion entrada = nuevaHabitacion("101", "doble", 2, "50.00");
        when(habitacionRepository.findByNumero("101")).thenReturn(Optional.empty());
        when(habitacionRepository.save(any(Habitacion.class))).thenAnswer(inv -> inv.getArgument(0));

        // Ejecutar
        ResponseRest<Habitacion> res = habitacionService.crear(entrada);

        // Comprobar: sin errores, un elemento y datos correctos
        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        Habitacion creada = res.getData().get(0);
        assertThat(creada.getNumero()).isEqualTo("101");
        assertThat(creada.getTipo()).isEqualTo("DOBLE"); // lo pasa a mayúsculas
        assertThat(creada.getCapacidad()).isEqualTo(2);
        assertThat(creada.getPrecioPorNoche()).isEqualByComparingTo("50.00");
        assertThat(creada.getEstadoFisico()).isEqualTo("LIMPIA"); // estado inicial
        verify(habitacionRepository, times(1)).save(any(Habitacion.class));
    }

    // Se ejecuta 3 veces: con precio null, 0 y -5.00
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-5.00"})
    void crearConPrecioInvalido_retornaError400YNoGuarda(BigDecimal precio) {
        Habitacion entrada = nuevaHabitacion("101", "DOBLE", 2, "50.00");
        entrada.setPrecioPorNoche(precio);

        ResponseRest<Habitacion> res = habitacionService.crear(entrada);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("precioPorNoche");
        verify(habitacionRepository, never()).save(any(Habitacion.class));
    }

    @Test
    void crearConNumeroRepetido_retornaError409YNoGuarda() {
        Habitacion existente = nuevaHabitacion("101", "SIMPLE", 1, "30.00");
        when(habitacionRepository.findByNumero("101")).thenReturn(Optional.of(existente));

        ResponseRest<Habitacion> res = habitacionService.crear(nuevaHabitacion("101", "DOBLE", 2, "50.00"));

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("numero");
        verify(habitacionRepository, never()).save(any(Habitacion.class));
    }

    // ===== CONSULTAR =====

    @Test
    void consultarSinFiltros_devuelveTodas() {
        when(habitacionRepository.findAll()).thenReturn(List.of(
                nuevaHabitacion("101", "SIMPLE", 1, "30.00"),
                nuevaHabitacion("102", "DOBLE", 2, "50.00")));

        ResponseRest<Habitacion> res = habitacionService.consultar(null, null);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).extracting(Habitacion::getNumero).containsExactly("101", "102");
        verify(habitacionRepository, times(1)).findAll();
    }

    @Test
    void consultarPorTipoYCapacidad_devuelveSoloLasQueCumplen() {
        when(habitacionRepository.findAll()).thenReturn(List.of(
                nuevaHabitacion("101", "SIMPLE", 1, "30.00"),
                nuevaHabitacion("102", "DOBLE", 2, "50.00"),
                nuevaHabitacion("103", "DOBLE", 4, "80.00")));

        ResponseRest<Habitacion> res = habitacionService.consultar("doble", 3);

        // Solo la 103 es DOBLE y tiene espacio para 3 o más
        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).extracting(Habitacion::getNumero).containsExactly("103");
    }

    @Test
    void consultarConCapacidadCero_retornaError400YNoBusca() {
        ResponseRest<Habitacion> res = habitacionService.consultar(null, 0);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("capacidad");
        verify(habitacionRepository, never()).findAll();
    }

    // ===== CAMBIAR ESTADO FÍSICO (RF-09) =====

    // Cada línea es: estado inicial, estado nuevo
    @ParameterizedTest
    @CsvSource({"SUCIA, LIMPIA", "LIMPIA, SUCIA", "LIMPIA, EN_MANTENIMIENTO"})
    void cambiarEstadoValido_actualizaYGuarda(String estadoInicial, String estadoNuevo) {
        Habitacion habitacion = nuevaHabitacion("101", "DOBLE", 2, "50.00");
        habitacion.setEstadoFisico(estadoInicial);
        when(habitacionRepository.findById(1L)).thenReturn(Optional.of(habitacion));
        when(habitacionRepository.save(any(Habitacion.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseRest<Habitacion> res = habitacionService.cambiarEstado(1L, estadoNuevo);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getEstadoFisico()).isEqualTo(estadoNuevo);
        verify(habitacionRepository, times(1)).save(habitacion);
    }

    @Test
    void cambiarEstadoInvalido_retornaError400YNoGuarda() {
        ResponseRest<Habitacion> res = habitacionService.cambiarEstado(1L, "ROTA");

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("estadoFisico");
        verify(habitacionRepository, never()).save(any(Habitacion.class));
    }

    @Test
    void cambiarEstadoDeHabitacionInexistente_retornaError404YNoGuarda() {
        when(habitacionRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseRest<Habitacion> res = habitacionService.cambiarEstado(99L, "LIMPIA");

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("id");
        verify(habitacionRepository, never()).save(any(Habitacion.class));
    }
}