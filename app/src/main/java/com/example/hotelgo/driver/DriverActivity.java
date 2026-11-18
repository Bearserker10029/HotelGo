package com.example.hotelgo.driver;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.R;
import com.example.hotelgo.push.PushRegistrar;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.ViajeDto;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Response;

/**
 * Host Activity for the Taxista (Driver) role.
 */
public class DriverActivity extends AppCompatActivity {

    private static final String TAG = "DriverActivity";
    private static final int REQ_NOTIFICATIONS = 101;

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.driverHomeFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverActiveTripFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverHistoryFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverProfileFragment);
    }

    private boolean askedBefore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.example.hotelgo.auth.SessionGuard.verificar(this, com.example.hotelgo.firestore.CuentaFirestore.ROL_TAXISTA);
        setContentView(R.layout.activity_driver);
        EdgeToEdgeUtils.apply(this);

        // Lab 5: canal de notificaciones del taxista
        DriverNotifications.createChannel(this);
        PushRegistrar.registrar(this); // asocia este celular a la cuenta para recibir las solicitudes de viaje

        // Al rotar no se vuelve a pedir (ni a mostrar el diálogo de Ajustes)
        if (savedInstanceState == null) {
            askNotificationPermission();
            // El estado "en línea" se restaura de SharedPreferences: el Worker también debe quedar programado
            if (DriverPreferences.isOnline(this)) {
                NewTripWorker.scheduleIfAbsent(this);
            }
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentDriver);
        NavController navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavDriver);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
            bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
        });

        if (savedInstanceState == null) {
            checkActiveTripOnStartup(bottomNav);
        }
    }

    /**
     * Consulta GET /api/viajes al abrir la app: si el taxista tiene algún viaje con estado
     * ASIGNADO, EN_CAMINO o EN_TRASLADO, lo guarda y abre directamente ActiveTripFragment.
     */
    private void checkActiveTripOnStartup(BottomNavigationView bottomNav) {
        ((ApplicationThreads) getApplication()).executorService.execute(() -> {
            try {
                Response<List<ViajeDto>> response = ApiClient.taxiApi()
                        .listarViajes(null, null)
                        .execute();
                if (!response.isSuccessful() || response.body() == null) return;
                ViajeDto enCurso = null;
                for (ViajeDto dto : response.body()) {
                    if ("ASIGNADO".equals(dto.estado)
                            || "EN_CAMINO".equals(dto.estado)
                            || "EN_TRASLADO".equals(dto.estado)) {
                        enCurso = dto;
                        break;
                    }
                }
                final ViajeDto activo = enCurso;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (activo != null) {
                        DriverPreferences.saveActiveTrip(this, activo);
                        bottomNav.setSelectedItemId(R.id.driverActiveTripFragment);
                    } else if (DriverPreferences.hasActiveTrip(this)) {
                        DriverPreferences.clearActiveTrip(this);
                    }
                });
            } catch (IOException e) {
                Log.w(TAG, "No se pudo verificar viaje en curso al iniciar: " + e.getMessage());
            }
        });
    }

    /** Flujo de clase: verificar → pedir con código 101 → onRequestPermissionsResult. */
    public void askNotificationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            askedBefore = DriverPreferences.get(this, DriverPreferences.KEY_NOTIF_ASKED, false);
            DriverPreferences.set(this, DriverPreferences.KEY_NOTIF_ASKED, true);
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // grantResults vacío = el diálogo se interrumpió (p. ej. rotación); no es una denegación
        if (requestCode != REQ_NOTIFICATIONS || grantResults.length == 0) return;

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permiso de notificaciones concedido");
            return;
        }

        // Sin "rationale" en el PRIMER pedido = el usuario cerró el diálogo, no que esté bloqueado
        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.POST_NOTIFICATIONS) || !askedBefore) {
            // Denegado una vez: se puede volver a pedir en el próximo ingreso
            Toast.makeText(this, "Sin notificaciones no recibirás las alertas de nuevos viajes",
                    Toast.LENGTH_LONG).show();
        } else {
            // Denegado permanentemente: guiar a los ajustes del sistema
            new AlertDialog.Builder(this)
                    .setTitle("Activar notificaciones")
                    .setMessage("El permiso está bloqueado. Actívalo en Ajustes para recibir "
                            + "las alertas de nuevos viajes.")
                    .setPositiveButton("Abrir ajustes", (d, w) -> {
                        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        startActivity(intent);
                    })
                    .setNegativeButton("Ahora no", null)
                    .show();
        }
    }
}
