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
    private static final String KEY_HOTEL_ID = "hotel_id_";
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
    private static final List<User> usuarios = new ArrayList<>();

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
            if (prefs.contains(KEY_HOTEL_ID + u.getId())) {
                u.setHotelAsignadoId(prefs.getInt(KEY_HOTEL_ID + u.getId(), u.getHotelAsignadoId()));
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

    /** Asigna (o quita, con {@code hotel == null}) el hotel de un admin; el id es la fuente de verdad. */
    public static synchronized void assignHotel(Context context, User admin, SuperadminHotel hotel) {
        admin.setHotelAsignado(hotel != null ? hotel.getNombre() : null);
        admin.setHotelAsignadoId(hotel != null ? hotel.getId() : 0);
        prefs(context).edit()
                .putString(KEY_HOTEL + admin.getId(), admin.getHotelAsignado())
                .putInt(KEY_HOTEL_ID + admin.getId(), admin.getHotelAsignadoId())
                .apply();
        persistAdmins();
        UsuarioFirestore.guardar(admin);
    }

    // ---------------- CRUD de administradores ----------------

    /** Crear: nuevo administrador con el siguiente id libre. */
    public static synchronized User createAdmin(Context context, String nombre, String email,
                                                SuperadminHotel hotel, boolean activo) {
        return createAdmin(context, nombre, email, hotel, activo, false);
    }

    /** Crear con contraseña temporal: {@code claveTemporal} true obliga a recordarle al admin que la cambie. */
    public static synchronized User createAdmin(Context context, String nombre, String email,
                                                SuperadminHotel hotel, boolean activo, boolean claveTemporal) {
        int id = nextId();
        User admin = new User(id, nombre, email, User.ROL_ADMIN, activo,
                hotel != null ? hotel.getNombre() : null, hoy(), "Nunca");
        admin.setHotelAsignadoId(hotel != null ? hotel.getId() : 0);
        admin.setClaveTemporal(claveTemporal);
        usuarios.add(admin);
        guardarCambiosAdmin(context, admin);
        return admin;
    }

    /** Editar: cambia los datos del administrador (mismo id, mismo documento en Firestore). */
    public static synchronized void updateAdmin(Context context, User admin, String nombre, String email,
                                                SuperadminHotel hotel, boolean activo) {
        admin.setNombre(nombre);
        admin.setEmail(email);
        admin.setHotelAsignado(hotel != null ? hotel.getNombre() : null);
        admin.setHotelAsignadoId(hotel != null ? hotel.getId() : 0);
        admin.setActivo(activo);
        guardarCambiosAdmin(context, admin);
    }

    /** Eliminar: lo quita de la lista, del JSON y de Firestore. */
    public static synchronized void deleteAdmin(Context context, User admin) {
        usuarios.remove(admin);
        eliminados.add(admin.getId());
        prefs(context).edit().remove(KEY_ACTIVO + admin.getId()).remove(KEY_HOTEL + admin.getId())
                .remove(KEY_HOTEL_ID + admin.getId()).apply();
        persistAdmins();
        UsuarioFirestore.eliminar(admin.getId());
    }

    private static void guardarCambiosAdmin(Context context, User admin) {
        // Las preferencias deben coincidir con el JSON, porque init las aplica después de cargarlo
        prefs(context).edit()
                .putBoolean(KEY_ACTIVO + admin.getId(), admin.isActivo())
                .putString(KEY_HOTEL + admin.getId(), admin.getHotelAsignado())
                .putInt(KEY_HOTEL_ID + admin.getId(), admin.getHotelAsignadoId())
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
            // Migración: un admin de antes de hotelAsignadoId todavía solo tiene el nombre del hotel. Solo el
            // superadmin puede escribir ese campo (las reglas de Firestore lo impiden a cualquier otra cuenta,
            // así un admin no puede auto-asignarse el hotel de otro), y esta pantalla es exclusiva del
            // superadmin, así que aquí sí se puede completar el id sin abrir un hueco de seguridad.
            if (dto.getHotelAsignadoId() == 0 && dto.getHotelAsignado() != null) {
                SuperadminHotel hotelResuelto = SuperadminHotelRepository.findByName(dto.getHotelAsignado());
                if (hotelResuelto != null) {
                    dto.setHotelAsignadoId(hotelResuelto.getId());
                    UsuarioFirestore.migrarHotelId(dto.getId(), hotelResuelto.getId());
                }
            }
            User local = findByIdOrNull(dto.getId());
            if (local == null) {
                User nuevo = new User(dto.getId(), dto.getNombre(), dto.getCorreo(), User.ROL_ADMIN, dto.isActivo(),
                        dto.getHotelAsignado(), dto.getFechaRegistro() != null ? dto.getFechaRegistro() : hoy(),
                        dto.getUltimoLogin() != null ? dto.getUltimoLogin() : "Nunca");
                nuevo.setHotelAsignadoId(dto.getHotelAsignadoId());
                nuevo.setClaveTemporal(dto.isClaveTemporal());
                usuarios.add(nuevo);
                cambio = true;
            } else if (User.ROL_ADMIN.equals(local.getRol())) {
                cambio |= !same(local.getNombre(), dto.getNombre()) || !same(local.getEmail(), dto.getCorreo())
                        || !same(local.getHotelAsignado(), dto.getHotelAsignado())
                        || local.getHotelAsignadoId() != dto.getHotelAsignadoId() || local.isActivo() != dto.isActivo();
                local.setNombre(dto.getNombre());
                local.setEmail(dto.getCorreo());
                local.setHotelAsignado(dto.getHotelAsignado());
                local.setHotelAsignadoId(dto.getHotelAsignadoId());
                local.setActivo(dto.isActivo());
                local.setClaveTemporal(dto.isClaveTemporal());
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

    /**
     * ¿Este admin administra ese hotel? Compara por id (fuente de verdad); si el documento es de antes de la
     * migración a hotelAsignadoId (id == 0), compara por nombre como respaldo.
     */
    private static boolean esAdminDe(User admin, SuperadminHotel hotel) {
        if (admin.getHotelAsignadoId() > 0) return admin.getHotelAsignadoId() == hotel.getId();
        return hotel.getNombre().equals(admin.getHotelAsignado());
    }

    /** Administrador asignado al hotel (por id, con respaldo por nombre), o null si no tiene. */
    public static synchronized User adminDeHotel(SuperadminHotel hotel) {
        if (hotel == null) return null;
        for (User u : usuarios) {
            if (User.ROL_ADMIN.equals(u.getRol()) && esAdminDe(u, hotel)) return u;
        }
        return null;
    }

    /**
     * Administradores que se pueden asignar a un hotel: los que no tienen hotel y, si se edita un hotel,
     * también su administrador actual (primero en la lista).
     */
    public static synchronized List<User> adminsLibres(SuperadminHotel hotelActual) {
        List<User> result = new ArrayList<>();
        for (User u : usuarios) {
            if (!User.ROL_ADMIN.equals(u.getRol())) continue;
            String asignado = u.getHotelAsignado();
            if (hotelActual != null && esAdminDe(u, hotelActual)) {
                result.add(0, u);
            } else if (u.getHotelAsignadoId() == 0
                    && (asignado == null || asignado.trim().isEmpty() || asignado.equalsIgnoreCase("No aplica"))) {
                result.add(u);
            }
        }
        return result;
    }

    /** Hoteles que no tienen administrador (más el del admin que se edita, para poder conservarlo). */
    public static synchronized List<SuperadminHotel> hotelesLibres(User exceptAdmin) {
        Set<Integer> ocupadosPorId = new HashSet<>();
        Set<String> ocupadosPorNombre = new HashSet<>(); // respaldo para admins aún sin hotelAsignadoId migrado
        for (User u : usuarios) {
            if (u == exceptAdmin || !User.ROL_ADMIN.equals(u.getRol())) continue;
            if (u.getHotelAsignadoId() > 0) {
                ocupadosPorId.add(u.getHotelAsignadoId());
            } else if (u.getHotelAsignado() != null) {
                ocupadosPorNombre.add(u.getHotelAsignado());
            }
        }
        List<SuperadminHotel> libres = new ArrayList<>();
        for (SuperadminHotel h : SuperadminHotelRepository.getHotels()) {
            if (!ocupadosPorId.contains(h.getId()) && !ocupadosPorNombre.contains(h.getNombre())) libres.add(h);
        }
        return libres;
    }

    // ---------------- Clientes y taxistas reales (no se guardan en el JSON: se leen cada vez) ----------------

    private static final int ID_CLIENTES = 1_000_000;
    private static final int ID_TAXISTAS = 2_000_000;

    /** Reemplaza los clientes de la lista por las cuentas de Firestore (rol cliente). */
    public static synchronized boolean syncClientes(List<com.example.hotelgo.firestore.CuentaDto> cuentas) {
        usuarios.removeIf(u -> User.ROL_CLIENTE.equals(u.getRol()));
        int n = 0;
        for (com.example.hotelgo.firestore.CuentaDto c : cuentas) {
            String nombre = c.getNombre() != null && !c.getNombre().trim().isEmpty() ? c.getNombre().trim()
                    : (c.getCorreo() != null ? c.getCorreo() : "Cliente");
            User u = new User(ID_CLIENTES + n++, nombre, c.getCorreo() != null ? c.getCorreo() : "",
                    User.ROL_CLIENTE, c.estaActiva(), null,
                    c.getCreadaEn() > 0 ? fechaPeru(c.getCreadaEn()) : "—", "—");
            u.setUid(c.getUid());
            usuarios.add(u);
        }
        return true;
    }

    /** Reemplaza los taxistas de la lista por los que devuelve la API (HABILITADO = activo). */
    public static synchronized boolean syncTaxistas(List<com.example.hotelgo.network.dto.TaxistaDto> taxistas) {
        usuarios.removeIf(u -> User.ROL_TAXISTA.equals(u.getRol()));
        for (com.example.hotelgo.network.dto.TaxistaDto t : taxistas) {
            if (t.id == null) continue;
            String nombre = ((t.nombres != null ? t.nombres : "") + " " + (t.apellidos != null ? t.apellidos : "")).trim();
            boolean activo = Boolean.TRUE.equals(t.habilitado) || "HABILITADO".equalsIgnoreCase(t.estado);
            User u = new User((int) (ID_TAXISTAS + t.id), nombre.isEmpty() ? "Taxista" : nombre,
                    t.correoElectronico != null ? t.correoElectronico : "", User.ROL_TAXISTA, activo, null,
                    "PENDIENTE".equalsIgnoreCase(t.estado) ? "Pendiente de aprobación" : "—", "—");
            u.setTaxistaId(t.id);
            usuarios.add(u);
        }
        return true;
    }

    /** Completa el uid de Firebase de cada usuario cruzando por correo con las cuentas (admins y taxistas no lo traen). */
    public static synchronized boolean vincularUids(List<com.example.hotelgo.firestore.CuentaDto> cuentas) {
        boolean cambio = false;
        for (com.example.hotelgo.firestore.CuentaDto c : cuentas) {
            if (c.getCorreo() == null || c.getUid() == null) continue;
            for (User u : usuarios) {
                if (u.getUid() == null && u.getEmail() != null && u.getEmail().equalsIgnoreCase(c.getCorreo())) {
                    u.setUid(c.getUid());
                    cambio = true;
                }
            }
        }
        return cambio;
    }

    /** Solo cambia el estado en la lista local (después de que Firestore o la API confirmaron el cambio). */
    public static synchronized void setActivoLocal(User user, boolean activo) {
        user.setActivo(activo);
    }

    private static String fechaPeru(long millis) {
        SimpleDateFormat formato = new SimpleDateFormat("dd MMM yyyy", new Locale("es", "PE"));
        formato.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        return formato.format(new Date(millis));
    }

    private static int nextId() {
        int max = 0;
        for (User u : usuarios) {
            if (User.ROL_ADMIN.equals(u.getRol())) max = Math.max(max, u.getId());
        }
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
        return findByIdOrNull(id);
    }

    public static synchronized User findByIdOrNull(int id) {
        for (User u : usuarios) {
            if (u.getId() == id) return u;
        }
        return null;
    }
}
