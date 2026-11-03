package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelgo.firestore.UsuarioDto;
import com.example.hotelgo.firestore.UsuarioFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.User;
import com.example.hotelgo.storage.StorageHelper;
import com.example.hotelgo.superadmin.ChipFilter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Usuarios que gestiona el superadmin.
 * - Clientes y taxistas son de ejemplo; su estado (activo/suspendido) se guarda en SharedPreferences.
 * - Los administradores de hotel tienen CRUD (crear, editar, eliminar): la lista completa de admins se guarda
 *   en un JSON interno (Lab 5) y cada cambio también en Firestore, colección "usuarios" (Lab 6).
 */
public class UserRepository {

    private static final String PREFS_NAME = "superadmin_usuarios";
    private static final String KEY_ACTIVO = "activo_";
    private static final String KEY_HOTEL = "hotel_";
    private static final String ADMINS_FILE = "usuarios_admins.json";

    private static boolean initialized = false;
    private static Context appContext;
    /** Un solo hilo: las escrituras del JSON quedan en orden. */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    /** Ids de admins eliminados: si Firestore aún los devuelve (sin conexión al borrar) no reaparecen. */
    private static final Set<Integer> eliminados = new HashSet<>();

    /** Lo que se guarda en ADMINS_FILE. */
    private static final class AdminsSnapshot {
        List<User> admins = new ArrayList<>();
        List<Integer> eliminados = new ArrayList<>();
    }

    // Mutable: el CRUD agrega y elimina administradores
    private static final List<User> usuarios = new ArrayList<>(Arrays.asList(
            new User(1, "Rodrigo Huamán", "rodrigo@email.com", User.ROL_CLIENTE, true,
                    null, "12 Mar 2025", "Hace 2 horas"),
            new User(2, "Carmen Solís", "carmen@kunturwasi.com", User.ROL_ADMIN, true,
                    "Kuntur Wasi Boutique", "20 Ene 2024", "Hace 5 minutos"),
            new User(3, "Carlos Quispe", "carlos.q@email.com", User.ROL_TAXISTA, true,
                    null, "05 Jun 2025", "Hace 1 hora"),
            new User(4, "Lucía Fernández", "lucia.f@email.com", User.ROL_CLIENTE, true,
                    null, "28 Jul 2025", "Ayer"),
            new User(5, "Manuel Torres", "manuel.t@email.com", User.ROL_ADMIN, false,
                    "Tierra Viva Piura", "14 Nov 2024", "Hace 3 semanas"),
            new User(6, "Rosa Mamani", "rosa.m@email.com", User.ROL_CLIENTE, true,
                    null, "02 Sep 2026", "Hace 4 días"),
            new User(7, "Miguel Condori", "miguel.c@email.com", User.ROL_TAXISTA, true,
                    null, "18 Feb 2025", "Hace 30 minutos"),
            new User(8, "Rosa Huamán", "rosa.h@email.com", User.ROL_TAXISTA, true,
                    null, "09 Abr 2025", "Hace 3 horas"),
            new User(9, "Andrea Salas", "andrea.s@email.com", User.ROL_CLIENTE, true,
                    null, "21 Ago 2026", "Hace 1 día"),
            new User(10, "Jorge Paredes", "jorge@libertador.com", User.ROL_ADMIN, true,
                    "Libertador Lago Titicaca", "03 Mar 2025", "Hace 2 horas"),
            new User(11, "Valeria Quispe", "valeria.q@email.com", User.ROL_CLIENTE, false,
                    null, "15 Jun 2026", "Hace 2 meses"),
            new User(12, "Luis Camacho", "luis@paracasbay.com", User.ROL_ADMIN, true,
                    "Paracas Bay Resort", "27 Oct 2025", "Ayer"),
            // Administradores libres de prueba (hotelAsignado en null)
            new User(13, "Ricardo Mendoza", "ricardo.m@email.com", User.ROL_ADMIN, true,
                    null, "18 Oct 2026", "Hace 1 hora"),
            new User(14, "Valeria Benavides", "valeria.b@email.com", User.ROL_ADMIN, true,
                    null, "19 Oct 2026", "Hace 15 min")
    ));

