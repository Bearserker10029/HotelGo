package com.example.hotelgo.superadmin;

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

import com.example.hotelgo.R;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

public class SuperadminActivity extends AppCompatActivity {

    private static final String TAG = "SuperadminActivity";
    private static final int REQ_NOTIFICATIONS = 101;

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.superadminDashboardFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminHotelsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminUsersFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminLogsFragment);
    }

    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_superadmin);
        EdgeToEdgeUtils.apply(this);

        // 1. Inicializar caché interna de hoteles
        SuperadminHotelRepository.init(this);

        // 2. Canales de notificación
        SuperadminNotifications.createChannels(this);

        // 3. Restaurar sesión (contador de aperturas)
        int opens = SuperadminSession.incrementAndGetOpenCount(this);
        Log.d(TAG, "Sesión Superadmin restaurada. Aperturas: " + opens);

        // 4. Controlador de navegación y BottomNav
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentSuperadmin);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();

            BottomNavigationView bottomNav = findViewById(R.id.bottomNavSuperadmin);
            NavigationUI.setupWithNavController(bottomNav, navController);
            EdgeToEdgeUtils.applyBottomInset(bottomNav);

            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
                bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
                if (isTabRoot) {
                    SuperadminSession.saveLastTab(this, destination.getId());
                }
            });

            // Restaurar última pestaña navegada
            int lastTabId = SuperadminSession.getLastTab(this, R.id.superadminDashboardFragment);
            if (lastTabId != R.id.superadminDashboardFragment) {
                bottomNav.setSelectedItemId(lastTabId);
            }
        }

        // 5. Pedir permiso de notificaciones (código 101)
        askNotificationPermission();
    }

    private void askNotificationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_NOTIFICATIONS) return;

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permiso de notificaciones concedido");
            return;
        }

        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.POST_NOTIFICATIONS)) {
            // Denegado una vez
            Toast.makeText(this, "Sin notificaciones no recibirás las alertas de registro y estado de cuentas",
                    Toast.LENGTH_LONG).show();
        } else {
            // Denegado permanentemente: abrir Ajustes
            new AlertDialog.Builder(this)
                    .setTitle("Activar notificaciones")
                    .setMessage("El permiso está bloqueado. Actívalo en Ajustes para recibir las alertas de gestión del sistema.")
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