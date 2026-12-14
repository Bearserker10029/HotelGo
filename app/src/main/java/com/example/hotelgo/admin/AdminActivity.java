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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.example.hotelgo.auth.SessionGuard.verificar(this, CuentaFirestore.ROL_ADMIN);

        // Restaura el inventario y los datos remotos antes de abrir las pantallas.
        HotelRepository.init(this);
        RoomRepository.initAdminRooms(this);
        com.example.hotelgo.data.HotelServiceRepository.init(this);
        com.example.hotelgo.data.HotelPhotoRepository.init(this);
        com.example.hotelgo.data.NearbyPlaceRepository.init(this);
        com.example.hotelgo.data.ReviewRepository.init(); // reseñas del hotel para las estadísticas
        AdminHotelRepository.initServices(this);
        AdminHotelRepository.initLocation(this);
        CheckoutChargeRepository.init(this);
        ReservationRepository.init(this);
        // El hotel de este admin: el guardado se usa de inmediato; luego se confirma con Firestore
        int asignadoId = AdminSession.getAssignedHotelId(this, 0);
        if (asignadoId > 0) AdminHotelRepository.setAssignedHotelId(asignadoId);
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
    /** usuarios/{id} de este admin si su documento aún no tiene hotelAsignadoId (0 = nada por migrar). */
    private int usuarioIdPorMigrar;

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
                        if (admin == null || (admin.getHotelAsignadoId() == 0 && admin.getHotelAsignado() == null)) {
                            Log.w(TAG, "El superadmin aún no asignó un hotel a esta cuenta");
                            return;
                        }
                        if (admin.getHotelAsignadoId() > 0) {
                            AdminSession.saveAssignedHotelId(AdminActivity.this, admin.getHotelAsignadoId());
                            AdminHotelRepository.setAssignedHotelId(admin.getHotelAsignadoId());
                        } else {
                            // Documento de antes de hotelAsignadoId: se resuelve por nombre mientras el
                            // superadmin no vuelva a abrir "Usuarios" (ahí se completa el id; ver
                            // UserRepository.syncAdminsFromFirestore). Este celular NO puede escribir
                            // hotelAsignadoId: las reglas de Firestore solo dejan tocar ese campo al superadmin,
                            // para que un admin no pueda auto-asignarse el hotel de otro.
                            AdminSession.saveAssignedHotelName(AdminActivity.this, admin.getHotelAsignado());
                            AdminHotelRepository.setAssignedHotelName(admin.getHotelAsignado());
                            // Sin hotelAsignadoId las reglas rechazan servicios, habitaciones y fotos de este
                            // hotel: en cuanto se conozca el hotel se completa el id (las reglas solo lo permiten
                            // con el hotel cuyo nombre coincide con el asignado por el superadmin)
                            usuarioIdPorMigrar = admin.getId();
                        }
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
        if (usuarioIdPorMigrar > 0) {
            com.example.hotelgo.firestore.UsuarioFirestore.migrarHotelId(usuarioIdPorMigrar, hotel.getId());
            AdminHotelRepository.setAssignedHotelId(hotel.getId());
            AdminSession.saveAssignedHotelId(this, hotel.getId());
            usuarioIdPorMigrar = 0;
        }
        BookingRepository.addListener(alCambiarReservas);
        com.example.hotelgo.data.ServiceConsumptionRepository.addListener(alCambiarPedidos);
        RoomRepository.listenOccupancy(hotel.getId());
        BookingRepository.listen(hotel.getId());
        com.example.hotelgo.data.ServiceConsumptionRepository.listen(hotel.getId());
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

    private final Runnable alCambiarReservas = this::avisarReservasPorConfirmar;
    private final Runnable alCambiarPedidos = this::avisarPedidosDeServicio;

    /** Avisa una sola vez por cada servicio que un huésped pide desde su celular. */
    private void avisarPedidosDeServicio() {
        SharedPreferences prefs = getSharedPreferences(PREFS_SYNC, MODE_PRIVATE);
        Set<String> avisados = new HashSet<>(prefs.getStringSet("servicios_avisados", new HashSet<>()));
        boolean cambio = false;
        for (com.example.hotelgo.firestore.ConsumoServicioDto pedido
                : com.example.hotelgo.data.ServiceConsumptionRepository.getRequests(AdminHotelRepository.getHotelId())) {
            if (com.example.hotelgo.firestore.ConsumoServicioDto.PEDIDO.equals(pedido.getEstado())
                    && com.example.hotelgo.firestore.ConsumoServicioDto.PENDIENTE.equals(pedido.getEstadoCobro())
                    && avisados.add(pedido.getId())) {
                AdminNotifications.notifyServiceRequest(this, pedido.getNombreServicio(), pedido.getReservationCode());
                cambio = true;
            }
        }
        if (cambio) prefs.edit().putStringSet("servicios_avisados", avisados).apply();
    }
    private final Set<String> nochesRepasadas = new HashSet<>();

    /** Avisa una sola vez por cada reserva pendiente que llega al hotel. */
    private void avisarReservasPorConfirmar() {
        RoomRepository.refreshOccupancyAndNotify(); // una reserva se confirmó, se canceló o llegó una nueva
        // Las canceladas no deben dejar noches ocupadas (repara cancelaciones que no alcanzaron a liberarlas)
        for (com.example.hotelgo.model.Booking cancelada : BookingRepository.getAll()) {
            if ((BookingRepository.CANCELLED.equals(cancelada.getEstado())
                    || BookingRepository.COMPLETED.equals(cancelada.getEstado()))
                    && nochesRepasadas.add(cancelada.getCodigo())) {
                com.example.hotelgo.firestore.ReservaFirestore.liberarPorCodigo(cancelada.getCodigo());
            }
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_SYNC, MODE_PRIVATE);
        Set<String> avisadas = new HashSet<>(prefs.getStringSet("reservas_pendientes_avisadas", new HashSet<>()));
        boolean cambio = false;
        for (com.example.hotelgo.model.Booking b : BookingRepository.getAll()) {
            if (BookingRepository.PENDING.equals(b.getEstado()) && avisadas.add(b.getCodigo())) {
                AdminNotifications.notifyNewReservation(this, b.getHuesped(), b.getCodigo());
                cambio = true;
            }
        }
        if (cambio) prefs.edit().putStringSet("reservas_pendientes_avisadas", avisadas).apply();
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
        BookingRepository.removeListener(alCambiarReservas);
        com.example.hotelgo.data.ServiceConsumptionRepository.removeListener(alCambiarPedidos);
        if (isFinishing()) BookingRepository.stop();
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        int hotelId = AdminHotelRepository.getHotelId();
        if (hotelId != 0) startHotelListeners(hotelId);
    }

    private void onChat(String codigo, ChatDto chat) {
        ChatRepository.setEstado(codigo, chat);
        // Se guarda en el celular: si solo estuviera en memoria, se avisaría otra vez en cada arranque
        SharedPreferences prefs = getSharedPreferences(PREFS_SYNC, MODE_PRIVATE);
        Set<String> chatsAvisados = new HashSet<>(prefs.getStringSet("chats_avisados", new HashSet<>()));
        boolean requiere = chat.isRequiereAtencion();
        boolean cambio = requiere ? chatsAvisados.add(codigo) : chatsAvisados.remove(codigo);
        if (!cambio) return;
        prefs.edit().putStringSet("chats_avisados", chatsAvisados).apply();
        if (requiere) {
            AdminNotifications.notifyChatEscalated(this,
                    chat.getHuesped() != null ? chat.getHuesped() : "Un cliente", codigo, "consulta derivada");
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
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
