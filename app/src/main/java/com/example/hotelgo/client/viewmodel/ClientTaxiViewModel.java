package com.example.hotelgo.client.viewmodel;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.data.ClientTaxiPreferences;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.TaxiApi;
import com.example.hotelgo.network.ViajeMapper;
import com.example.hotelgo.network.dto.CalificacionRequest;
import com.example.hotelgo.network.dto.SolicitarViajeRequest;
import com.example.hotelgo.network.dto.ViajeDto;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Servicio de taxi activo del huésped. Se obtiene con alcance de Activity para que Seguimiento, QR y
 * Calificación compartan el mismo estado.
 *
 * <p>El pedido, el seguimiento, la cancelación y la calificación van contra la API de gestión de taxistas:
 * el servidor es la única fuente de verdad y la app consulta su estado cada {@value #POLL_SECONDS} s.</p>
 */
public class ClientTaxiViewModel extends AndroidViewModel {

    private static final long POLL_SECONDS = 5;

    private final MutableLiveData<TaxiService> service = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService poller = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> pollTask;
    private final TaxiApi api;

    public ClientTaxiViewModel(@NonNull Application application) {
        this(application, null);
    }

    @VisibleForTesting
    ClientTaxiViewModel(@NonNull Application application, @Nullable TaxiApi api) {
        super(application);
        this.api = api != null ? api : ApiClient.get();
    }

    public LiveData<TaxiService> getService() {
        return service;
    }

    /** Avisos para el usuario (errores de red, cancelación...). Se leen una sola vez con {@link #consumeMessage()}. */
    public LiveData<String> getMessage() {
        return message;
    }

    /** Deja un aviso para la siguiente pantalla (se muestra al volver a Reservas o al cerrar el seguimiento). */
    public void postNotice(String text) {
        message.setValue(text);
    }

    @Nullable
    public String consumeMessage() {
        String current = message.getValue();
        message.setValue(null);
        return current;
    }

    // ───────────────────────── Pedir el taxi ─────────────────────────

    public void requestTaxi(Hotel hotel, Airport airport, @Nullable String notes) {
        requestTaxi(hotel, airport, notes, null);
    }

    public void requestTaxi(Hotel hotel, Airport airport, @Nullable String notes, @Nullable String scheduledAt) {
        requestTaxi(hotel, airport, notes, scheduledAt, null);
    }

    /** Huéspedes de la reserva con ese código (el texto es del tipo "2 huéspedes"); {@code fallback} si no se halla. */
    public static int guestsOf(@Nullable String reservationCode, int fallback) {
        com.example.hotelgo.model.Reservation reservation = reservationCode != null
                ? com.example.hotelgo.data.ReservationRepository.findByCode(reservationCode) : null;
        if (reservation != null && reservation.getGuests() != null) {
            java.util.regex.Matcher digits = java.util.regex.Pattern.compile("\\d+").matcher(reservation.getGuests());
            if (digits.find()) {
                try {
                    return Math.max(1, Integer.parseInt(digits.group()));
                } catch (NumberFormatException ignored) {
                    // texto raro: se usa el valor de respaldo
                }
            }
        }
        return Math.max(1, fallback);
    }

    public void requestTaxi(Hotel hotel, Airport airport, @Nullable String notes, @Nullable String scheduledAt,
                            @Nullable String reservationCode) {
        com.example.hotelgo.model.Reservation reservation = reservationCode == null ? null
                : com.example.hotelgo.data.ReservationRepository.findByCode(reservationCode);
        requestTaxi(hotel, airport, notes, scheduledAt, reservationCode, false,
                guestsOf(reservationCode, com.example.hotelgo.client.SearchCriteria.getTotalGuests()),
                reservation != null ? reservation.getChildren()
                        : com.example.hotelgo.client.SearchCriteria.getChildren(),
                reservation != null ? reservation.getPets()
                        : com.example.hotelgo.client.SearchCriteria.getPets(),
                reservation != null && reservation.isAccessibleNeeded());
    }

    public void requestTaxi(Hotel hotel, Airport airport, @Nullable String notes, @Nullable String scheduledAt,
                            @Nullable String reservationCode, boolean pickup, int passengers, int children, int pets,
                            boolean accessible) {
        TaxiService newService = TaxiRepository.newService(hotel, airport, reservationCode);
        newService.setScheduledAt(scheduledAt);
        // Los pasajeros son los de la RESERVA ("2 huéspedes"), no los de la última búsqueda del cliente
        newService.setPassengerCount(passengers);
        newService.setChildrenCount(children);
        newService.setPetsCount(pets);
        newService.setPickup(pickup);
        newService.setAccessibleRequired(accessible);
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getPhotoUrl() != null) newService.setGuestPhotoUrl(user.getPhotoUrl().toString());
        newService.setGuestName(ProfileRepository.fullName(getApplication(), ProfileRepository.ROLE_CLIENT));
        com.example.hotelgo.model.Reservation reserva = reservationCode == null ? null
                : com.example.hotelgo.data.ReservationRepository.findByCode(reservationCode);
        com.example.hotelgo.model.HotelService transfer =
                com.example.hotelgo.data.HotelServiceRepository.transferForHotel(hotel.getId(), pickup);
        double costo = reserva == null ? com.example.hotelgo.data.Traslado.NO_DISPONIBLE
                : com.example.hotelgo.data.Traslado.costo(transfer, reserva.getTotal(),
                        hotel.getTaxiMinAmount());
        if (costo < 0) {
            message.setValue("Este hotel no ofrece ese traslado");
            return;
        }
        newService.setAmount(costo);
        service.setValue(newService); // la pantalla de seguimiento muestra "Buscando taxista…" mientras responde el servidor

        SolicitarViajeRequest request = new SolicitarViajeRequest();
        request.codigoReserva = newService.getCode();
        request.pasajero = newService.getGuestName();
        request.hotelId = (long) hotel.getId();
        request.hotelNombre = hotel.getName();
        request.hotelDireccion = hotel.getAddress();
        request.origenLatitud = hotel.getLatitude();
        request.origenLongitud = hotel.getLongitude();
        request.aeropuerto = airport.getName();
        request.fechaHoraProgramada = newService.getScheduledAt();
        request.pasajeroFotoUrl = newService.getGuestPhotoUrl();
        request.cantidadPasajeros = newService.getPassengerCount();
        request.cantidadNinos = newService.getChildrenCount();
        request.cantidadMascotas = newService.getPetsCount();
        request.sentido = pickup ? "AEROPUERTO_HOTEL" : "HOTEL_AEROPUERTO";
        request.requiereAccesible = accessible;
        if (notes != null && !notes.trim().isEmpty()) request.notas = notes.trim();
        if (airport.hasLocation()) {
            request.destinoLatitud = airport.getLatitude();
            request.destinoLongitud = airport.getLongitude();
        }

        executor.execute(() -> {
            try {
                Response<ViajeDto> response = api.solicitarViaje(request).execute();
                if (!response.isSuccessful() || response.body() == null) {
                    fail(newService, messageFor(response.code(), "No se pudo pedir el taxi"));
                    return;
                }
                // Un servidor sin actualizar ignora el sentido y crearía el viaje al revés: se anula
                if (pickup && response.body().sentido == null) {
                    if (response.body().id != null) api.cancelarViaje(response.body().id).execute();
                    fail(newService, "El servicio de taxis aún no permite traslados de llegada. Inténtalo más tarde.");
                    return;
                }
                ViajeMapper.aplicar(newService, response.body());
                if (newService.getServerId() != null) {
                    ClientTaxiPreferences.save(getApplication(), newService.getServerId(), newService.getCode());
                }
                service.postValue(newService);
                // Traslado pagado: se cobra solo cuando el servidor ya creó el viaje
                if (costo > 0 && com.example.hotelgo.data.Traslado.cobrado(reserva.getAdditionalServices(), pickup) == null) {
                    com.example.hotelgo.data.ReservationRepository.addService(reserva.getId(), 0,
                            com.example.hotelgo.data.Traslado.linea(pickup, costo), costo,
                            new com.example.hotelgo.data.ReservationRepository.OnServiceAdded() {
                                @Override public void onListo() { }
                                @Override public void onError(Exception e) {
                                    message.postValue("No se pudo cargar el traslado a tu cuenta: cancélalo y vuelve a pedirlo");
                                }
                            });
                }
                LogFirestore.evento(CuentaFirestore.ROL_CLIENTE, pickup ? "Pidió un traslado de llegada" : "Pidió un taxi al aeropuerto",
                        "Servicio de taxi de la reserva " + newService.getCode() + ".", "Taxi");
                startPolling();
            } catch (IOException e) {
                fail(newService, "Sin conexión con el servicio de taxis. Revisa tu internet e inténtalo de nuevo.");
            }
        });
    }

    // ───────────────────────── Restaurar al abrir la app ─────────────────────────

    public interface OnRestored {
        /** @param service null si no había viaje, ya no existe, o no se pudo consultar (se reintenta después) */
        void onResult(@Nullable TaxiService service);
    }

    /**
     * Si este celular tiene un serverId guardado, le pregunta a la API su estado actual (el servidor es la
     * única fuente de verdad) y restaura el seguimiento, el QR o la calificación según corresponda. Antes la
     * app no recordaba nada entre reinicios: un viaje en curso "desaparecía" hasta que el huésped volvía a
     * pedirlo.
     */
    public void restoreActiveTrip(OnRestored callback) {
        Long serverId = ClientTaxiPreferences.getServerId(getApplication());
        if (serverId == null) {
            callback.onResult(null);
            return;
        }
        executor.execute(() -> {
            try {
                Response<ViajeDto> response = api.obtenerViaje(serverId).execute();
                if (response.code() == 404) {
                    // El viaje ya no existe en el servidor: ahí sí no queda nada que restaurar
                    ClientTaxiPreferences.clear(getApplication());
                    postRestored(callback, null);
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    // Error del servidor (no de red): se deja el viaje local para reintentar más tarde
                    postRestored(callback, null);
                    return;
                }
                TaxiService restored = ViajeMapper.desdeDto(response.body());
                service.postValue(restored);
                if (TaxiService.CANCELADO.equals(restored.getStatus())) {
                    devolverCobro(restored);
                    ClientTaxiPreferences.clear(getApplication());
                } else if (!TaxiService.FINALIZADO.equals(restored.getStatus())) {
                    startPolling();
                }
                postRestored(callback, restored);
            } catch (IOException e) {
                // Sin red: NO se borra el viaje activo local, se reintenta la próxima vez que se abra la app
                postRestored(callback, null);
            }
        });
    }

    private void postRestored(OnRestored callback, @Nullable TaxiService result) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(result));
    }

    // ───────────────────────── Seguimiento ─────────────────────────

    private static void devolverCobro(TaxiService cancelled) {
        com.example.hotelgo.data.ReservationRepository.quitarTraslado(cancelled.getCode(), cancelled.isPickup());
    }

    private void startPolling() {
        stopPolling();
        pollTask = poller.scheduleWithFixedDelay(this::refresh, POLL_SECONDS, POLL_SECONDS, TimeUnit.SECONDS);
    }

    private void stopPolling() {
        if (pollTask != null) {
            pollTask.cancel(false);
            pollTask = null;
        }
    }

    /** Consulta el estado al servidor. Un fallo de red se ignora: se reintenta en el siguiente ciclo. */
    private void refresh() {
        TaxiService current = service.getValue();
        if (current == null || current.getServerId() == null) return;
        try {
            Response<ViajeDto> response = api.obtenerViaje(current.getServerId()).execute();
            if (response.code() == 404) {
                devolverCobro(current);
                stopPolling();
                ClientTaxiPreferences.clear(getApplication());
                message.postValue("Este servicio de taxi ya no existe");
                service.postValue(null);
                return;
            }
            if (!response.isSuccessful() || response.body() == null) return;

            String before = current.getStatus();
            boolean hadDriver = current.hasDriver();
            ViajeMapper.aplicar(current, response.body());
            service.postValue(current);
            notifyChanges(current, before, hadDriver);
            if (TaxiService.CANCELADO.equals(current.getStatus())) devolverCobro(current);
            if (TaxiService.FINALIZADO.equals(current.getStatus()) || TaxiService.CANCELADO.equals(current.getStatus())) {
                stopPolling();
            }
        } catch (IOException e) {
            // sin red: se vuelve a intentar en 5 s
        }
    }

    private void notifyChanges(TaxiService s, String statusBefore, boolean hadDriver) {
        if (!hadDriver && s.hasDriver()) {
            ClientNotifications.notify(getApplication(), AppNotification.TAXI,
                    "Taxista asignado: " + s.getDriverName(),
                    "Placa " + s.getPlate() + ". Entrégale el código QR al llegar a tu destino.");
        } else if (!statusBefore.equals(s.getStatus()) && TaxiService.EN_CAMINO.equals(s.getStatus())) {
            ClientNotifications.notify(getApplication(), AppNotification.TAXI,
                    "Tu taxista va en camino", s.getDriverName() + " se dirige a " + s.originName() + ".");
        }
    }

    // ───────────────────────── Cancelar ─────────────────────────

    /** Cancela el servicio (el servidor solo lo permite antes de que el taxista salga a recogerte). */
    public void cancelTaxi() {
        TaxiService current = service.getValue();
        if (current == null || current.getServerId() == null) {
            clear();
            return;
        }
        executor.execute(() -> {
            try {
                Response<ViajeDto> response = api.cancelarViaje(current.getServerId()).execute();
                if (!response.isSuccessful()) {
                    message.postValue(response.code() == 409
                            ? "El taxista ya salió a recogerte: ya no se puede cancelar"
                            : messageFor(response.code(), "No se pudo cancelar el servicio"));
                    return;
                }
                stopPolling();
                ClientTaxiPreferences.clear(getApplication());
                current.setStatus(TaxiService.CANCELADO);
                devolverCobro(current);
                service.postValue(current);
                LogFirestore.evento(CuentaFirestore.ROL_CLIENTE, "Canceló el taxi",
                        "Servicio de taxi " + current.getCode() + " cancelado.", "Taxi");
            } catch (IOException e) {
                message.postValue("Sin conexión: no se pudo cancelar el servicio");
            }
        });
    }

    // ───────────────────────── Calificar ─────────────────────────

    /** Envía la calificación del taxista al servidor (una vez por servicio). */
    public void rateDriver(int stars, @Nullable String comment) {
        TaxiService current = service.getValue();
        if (current == null || current.getDriverId() == null) return;
        executor.execute(() -> {
            try {
                Response<Void> response = api.calificarTaxista(current.getDriverId(),
                        new CalificacionRequest(stars, comment, current.ratingReference())).execute();
                // Calificado (o ya se había calificado antes): no queda nada pendiente que restaurar
                if (response.isSuccessful() || response.code() == 409) {
                    ClientTaxiPreferences.clear(getApplication());
                }
                toastOnMain(response.isSuccessful()
                        ? "¡Gracias por calificar a tu taxista!"
                        : (response.code() == 409 ? "Ya calificaste este servicio" : "No se pudo enviar tu calificación"));
            } catch (IOException e) {
                toastOnMain("Sin conexión: no se pudo enviar tu calificación");
            }
        });
    }

    public void clear() {
        stopPolling();
        ClientTaxiPreferences.clear(getApplication());
        service.setValue(null);
    }

    // ───────────────────────── Auxiliares ─────────────────────────

    /** La pantalla de calificación ya se cerró cuando llega la respuesta, así que el aviso va por el contexto de la app. */
    private void toastOnMain(String text) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(getApplication(), text, Toast.LENGTH_SHORT).show());
    }

    private void fail(TaxiService failed, String text) {
        stopPolling();
        message.postValue(text);
        if (service.getValue() == failed) service.postValue(null);
    }

    private static String messageFor(int httpCode, String fallback) {
        switch (httpCode) {
            case 401:
                return "Tu sesión venció. Cierra sesión y vuelve a entrar.";
            case 403:
                return "Tu cuenta no tiene permiso para pedir taxis";
            case 409:
                return "Ya tienes un servicio de taxi en curso para esta reserva";
            case 400:
                return "Los datos del pedido no son válidos";
            default:
                return fallback + " (código " + httpCode + ")";
        }
    }

    @Override
    protected void onCleared() {
        stopPolling();
        poller.shutdownNow();
        executor.shutdownNow();
    }
}
