package com.example.hotelgo.client;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.hotelgo.R;
import com.example.hotelgo.push.PushRegistrar;
import com.example.hotelgo.data.AddressRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

/**
 * Host Activity for the Cliente role: a single NavHostFragment driven by
 * nav_graph_client.xml, plus a BottomNavigationView that is only shown on
 * the four tab-root destinations (Home, Buscar, Reservas, Perfil).
 */

public class ClientActivity extends AppCompatActivity {

    /** SharedPreferences compartidas entre esta Activity y StorageFragment. */
    public static final String PREFS_NAME = "cliente_storage";
    public static final String KEY_ULTIMO_TEXTO = "ultimo_texto";
    public static final String KEY_APERTURAS = "aperturas";
    public static final String KEY_RESERVAS_TAB = "reservas_tab";

    /** Extra con el que las notificaciones del cliente piden abrir la bandeja. */
    public static final String EXTRA_OPEN_INBOX = "com.example.hotelgo.client.EXTRA_OPEN_INBOX";

    private static final String TAG = "ClientActivity";
    private static final int REQ_NOTIFICATIONS = 101;

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.homeFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.searchFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.reservationsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.profileFragment);
    }

    private static final String STATE_PERMISSION_ASKED = "permission_asked";

    private boolean permissionAsked = false;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Al rotar la pantalla la Activity se recrea: sin restaurar este flag se volvía a pedir el permiso
        permissionAsked = savedInstanceState != null && savedInstanceState.getBoolean(STATE_PERMISSION_ASKED, false);
        setContentView(R.layout.activity_client);
        EdgeToEdgeUtils.apply(this);
        ClientNotifications.createChannels(this);
        createNotificationChannel();
        HotelRepository.init(this);
        RoomRepository.initAdminRooms(this);
        PaymentRepository.init(this);
        AddressRepository.init(this);
        NotificationRepository.init(this); // también restaura las reservas guardadas
        CheckoutChargeRepository.init(this); // el checkout del cliente se agrega a la lista del admin
        registrarApertura(savedInstanceState);
        PushRegistrar.registrar(this); // asocia este celular a la cuenta para recibir los avisos del taxi
        if (savedInstanceState == null) {
            // Lab 6: sube las reservas a Firestore (set con el código como id: no se duplican)
            ReservaFirestore.guardarTodas(ReservationRepository.getAll());
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentClient);
        navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavClient);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
            bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);

            // Se pide el permiso de notificaciones al entrar al Home (ya con sesión iniciada)
            if (destination.getId() == R.id.homeFragment && !permissionAsked) {
                permissionAsked = true;
                askPermission();
            }
        });

        // Solo en el primer arranque: al rotar (o al restaurarse tras matar el proceso) el sistema vuelve a
        // entregar el intent original con el extra y la bandeja se reabriría sin que el usuario lo pida
        if (savedInstanceState == null) {
            handleNotificationIntent(getIntent());
        }
    }

    /** La Activity ya estaba abierta y el usuario tocó una notificación (launchMode singleTop). */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    /**
     * Abre la bandeja de notificaciones cuando el usuario toca una notificación del cliente.
     * - App ya abierta: la bandeja se apila sobre la pantalla actual, así "Atrás" vuelve a donde estaba.
     * - App abierta desde cero: no hay sesión previa, así que primero se entra al Home (como al iniciar sesión,
     *   sacando el Login de la pila) y encima la bandeja; "Atrás" lleva al Home y no al Login.
     */
    private void handleNotificationIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_INBOX, false)) return;
        intent.removeExtra(EXTRA_OPEN_INBOX); // se atiende una sola vez

        NavDestination current = navController.getCurrentDestination();
        if (current != null && current.getId() == R.id.notificationsFragment) return;
        if (current != null && (current.getId() == R.id.loginFragment || current.getId() == R.id.registerFragment)) {
            navController.navigate(R.id.homeFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.loginFragment, true).build());
        }
        navController.navigate(R.id.notificationsFragment);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_PERMISSION_ASKED, permissionAsked);
    }

    /**
     * Incrementa el contador de aperturas. Se omite al recrear la Activity (p. ej. al rotar)
     * para que cuente aperturas reales y no cambios de configuración.
     */
    private void registrarApertura(Bundle savedInstanceState) {
        if (savedInstanceState != null) return;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int aperturas = prefs.getInt(KEY_APERTURAS, 0) + 1;
        prefs.edit().putInt(KEY_APERTURAS, aperturas).apply();
        Log.d(TAG, "Aperturas del rol cliente: " + aperturas);
    }

    /** Canal de la clase (Lab 5). Recrearlo en cada apertura es seguro. */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    ClientNotifications.CHANNEL_DEFAULT_PRI, "Canal notificaciones default",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Avisos generales del cliente, como archivos guardados");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    /** Flujo de clase: verificar → pedir con código 101 → onRequestPermissionsResult. */
    private void askPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_DENIED) {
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
            // Denegado una vez: se puede volver a pedir en el próximo ingreso
            Log.w(TAG, "Permiso de notificaciones denegado");
            Toast.makeText(this, "Sin notificaciones no recibirás avisos de tus reservas y archivos",
                    Toast.LENGTH_LONG).show();
        } else {
            // Denegado permanentemente: guiar a los ajustes del sistema
            Log.w(TAG, "Permiso de notificaciones denegado permanentemente");
            new AlertDialog.Builder(this)
                    .setTitle("Activar notificaciones")
                    .setMessage("El permiso está bloqueado. Actívalo en Ajustes para recibir "
                            + "avisos de tus reservas, cobros y archivos guardados.")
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
