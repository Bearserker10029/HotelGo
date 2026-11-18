package com.example.hotelgo.data;

import android.os.Handler;
import android.os.Looper;

import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.CambiarEstadoTaxistaRequest;
import com.example.hotelgo.network.dto.TaxistaDto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * Gestión de taxistas del superadmin SOLO a través de la API REST de la web (la app nunca toca su base de datos):
 * GET /api/taxistas para listarlos y PATCH /api/taxistas/{id}/estado para habilitarlos o deshabilitarlos.
 * Si la API no responde se informa con un mensaje y el resto de la app sigue funcionando.
 */
public final class TaxistaAdminRepository {

    public interface OnLista {
        void onResultado(List<TaxistaDto> taxistas);

        void onError(String mensaje);
    }

    public interface OnCambio {
        void onResultado(boolean ok, String mensaje);
    }

    private static final ExecutorService red = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());

    private TaxistaAdminRepository() {
    }

    public interface OnTelefono {
        void onResultado(String telefono);
    }

    /** Teléfono de un taxista según su perfil en la web (GET /api/taxistas/{id}); null si no se pudo obtener. */
    public static void telefonoDe(long taxistaId, OnTelefono callback) {
        red.execute(() -> {
            String telefono = null;
            try {
                Response<TaxistaDto> r = ApiClient.taxiApi().obtenerTaxista(taxistaId).execute();
                if (r.isSuccessful() && r.body() != null) telefono = r.body().telefono;
            } catch (IOException ignored) {
                // sin conexión: se avisa que no hay teléfono
            }
            String resultado = telefono;
            main.post(() -> callback.onResultado(resultado));
        });
    }

    public static void listar(OnLista callback) {
        red.execute(() -> {
            try {
                Response<List<TaxistaDto>> r = ApiClient.taxiApi().listarTaxistas().execute();
                if (r.isSuccessful() && r.body() != null) {
                    List<TaxistaDto> lista = new ArrayList<>(r.body());
                    main.post(() -> callback.onResultado(lista));
                } else {
                    String msg = mensajeDe(r.code());
                    main.post(() -> callback.onError(msg));
                }
            } catch (IOException e) {
                main.post(() -> callback.onError("Sin conexión con el servicio de taxistas."));
            }
        });
    }

    public static void cambiarEstado(long taxistaId, boolean habilitar, OnCambio callback) {
        red.execute(() -> {
            try {
                Response<TaxistaDto> r = ApiClient.taxiApi()
                        .cambiarEstadoTaxista(taxistaId,
                                new CambiarEstadoTaxistaRequest(habilitar ? "HABILITADO" : "DESHABILITADO"))
                        .execute();
                String msg = r.isSuccessful() ? null : mensajeDe(r.code());
                main.post(() -> callback.onResultado(r.isSuccessful(), msg));
            } catch (IOException e) {
                main.post(() -> callback.onResultado(false, "Sin conexión con el servicio de taxistas."));
            }
        });
    }

    private static String mensajeDe(int code) {
        if (code == 401 || code == 403) {
            return "El servicio de taxistas no reconoce esta cuenta como superadministrador (código " + code + ").";
        }
        return "El servicio de taxistas respondió con un error (código " + code + ").";
    }
}
