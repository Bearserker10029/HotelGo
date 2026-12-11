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
import com.example.hotelgo.firestore.CargoDto;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.firestore.ReservaFirestore;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.model.Reservation;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

/**
 * Host Activity for the Cliente role: a single NavHostFragment driven by
 * nav_graph_client.xml, plus a BottomNavigationView that is only shown on
 * the four tab-root destinations (Home, Chat, Reservas, Perfil).
 */

public class ClientActivity extends AppCompatActivity {

    /** SharedPreferences compartidas entre esta Activity y StorageFragment. */
    public static final String PREFS_NAME = "cliente_storage";
    public static final String KEY_ULTIMO_TEXTO = "ultimo_texto";
    public static final String KEY_APERTURAS = "aperturas";
    public static final String KEY_RESERVAS_TAB = "reservas_tab";
    public static final String KEY_PERFIL_TAB = "perfil_tab";

    /** Extra con el que las notificaciones del cliente piden abrir la bandeja. */
    public static final String EXTRA_OPEN_INBOX = "com.example.hotelgo.client.EXTRA_OPEN_INBOX";

    private static final String TAG = "ClientActivity";
    private static final int REQ_NOTIFICATIONS = 101;

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.homeFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.clientChatsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.reservationsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.profileFragment);
    }

    private static final Set<Integer> AI_FAB_DESTINATIONS = new HashSet<>();

    static {
        AI_FAB_DESTINATIONS.add(R.id.homeFragment);
        AI_FAB_DESTINATIONS.add(R.id.clientChatsFragment);
        AI_FAB_DESTINATIONS.add(R.id.reservationsFragment);
    }

    private static final String STATE_PERMISSION_ASKED = "permission_asked";

    private boolean permissionAsked = false;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.example.hotelgo.auth.SessionGuard.verificar(this, com.example.hotelgo.firestore.CuentaFirestore.ROL_CLIENTE);
        // Al rotar la pantalla la Activity se recrea: sin restaurar este flag se volvía a pedir el permiso
        permissionAsked = savedInstanceState != null && savedInstanceState.getBoolean(STATE_PERMISSION_ASKED, false);
        setContentView(R.layout.activity_client);
        EdgeToEdgeUtils.apply(this);
        ClientNotifications.createChannels(this);
        createNotificationChannel();
        FirebaseUser signedIn = FirebaseAuth.getInstance().getCurrentUser();
        SearchCriteria.init(this, signedIn != null ? signedIn.getUid() : null);
        HotelRepository.init(this);
        RoomRepository.initAdminRooms(this);
        com.example.hotelgo.data.HotelServiceRepository.init(this);
        com.example.hotelgo.data.HotelPhotoRepository.init(this);
        com.example.hotelgo.data.NearbyPlaceRepository.init(this);
        com.example.hotelgo.data.ReviewRepository.init(); // reseñas de los hoteles (con foto y respuesta)
        PaymentRepository.init(this);
        AddressRepository.init(this);
        NotificationRepository.init(this); // también restaura las reservas guardadas
        CheckoutChargeRepository.init(this); // el checkout del cliente se agrega a la lista del admin
        registrarApertura(savedInstanceState);
        PushRegistrar.registrar(this); // asocia este celular a la cuenta para recibir los avisos del taxi
        ReservationReminders.schedule(this); // recordatorios de check-in y check-out (cada 6 horas)
        ReservationReminders.check(this);   // y una revisión inmediata al abrir la app
        // Ya no se vuelven a subir todas las reservas al abrir: con set() el estado guardado en este celular
        // pisaba la cancelación que hubiera hecho el hotel. Ahora Firestore manda y el celular escucha (onStart).

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentClient);
        navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavClient);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        View fabAi = findViewById(R.id.fabAi);
        fabAi.setOnClickListener(v -> navController.navigate(R.id.aiChatFragment, null,
                new NavOptions.Builder().setLaunchSingleTop(true).build()));

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            // Solo donde no tapa formularios ni botones
            fabAi.setVisibility(AI_FAB_DESTINATIONS.contains(destination.getId()) ? View.VISIBLE : View.GONE);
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
            restoreActiveTaxi();
        }
    }

    /**
     * El viaje de taxi activo del cliente (si tenía uno) se recupera siempre desde la API, nunca desde lo
     * que haya quedado en el celular: el servidor es la única fuente de verdad. Antes, si la app se cerraba
     * (o el proceso moría) mientras había un viaje en curso, al volver a abrirla no quedaba ningún rastro.
     */
    private void restoreActiveTaxi() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        new androidx.lifecycle.ViewModelProvider(this)
                .get(com.example.hotelgo.client.viewmodel.ClientTaxiViewModel.class)
                .restoreActiveTrip(servicio -> {
                    if (servicio == null || isFinishing() || isDestroyed()) return;
                    if (com.example.hotelgo.model.TaxiService.CANCELADO.equals(servicio.getStatus())) return;
                    // FINALIZADO sin calificar también entra por Seguimiento: ahí mismo redirige a Calificar
                    navController.navigate(R.id.taxiTrackingFragment);
                });
    }

    // ───────────── Lo que hace el hotel llega a este celular ─────────────

    private static final String PREFS_SYNC = "cliente_sync";
    private static final String KEY_COBROS_AVISADOS = "cobros_avisados";
    private ListenerRegistration reservasListener;
    private ListenerRegistration checkoutsListener;

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        // El hotel confirma o cancela la reserva desde su celular: se actualiza aquí y se avisa al cliente
        if (reservasListener == null) reservasListener = ReservaFirestore.escucharDelCliente(user.getUid(), remotas ->
                ReservationRepository.applyRemote(remotas, (reserva, anterior) -> {
                    Hotel hotel = HotelRepository.findById(reserva.getHotelId());
                    String hotelName = hotel != null ? hotel.getName() : "El hotel";
                    if (Reservation.CANCELLED.equals(reserva.getStatus())) {
                        ClientNotifications.notify(this, AppNotification.RESERVATION, "Reserva cancelada",
                                hotelName + " canceló tu reserva " + reserva.getCode() + " ("
                                        + reserva.getDateRange() + ").");
                    } else if (Reservation.CONFIRMED.equals(reserva.getStatus())
                            && Reservation.PENDING.equals(anterior)) {
                        ClientNotifications.notify(this, AppNotification.RESERVATION, "Reserva confirmada",
                                hotelName + " confirmó tu reserva " + reserva.getCode() + ".");
                    }
                }));
        // El hotel cobró el checkout: notificación del cobro y de cada cargo adicional (una sola vez)
        if (checkoutsListener == null) checkoutsListener = CheckoutFirestore.escucharDelCliente(user.getUid(), (id, dto) -> {
            if (!dto.isCobrado() || !marcarCobroAvisado(id)) return;
            PendingCheckout cobro = new PendingCheckout(0, dto.getHuesped(), dto.getHabitacion(), id,
                    dto.getMontoEstadia(), dto.getTarjeta(), true, dto.getCalificacion(), dto.getObservaciones());
            for (CargoDto cargo : dto.getCargos()) {
                cobro.getExtraCharges().add(new ExtraCharge(cargo.getMonto(), cargo.getMotivo(), cargo.getObservacion()));
            }
            ClientNotifications.notifyCheckoutCharged(this, dto.getHotel() != null ? dto.getHotel() : "El hotel", cobro);
        });
    }

    /**
     * Los listeners siguen vivos con la app en segundo plano (mientras el proceso exista): así la notificación de
     * "reserva confirmada" llega aunque el cliente haya salido de la pantalla. Se quitan al cerrar la Activity.
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (reservasListener != null) reservasListener.remove();
        if (checkoutsListener != null) checkoutsListener.remove();
        reservasListener = null;
        checkoutsListener = null;
    }

    /** @return true si el cobro aún no se había avisado (y queda marcado como avisado). */
    private boolean marcarCobroAvisado(String codigo) {
        SharedPreferences prefs = getSharedPreferences(PREFS_SYNC, MODE_PRIVATE);
        Set<String> avisados = new HashSet<>(prefs.getStringSet(KEY_COBROS_AVISADOS, new HashSet<>()));
        if (!avisados.add(codigo)) return false;
        prefs.edit().putStringSet(KEY_COBROS_AVISADOS, avisados).apply();
        return true;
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
