package com.example.hotelgo.admin;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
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
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.UsuarioDto;
import com.example.hotelgo.firestore.HabitacionFirestore;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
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
    /** Último mensaje de cliente ya avisado por chat, y desde cuándo se escuchan (para no avisar del historial). */
    private final java.util.Map<String, Long> mensajesAvisados = new java.util.HashMap<>();
    private final long inicioChats = System.currentTimeMillis();
    /** Reservas pendientes en la última carga (-1 = todavía no cargó: la primera carga no avisa). */
    private int pendientesConocidas = -1;
    private final Runnable alCambiarReservas = this::avisarReservasPendientes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Restaura el inventario y los datos remotos antes de abrir las pantallas.
        HotelRepository.init(this);
        RoomRepository.initAdminRooms(this);
        AdminHotelRepository.initServices(this);
        AdminHotelRepository.initLocation(this);
        CheckoutChargeRepository.init(this);
        ReservationRepository.init(this);
        // El hotel de este admin: el guardado se usa de inmediato; luego se confirma con Firestore
        String asignado = AdminSession.getAssignedHotelName(this);
        if (asignado != null) AdminHotelRepository.setAssignedHotelName(asignado);
        HotelRepository.addListener(onHotelsChanged);
        resolverHotelAsignado();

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

    /** Restaura la sesión del administrador (el hotel lo guarda onHotelKnown). */
    private void restoreSession() {
        int opens = AdminSession.incrementAndGetOpenCount(this);
        Log.d(TAG, "Sesión restaurada: rol=" + AdminSession.getRole(this)
                + ", hotelId=" + AdminSession.getHotelId(this, 0)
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

    // ───────────── Hotel asignado y datos de ESE hotel ─────────────

    private static final String PREFS_SYNC = "admin_sync";
    private static final String KEY_CHECKOUTS_AVISADOS = "checkouts_avisados";
    private boolean started;
    private ListenerRegistration checkoutsListener;

    /** Los hoteles llegan de Firestore después de abrir: recién ahí puede conocerse el id del hotel. */
    private final Runnable onHotelsChanged = this::onHotelKnown;

    /**
     * cuentas/{uid}.usuarioId → usuarios/{id}.hotelAsignado: el hotel que el superadmin le asignó. Antes se
     * tomaba el primer hotel de la lista, así que todos los admins administraban el mismo hotel.
     */
    private void resolverHotelAsignado() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            onHotelKnown();
            return;
        }
        CuentaFirestore.obtener(user.getUid(), new CuentaFirestore.OnCuenta() {
            @Override public void onResultado(CuentaDto cuenta) {
                if (cuenta == null || cuenta.getUsuarioId() == 0) return;
                CuentaFirestore.obtenerAdmin(cuenta.getUsuarioId(), new CuentaFirestore.OnAdmin() {
                    @Override public void onResultado(UsuarioDto admin) {
                        if (admin == null || admin.getHotelAsignado() == null) {
                            Log.w(TAG, "El superadmin aún no asignó un hotel a esta cuenta");
                            return;
                        }
                        AdminSession.saveAssignedHotelName(AdminActivity.this, admin.getHotelAsignado());
                        AdminHotelRepository.setAssignedHotelName(admin.getHotelAsignado());
                        onHotelKnown();
                    }
                    @Override public void onError(Exception e) { Log.w(TAG, "No se pudo leer el admin", e); }
                });
            }
            @Override public void onError(Exception e) { Log.w(TAG, "No se pudo leer la cuenta", e); }
        });
        onHotelKnown();
    }

    /** Con el hotel conocido se escuchan sus reservas, chats y checkouts (solo los de este hotel). */
    private void onHotelKnown() {
        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) return;
        if (AdminSession.getHotelId(this, 0) != hotel.getId()) {
            AdminSession.saveSession(this, hotel.getName(), hotel.getId());
        }
        BookingRepository.listen(hotel.getId());
        AdminHotelRepository.syncServicesWithHotel(); // publica o recupera los servicios del hotel (ver el método)
        if (started) startHotelListeners(hotel.getId());
    }

    private void startHotelListeners(int hotelId) {
        if (chatsListener == null) {
            // Lab 6: el asistente virtual derivó una consulta → alerta al encargado, esté el cliente en otro celular o no.
            // Un mismo chat avisa una sola vez hasta que se atienda (la notificación usa el mismo id y se reemplaza).
            chatsListener = ChatFirestore.escucharChats(hotelId, this::onChat);
        }
        if (checkoutsListener == null) {
            // Un cliente hizo checkout (desde su celular): alerta para cobrar, una sola vez por reserva
            checkoutsListener = CheckoutFirestore.escucharDelHotel(hotelId, (codigo, dto) -> {
                CheckoutChargeRepository.syncFromFirestore(dto);
                if (dto.isCobrado() || !marcarCheckoutAvisado(codigo)) return;
                PendingCheckout checkout = CheckoutChargeRepository.findByCode(codigo);
                if (checkout != null) AdminNotifications.notifyCheckoutAlert(this, checkout);
            });
        }
    }

    private boolean marcarCheckoutAvisado(String codigo) {
        SharedPreferences prefs = getSharedPreferences(PREFS_SYNC, MODE_PRIVATE);
        Set<String> avisados = new HashSet<>(prefs.getStringSet(KEY_CHECKOUTS_AVISADOS, new HashSet<>()));
        if (!avisados.add(codigo)) return false;
        prefs.edit().putStringSet(KEY_CHECKOUTS_AVISADOS, avisados).apply();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        HotelRepository.removeListener(onHotelsChanged);
        if (isFinishing()) BookingRepository.stop();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        // Si las reservas ya estaban cargadas, esa es la cantidad de partida; si no, la primera carga no avisa
        pendientesConocidas = BookingRepository.getAll().isEmpty() ? -1 : contarPendientes();
        BookingRepository.addListener(alCambiarReservas); // reserva nueva por confirmar → aviso al admin
        int hotelId = AdminHotelRepository.getHotelId();
        if (hotelId != 0) startHotelListeners(hotelId);
    }

    private void onChat(String codigo, ChatDto chat) {
        ChatRepository.setEstado(codigo, chat);
        if (!chat.isRequiereAtencion()) {
            chatsAvisados.remove(codigo);
        } else if (chatsAvisados.add(codigo)) {
            AdminNotifications.notifyChatEscalated(this,
                    chat.getHuesped() != null ? chat.getHuesped() : "Un cliente", codigo, "consulta derivada");
        }
        avisarMensajeDelCliente(codigo, chat);
    }

    /**
     * Un cliente escribió mientras atiende una persona del hotel: el aviso llega a ESTE celular (el del admin).
     * Antes lo disparaba el celular del cliente, así que el admin nunca se enteraba. No se avisa de mensajes
     * anteriores a esta sesión ni del chat que el admin ya tiene abierto.
     */
    private void avisarMensajeDelCliente(String codigo, ChatDto chat) {
        boolean escribioElCliente = ChatMessage.FROM_CLIENT.equals(chat.getUltimoEmisor());
        boolean atiendePersona = ChatDto.ESTADO_HUMANO.equals(chat.getEstado());
        if (!escribioElCliente || !atiendePersona || chat.getActualizadoEn() <= inicioChats) return;
        if (codigo.equals(com.example.hotelgo.client.fragments.ChatFragment.abierto())) return;
        Long ultimo = mensajesAvisados.get(codigo);
        if (ultimo != null && chat.getActualizadoEn() <= ultimo) return;
        mensajesAvisados.put(codigo, chat.getActualizadoEn());
        AdminNotifications.notifyNewChatMessage(this,
                chat.getHuesped() != null ? chat.getHuesped() : "Un cliente", codigo);
    }

    /** Avisa cuando llega una reserva nueva por confirmar (la primera carga solo fija la cantidad de partida). */
    private void avisarReservasPendientes() {
        int pendientes = contarPendientes();
        int antes = pendientesConocidas;
        pendientesConocidas = pendientes;
        if (antes >= 0 && pendientes > antes) AdminNotifications.notifyPendingReservations(this, pendientes);
    }

    private static int contarPendientes() {
        int pendientes = 0;
        for (com.example.hotelgo.model.Booking b : BookingRepository.getAll()) {
            if (BookingRepository.PENDING.equals(b.getEstado())) pendientes++;
        }
        return pendientes;
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        BookingRepository.removeListener(alCambiarReservas);
        if (chatsListener != null) chatsListener.remove();
        if (checkoutsListener != null) checkoutsListener.remove();
        chatsListener = null;
        checkoutsListener = null;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }
}