    /** Restaura los administradores guardados y los cambios de estado. Idempotente. */
    public static synchronized void init(Context context) {
        if (initialized) return;
        appContext = context.getApplicationContext();

        // 1. Administradores: si hay JSON, reemplaza a los de ejemplo (incluye creados, editados y sin eliminados)
        AdminsSnapshot saved = StorageHelper.leerJsonInterno(appContext, ADMINS_FILE, AdminsSnapshot.class);
        if (saved != null && saved.admins != null) {
            usuarios.removeIf(u -> User.ROL_ADMIN.equals(u.getRol()));
            usuarios.addAll(saved.admins);
            if (saved.eliminados != null) eliminados.addAll(saved.eliminados);
        }

        // 2. Estado y hotel de cada usuario guardados en SharedPreferences
        SharedPreferences prefs = prefs(appContext);
        for (User u : usuarios) {
            if (prefs.contains(KEY_ACTIVO + u.getId())) {
                u.setActivo(prefs.getBoolean(KEY_ACTIVO + u.getId(), u.isActivo()));
            }
            if (prefs.contains(KEY_HOTEL + u.getId())) {
                u.setHotelAsignado(prefs.getString(KEY_HOTEL + u.getId(), u.getHotelAsignado()));
            }
        }
        initialized = true;
    }

    public static synchronized void setActivo(Context context, User user, boolean activo) {
        user.setActivo(activo);
        prefs(context).edit().putBoolean(KEY_ACTIVO + user.getId(), activo).apply();
        if (User.ROL_ADMIN.equals(user.getRol())) persistAdmins();
        UsuarioFirestore.guardar(user); // Lab 6: set() en usuarios/{id}
    }

    public static synchronized void assignHotel(Context context, User admin, String hotelName) {
        admin.setHotelAsignado(hotelName);
        prefs(context).edit().putString(KEY_HOTEL + admin.getId(), hotelName).apply();
        persistAdmins();
        UsuarioFirestore.guardar(admin);
    }

    // ---------------- CRUD de administradores ----------------

    /** Crear: nuevo administrador con el siguiente id libre. */
    public static synchronized User createAdmin(Context context, String nombre, String email,
                                                String hotel, boolean activo) {
        int id = nextId();
        User admin = new User(id, nombre, email, User.ROL_ADMIN, activo, hotel, hoy(), "Nunca");
        usuarios.add(admin);
        guardarCambiosAdmin(context, admin);
        return admin;
    }

    /** Editar: cambia los datos del administrador (mismo id, mismo documento en Firestore). */
    public static synchronized void updateAdmin(Context context, User admin, String nombre, String email,
                                                String hotel, boolean activo) {
        admin.setNombre(nombre);
        admin.setEmail(email);
        admin.setHotelAsignado(hotel);
        admin.setActivo(activo);
        guardarCambiosAdmin(context, admin);
    }

    /** Eliminar: lo quita de la lista, del JSON y de Firestore. */
    public static synchronized void deleteAdmin(Context context, User admin) {
        usuarios.remove(admin);
        eliminados.add(admin.getId());
        prefs(context).edit().remove(KEY_ACTIVO + admin.getId()).remove(KEY_HOTEL + admin.getId()).apply();
        persistAdmins();
        UsuarioFirestore.eliminar(admin.getId());
    }

    private static void guardarCambiosAdmin(Context context, User admin) {
        // Las preferencias deben coincidir con el JSON, porque init las aplica después de cargarlo
        prefs(context).edit()
                .putBoolean(KEY_ACTIVO + admin.getId(), admin.isActivo())
                .putString(KEY_HOTEL + admin.getId(), admin.getHotelAsignado())
                .apply();
        persistAdmins();
        UsuarioFirestore.guardar(admin);
    }

    /**
     * Leer (Lab 6): aplica los administradores que trajo el get() de Firestore. Agrega los que se crearon
     * en otro celular y actualiza los existentes. Devuelve true si algo cambió.
     */
    public static synchronized boolean syncAdminsFromFirestore(List<UsuarioDto> remotos) {
        boolean cambio = false;
        for (UsuarioDto dto : remotos) {
            if (eliminados.contains(dto.getId())) continue;
            User local = findByIdOrNull(dto.getId());
            if (local == null) {
                usuarios.add(new User(dto.getId(), dto.getNombre(), dto.getCorreo(), User.ROL_ADMIN, dto.isActivo(),
                        dto.getHotelAsignado(), dto.getFechaRegistro() != null ? dto.getFechaRegistro() : hoy(),
                        dto.getUltimoLogin() != null ? dto.getUltimoLogin() : "Nunca"));
                cambio = true;
            } else if (User.ROL_ADMIN.equals(local.getRol())) {
                cambio |= !same(local.getNombre(), dto.getNombre()) || !same(local.getEmail(), dto.getCorreo())
                        || !same(local.getHotelAsignado(), dto.getHotelAsignado()) || local.isActivo() != dto.isActivo();
                local.setNombre(dto.getNombre());
                local.setEmail(dto.getCorreo());
                local.setHotelAsignado(dto.getHotelAsignado());
                local.setActivo(dto.isActivo());
            }
        }
        if (cambio) persistAdmins();
        return cambio;
    }

