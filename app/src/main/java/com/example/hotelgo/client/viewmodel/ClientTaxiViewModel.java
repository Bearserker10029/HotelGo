package com.example.hotelgo.client.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.firestore.ViajeFirestore;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servicio de taxi activo del cliente. Se obtiene con alcance de Activity para que
 * Seguimiento, QR y Calificación compartan el mismo estado.
 * Mientras no exista la API REST, un hilo simula el avance de estados.
 */
public class ClientTaxiViewModel extends AndroidViewModel {

    private final MutableLiveData<TaxiService> service = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean scanPending = false;

    public ClientTaxiViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<TaxiService> getService() {
        return service;
    }

    public void requestTaxi(Hotel hotel, Airport airport) {
        TaxiService newService = TaxiRepository.newService(hotel, airport);
        newService.setGuestName(ProfileRepository.fullName(getApplication(), ProfileRepository.ROLE_CLIENT));
        scanPending = false;
        service.setValue(newService);
        // Lab 6: el pedido queda en Firestore como SOLICITADO; el taxista lo verá en su lista de disponibles
        ViajeFirestore.guardar(newService);

        executor.execute(() -> {
            if (!pause(3000)) return; // buscando taxista
            TaxiRepository.assignDriver(newService);
            newService.setEtaMinutes(8);
            update(newService, TaxiService.ASIGNADO);
            ClientNotifications.notify(getApplication(), AppNotification.TAXI,
                    "Taxista asignado: " + newService.getDriverName(),
                    newService.getVehicle() + " • " + newService.getPlate()
                            + ". El hotel te envió el código QR del servicio.");

            if (!pause(4000)) return;
            newService.setEtaMinutes(4);
            update(newService, TaxiService.EN_CAMINO);

            if (!pause(5000)) return;
            newService.setEtaMinutes(15);
            update(newService, TaxiService.EN_TRASLADO);
        });
    }

    /** FINALIZADO lo registra el taxista al leer el QR; aquí se simula esa lectura. */
    public void simulateQrScan() {
        TaxiService current = service.getValue();
        if (current == null || !TaxiService.EN_TRASLADO.equals(current.getStatus()) || scanPending) return;
        scanPending = true;
        executor.execute(() -> {
            if (!pause(5000)) return;
            update(current, TaxiService.FINALIZADO);
        });
    }

    public void clear() {
        service.setValue(null);
    }

    private void update(TaxiService s, String status) {
        s.setStatus(status);
        service.postValue(s);
    }

    private boolean pause(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    protected void onCleared() {
        executor.shutdownNow();
    }
}
