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
import com.example.hotelgo.data.SuperadminReservationRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.superadmin.fragments.SuperadminUserDetailsFragment;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class SuperadminActivity extends AppCompatActivity {

    private static final String TAG = "SuperadminActivity";
    private static final int REQ_NOTIFICATIONS = 101;

    // Pestañas en el orden del menú inferior; en SharedPreferences se guarda la posición, no el R.id.
    // Sistema es un host con ViewPager2 (Resumen y Logs); el bottom nav solo se ve en estas raíces
    private static final int[] TABS = {
            R.id.superadminDashboardFragment,
            R.id.superadminHotelsFragment,
            R.id.superadminUsersFragment,
            R.id.superadminProfileFragment
    };

    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.example.hotelgo.auth.SessionGuard.verificar(this, com.example.hotelgo.firestore.CuentaFirestore.ROL_SUPERADMIN);
        setContentView(R.layout.activity_superadmin);
        EdgeToEdgeUtils.apply(this);

        // 1. Caché interna de hoteles (solo respaldo) y cambios guardados de usuarios
        SuperadminHotelRepository.init(this);
        UserRepository.init(this);
        // Firestore es la fuente principal de "hoteles": ya no se vuelve a subir la lista local al abrir,
        // porque eso pisaba los cambios que hubiera hecho el admin del hotel (dirección, fotos, políticas...)
        SuperadminHotelRepository.listen();
        // Reservas de todos los hoteles en tiempo real (las mismas que crean los clientes)
        SuperadminReservationRepository.listen();

        // 2. Canales de notificación
        SuperadminNotifications.createChannels(this);

        // 3. Restaurar sesión (contador de aperturas; una rotación no cuenta como apertura)
        if (savedInstanceState == null) {
            int opens = SuperadminSession.incrementAndGetOpenCount(this);
            Log.d(TAG, "Sesión Superadmin restaurada. Aperturas: " + opens);
        }

        // 4. Controlador de navegación y BottomNav
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentSuperadmin);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();

            BottomNavigationView bottomNav = findViewById(R.id.bottomNavSuperadmin);
            NavigationUI.setupWithNavController(bottomNav, navController);
            EdgeToEdgeUtils.applyBottomInset(bottomNav);

            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int tab = tabIndexOf(destination.getId());
                bottomNav.setVisibility(tab >= 0 ? View.VISIBLE : View.GONE);
                if (tab >= 0) {
                    SuperadminSession.saveLastTab(this, tab);
                }
            });

            // Solo en el primer arranque: al rotar, el NavController ya restauró su pila
            if (savedInstanceState == null) {
                // Restaurar última pestaña navegada
                int lastTab = SuperadminSession.getLastTab(this);
                if (lastTab > 0 && lastTab < TABS.length) {
                    bottomNav.setSelectedItemId(TABS[lastTab]);
                }
                // Si se abrió tocando una notificación, ir a la pantalla que corresponde
                handleNotificationIntent(getIntent());
            }
        }

        // 5. Pedir permiso de notificaciones (código 101), no de nuevo en cada rotación
        if (savedInstanceState == null) {
            askNotificationPermission();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    /** Notificación de hotel registrado → Hoteles; de usuario suspendido/activado → detalle del usuario. */
    private void handleNotificationIntent(Intent intent) {
        if (intent == null || navController == null) return;
        String destino = intent.getStringExtra(SuperadminNotifications.EXTRA_DESTINO);
        if (destino == null) return;
        intent.removeExtra(SuperadminNotifications.EXTRA_DESTINO);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavSuperadmin);
        if (SuperadminNotifications.DESTINO_HOTELES.equals(destino)) {
            bottomNav.setSelectedItemId(R.id.superadminHotelsFragment);
        } else if (SuperadminNotifications.DESTINO_USUARIO.equals(destino)) {
            int userId = intent.getIntExtra(SuperadminNotifications.EXTRA_USER_ID, -1);
            bottomNav.setSelectedItemId(R.id.superadminUsersFragment);
            if (userId > 0) {
                navController.navigate(R.id.superadminUserDetailsFragment,
                        SuperadminUserDetailsFragment.args(userId));
            }
        }
    }

    private static int tabIndexOf(int destinationId) {
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i] == destinationId) return i;
        }
        return -1;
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
        // grantResults vacío = el diálogo se interrumpió (p. ej. rotación); no es una denegación
        if (requestCode != REQ_NOTIFICATIONS || grantResults.length == 0) return;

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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) SuperadminReservationRepository.stop();
    }
}