    /** ¿Ya hay un usuario con ese correo? (sin distinguir mayúsculas; se excluye al que se está editando). */
    public static synchronized boolean emailExists(String email, int exceptId) {
        for (User u : usuarios) {
            if (u.getId() != exceptId && u.getEmail().equalsIgnoreCase(email)) return true;
        }
        return false;
    }

    /** Administrador asignado al hotel (por nombre), o null si no tiene. */
    public static synchronized User adminDeHotel(String hotelName) {
        for (User u : usuarios) {
            if (User.ROL_ADMIN.equals(u.getRol()) && hotelName.equals(u.getHotelAsignado())) return u;
        }
        return null;
    }

    /**
     * Administradores que se pueden asignar a un hotel: los que no tienen hotel y, si se edita un hotel,
     * también su administrador actual (primero en la lista).
     */
    public static synchronized List<User> adminsLibres(String hotelActual) {
        List<User> result = new ArrayList<>();
        for (User u : usuarios) {
            if (!User.ROL_ADMIN.equals(u.getRol())) continue;
            String asignado = u.getHotelAsignado();
            if (hotelActual != null && hotelActual.equals(asignado)) {
                result.add(0, u);
            } else if (asignado == null || asignado.trim().isEmpty() || asignado.equalsIgnoreCase("No aplica")) {
                result.add(u);
            }
        }
        return result;
    }

    /** Hoteles que no tienen administrador (más el del admin que se edita, para poder conservarlo). */
    public static synchronized List<SuperadminHotel> hotelesLibres(User exceptAdmin) {
        Set<String> ocupados = new HashSet<>();
        for (User u : usuarios) {
            if (u != exceptAdmin && User.ROL_ADMIN.equals(u.getRol()) && u.getHotelAsignado() != null) {
                ocupados.add(u.getHotelAsignado());
            }
        }
        List<SuperadminHotel> libres = new ArrayList<>();
        for (SuperadminHotel h : SuperadminHotelRepository.getHotels()) {
            if (!ocupados.contains(h.getNombre())) libres.add(h);
        }
        return libres;
    }

    private static int nextId() {
        int max = 0;
        for (User u : usuarios) max = Math.max(max, u.getId());
        for (int id : eliminados) max = Math.max(max, id); // no se reutiliza el id de un eliminado
        return max + 1;
    }

    /** Guarda la lista de administradores (copia tomada aquí; la escritura va en segundo plano). */
    private static void persistAdmins() {
        if (appContext == null) return;
        AdminsSnapshot snapshot = new AdminsSnapshot();
        for (User u : usuarios) {
            if (User.ROL_ADMIN.equals(u.getRol())) snapshot.admins.add(u);
        }
        snapshot.eliminados.addAll(eliminados);
        String json = StorageHelper.toJson(snapshot);
        Context context = appContext;
        writer.execute(() -> StorageHelper.guardarTextoInterno(context, ADMINS_FILE, json));
    }

    private static String hoy() {
        SimpleDateFormat formato = new SimpleDateFormat("dd MMM yyyy", new Locale("es", "PE"));
        formato.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        return formato.format(new Date());
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized List<User> getUsers() {
        return new ArrayList<>(usuarios);
    }

    /**
     * Filtro de la lista de usuarios: por rol ("Cliente", "Admin Hotel", "Taxista"; null = todos)
     * y por texto en nombre o correo.
     */
    public static synchronized List<User> filter(String query, String rol) {
        String q = ChipFilter.normalize(query);
        List<User> result = new ArrayList<>();
        for (User u : usuarios) {
            if ((rol == null || rol.equals(u.getRol())) && ChipFilter.matches(q, u.getNombre(), u.getEmail())) {
                result.add(u);
            }
        }
        return result;
    }

    public static synchronized User findById(int id) {
        User u = findByIdOrNull(id);
        return u != null ? u : usuarios.get(0);
    }

    public static synchronized User findByIdOrNull(int id) {
        for (User u : usuarios) {
            if (u.getId() == id) return u;
        }
        return null;
    }
}
