package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.Reservation;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.LocalDate;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Requerimiento: un cliente no puede registrar reservas con fechas superpuestas y una habitación no puede
 * reservarla más de un cliente en períodos que se cruzan. La comprobación entre clientes la hace Firestore
 * ({@link ReservaFirestore#crear}); aquí Mockito la reemplaza para probar qué hace el repositorio con cada
 * respuesta. Las noches que ocupa una reserva se prueban en ReservaFirestoreTest.
 */
public class ReservationCreateTest {

    private MockedStatic<ReservaFirestore> firestore;
    private static final AtomicInteger NEXT_BLOCK = new AtomicInteger(1);

    /** Cada prueba usa su propio bloque de fechas: el repositorio guarda estado entre pruebas. */
    private LocalDate base;

    @Before
    public void abrirMock() {
        firestore = mockStatic(ReservaFirestore.class);
        base = LocalDate.now().plusDays(2000L + NEXT_BLOCK.getAndIncrement() * 30L);
    }

    @After
    public void cerrarMock() {
        firestore.close();
    }

    /** Firestore responde, en orden, cada resultado (el último se repite). */
    private void firestoreResponde(ReservaFirestore.Resultado... resultados) {
        AtomicInteger llamada = new AtomicInteger();
        firestore.when(() -> ReservaFirestore.crear(any(), any(), any(), any())).thenAnswer(invocation -> {
            Consumer<ReservaFirestore.Resultado> alTerminar = invocation.getArgument(2);
            alTerminar.accept(resultados[Math.min(llamada.getAndIncrement(), resultados.length - 1)]);
            return null;
        });
    }

    private void firestoreFalla(Exception error) {
        firestore.when(() -> ReservaFirestore.crear(any(), any(), any(), any())).thenAnswer(invocation -> {
            Consumer<Exception> alError = invocation.getArgument(3);
            alError.accept(error);
            return null;
        });
    }

    private static final class Respuesta implements ReservationRepository.CreateCallback {
        Reservation creada;
        boolean ocupada;
        Exception error;

        @Override public void onCreated(Reservation reservation) { creada = reservation; }
        @Override public void onRoomTaken() { ocupada = true; }
        @Override public void onError(Exception e) { error = e; }
    }

    private Respuesta crear(LocalDate in, LocalDate out) {
        Respuesta respuesta = new Respuesta();
        ReservationRepository.create(1, 2, "2 Adultos", in, out, 885.0, Collections.singletonList("Desayuno"), respuesta);
        return respuesta;
    }

    // ---- crear ----

    @Test
    public void create_siFirestoreLaAcepta_quedaPendienteHastaQueElHotelLaConfirme() {
        firestoreResponde(ReservaFirestore.Resultado.CREADA);

        Respuesta r = crear(base, base.plusDays(3));

        assertNotNull(r.creada);
        assertEquals(Reservation.PENDING, r.creada.getStatus());
        assertTrue("Una reserva pendiente ya bloquea las fechas", r.creada.isActive());
        assertFalse("No hay checkout hasta que el hotel confirme", r.creada.canCheckout());
        assertTrue(r.creada.getCode(), r.creada.getCode().matches("HG-[A-HJ-NP-Z2-9]{6}"));
        assertEquals(885.0, r.creada.getTotal(), 0.001);
        assertEquals(3, r.creada.getNights());
        assertSame(r.creada, ReservationRepository.findByCode(r.creada.getCode()));
    }

    @Test
    public void create_conLaHabitacionOcupada_avisaYNoLaAgrega() {
        firestoreResponde(ReservaFirestore.Resultado.HABITACION_OCUPADA);
        int antes = ReservationRepository.count();

        Respuesta r = crear(base, base.plusDays(2));

        assertTrue(r.ocupada);
        assertNull(r.creada);
        assertEquals(antes, ReservationRepository.count());
        assertNull(ReservationRepository.findOverlap(base, base.plusDays(2)));
    }

    @Test
    public void create_codigoRepetido_seReintentaConOtroCodigoYTerminaCreada() {
        firestoreResponde(ReservaFirestore.Resultado.CODIGO_REPETIDO, ReservaFirestore.Resultado.CREADA);

        Respuesta r = crear(base, base.plusDays(2));

        assertNotNull(r.creada);
        firestore.verify(() -> ReservaFirestore.crear(any(), any(), any(), any()), times(2));
    }

    @Test
    public void create_codigoRepetidoTresVeces_terminaConError() {
        firestoreResponde(ReservaFirestore.Resultado.CODIGO_REPETIDO);
        int antes = ReservationRepository.count();

        Respuesta r = crear(base, base.plusDays(2));

        assertNull(r.creada);
        assertTrue(r.error instanceof IllegalStateException);
        assertEquals(antes, ReservationRepository.count());
        firestore.verify(() -> ReservaFirestore.crear(any(), any(), any(), any()), times(3));
    }

    @Test
    public void create_sinRed_avisaDelErrorYNoCreaNada() {
        RuntimeException sinRed = new RuntimeException("sin red");
        firestoreFalla(sinRed);
        int antes = ReservationRepository.count();

        Respuesta r = crear(base, base.plusDays(2));

        assertSame(sinRed, r.error);
        assertNull(r.creada);
        assertEquals(antes, ReservationRepository.count());
    }

    // ---- fechas superpuestas del mismo cliente ----

    @Test
    public void findOverlap_bloqueaFechasQueSeCruzanYPermiteSalirYEntrarElMismoDia() {
        firestoreResponde(ReservaFirestore.Resultado.CREADA);
        Reservation a = crear(base, base.plusDays(4)).creada;

        assertSame(a, ReservationRepository.findOverlap(base.plusDays(2), base.plusDays(6)));   // cruza la salida
        assertSame(a, ReservationRepository.findOverlap(base.minusDays(2), base.plusDays(1)));  // cruza el ingreso
        assertSame(a, ReservationRepository.findOverlap(base.plusDays(1), base.plusDays(2)));   // contenida
        assertNull(ReservationRepository.findOverlap(base.plusDays(4), base.plusDays(6)));      // entra el día que sale
        assertNull(ReservationRepository.findOverlap(base.minusDays(3), base));                  // sale el día que entra
    }

    // ---- cancelar y completar ----

    @Test
    public void cancel_liberaLasNochesYLasFechasQuedanLibres() {
        firestoreResponde(ReservaFirestore.Resultado.CREADA);
        Reservation r = crear(base, base.plusDays(3)).creada;
        assertNotNull(ReservationRepository.findOverlap(base, base.plusDays(3)));

        ReservationRepository.cancel(r.getId());

        assertEquals(Reservation.CANCELLED, r.getStatus());
        assertFalse(r.isActive());
        assertNull(ReservationRepository.findOverlap(base, base.plusDays(3)));
        firestore.verify(() -> ReservaFirestore.liberarNoches(r));       // la habitación vuelve a quedar libre
        firestore.verify(() -> ReservaFirestore.guardar(any(), eq(r)));  // y el nuevo estado se guarda
    }

    @Test
    public void complete_laPasaAlHistorialYLaSacaDeLasProximas() {
        firestoreResponde(ReservaFirestore.Resultado.CREADA);
        Reservation r = crear(base, base.plusDays(2)).creada;

        ReservationRepository.complete(r.getId());

        assertEquals(Reservation.COMPLETED, r.getStatus());
        assertTrue(ReservationRepository.get(true).contains(r));
        assertFalse(ReservationRepository.get(false).contains(r));
        assertTrue(ReservationRepository.getByStatus(Reservation.COMPLETED).contains(r));
    }
}
