package com.example.hotelgo.admin;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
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
import com.example.hotelgo.admin.fragments.AdminCheckoutChargeFragment;
import com.example.hotelgo.client.fragments.ChatFragment;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.firestore.HabitacionFirestore;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashSet;
import java.util.Set;

/**
 * Host Activity for the Admin role.
 */
public class AdminActivity extends AppCompatActivity {

    public static final String EXTRA_CHECKOUT_ID = "com.example.hotelgo.admin.EXTRA_CHECKOUT_ID";
    public static final String EXTRA_CHAT_CODE = "com.example.hotelgo.admin.EXTRA_CHAT_CODE";
    public static final String EXTRA_CHAT_TITLE = "com.example.hotelgo.admin.EXTRA_CHAT_TITLE";

    private static final int REQ_NOTIFICATIONS = 101;
    private static final String TAG = "AdminActivity";

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.adminDashboardFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.adminBookingsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.adminCheckinFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.adminRoomsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.adminHotelFragment);
    }

    private NavController navController;
    private ListenerRegistration chatsListener;
    private final Set<String> chatsAvisados = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Lab 5: restaurar el inventario guardado ANTES de que cualquier pantalla lo consulte
        RoomRepository.initAdminRooms(this);
        AdminHotelRepository.initServices(this);
        AdminHotelRepository.initLocation(this);
        CheckoutChargeRepository.init(this);
        ReservationRepository.init(this);

        setContentView(R.layout.activity_admin);
        EdgeToEdgeUtils.apply(this);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentAdmin);
        navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavAdmin);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
            bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
        });

        // Lab 5: canales de notificación del administrador
        AdminNotifications.createChannels(this);

        // Solo en el primer arranque: al rotar no cuenta como apertura, no se vuelve a pedir el permiso
        // y no se reabre la pantalla de la notificación (el NavController ya restauró su pila)
        if (savedInstanceState == null) {
            // Lab 6: el inventario de habitaciones se sube a Firestore (set: no se duplica al reabrir)
            HabitacionFirestore.guardarTodas(RoomRepository.getAdminRooms());
            restoreSession();
            askNotificationPermission();
            handleNotificationIntent(getIntent());
        }
    }

    /** Restaura la sesión del administrador; en el primer ingreso la guarda. */
    private void restoreSession() {
        Hotel hotel = AdminHotelRepository.getHotel();
        if (AdminSession.getOpenCount(this) == 0) {
            AdminSession.saveSession(this, hotel.getName(), hotel.getId());
        }
        int opens = AdminSession.incrementAndGetOpenCount(this);
        Log.d(TAG, "Sesión restaurada: rol=" + AdminSession.getRole(this)
                + ", hotel=" + AdminSession.getHotelName(this, hotel.getName())
                + " (id=" + AdminSession.getHotelId(this, hotel.getId()) + ")"
                + ", aperturas=" + opens);
    }

    /** Flujo de clase: verificar → pedir con código 101 → onRequestPermissionsResult. */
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
            // Denegado una vez: se puede volver a pedir en el próximo ingreso
            Toast.makeText(this, "Sin notificaciones no recibirás las alertas de checkout",
                    Toast.LENGTH_LONG).show();
        } else {
            // Denegado permanentemente: guiar a los ajustes del sistema
            new AlertDialog.Builder(this)
                    .setTitle("Activar notificaciones")
                    .setMessage("El permiso está bloqueado. Actívalo en Ajustes para recibir "
                            + "las alertas de operación del hotel.")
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

    /** Una notificación presionada abre la pantalla de cobro de ESE checkout o el chat. */
    private void handleNotificationIntent(Intent intent) {
        if (intent == null) return;
        int checkoutId = intent.getIntExtra(EXTRA_CHECKOUT_ID, -1);
        // Se atiende una sola vez
        intent.removeExtra(EXTRA_CHECKOUT_ID);
        if (checkoutId != -1) {
            Bundle args = new Bundle();
            args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, checkoutId);
            navController.navigate(R.id.adminCheckoutChargeFragment, args);
            return;
        }
        String chatCode = intent.getStringExtra(EXTRA_CHAT_CODE);
        intent.removeExtra(EXTRA_CHAT_CODE);
        if (chatCode != null) {
            Bundle args = new Bundle();
            args.putString(ChatFragment.ARG_RESERVATION_CODE, chatCode);
            args.putString(ChatFragment.ARG_VIEWER, ChatMessage.FROM_HOTEL);
            args.putString(ChatFragment.ARG_TITLE,
                    intent.getStringExtra(EXTRA_CHAT_TITLE) != null
                            ? intent.getStringExtra(EXTRA_CHAT_TITLE) : "Cliente");
            navController.navigate(R.id.adminChatFragment, args);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Lab 6: el asistente virtual derivó una consulta → alerta al encargado, esté el cliente en otro celular o no.
        // Un mismo chat avisa una sola vez hasta que se atienda (la notificación usa el mismo id y se reemplaza).
        chatsListener = ChatFirestore.escucharChats((codigo, chat) -> {
            ChatRepository.setEstado(codigo, chat);
            if (!chat.isRequiereAtencion()) {
                chatsAvisados.remove(codigo);
            } else if (chatsAvisados.add(codigo)) {
                AdminNotifications.notifyChatEscalated(this,
                        chat.getHuesped() != null ? chat.getHuesped() : "Un cliente", codigo, "consulta derivada");
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (chatsListener != null) chatsListener.remove();
        chatsListener = null;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }
}
