package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelgo.firestore.UsuarioFirestore;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Usuarios de ejemplo. Lo que cambia el superadmin (suspender/activar y el hotel asignado a un admin)
 * se guarda en SharedPreferences y se vuelve a aplicar al iniciar, para que no se pierda al cerrar la app.
 */
public class UserRepository {

    private static final String PREFS_NAME = "superadmin_usuarios";
    private static final String KEY_ACTIVO = "activo_";
    private static final String KEY_HOTEL = "hotel_";

    private static boolean initialized = false;

    private static final List<User> usuarios = Arrays.asList(
            new User(1, "Rodrigo Huamán", "rodrigo@email.com", "Cliente", true,
                    null, "12 Mar 2025", "Hace 2 horas"),
            new User(2, "Carmen Solís", "carmen@kunturwasi.com", "Admin Hotel", true,
                    "Kuntur Wasi Boutique", "20 Ene 2024", "Hace 5 minutos"),
            new User(3, "Carlos Quispe", "carlos.q@email.com", "Taxista", true,
                    null, "05 Jun 2025", "Hace 1 hora"),
            new User(4, "Lucía Fernández", "lucia.f@email.com", "Cliente", true,
                    null, "28 Jul 2025", "Ayer"),
            new User(5, "Manuel Torres", "manuel.t@email.com", "Admin Hotel", false,
                    "Tierra Viva Piura", "14 Nov 2024", "Hace 3 semanas"),
            new User(6, "Rosa Mamani", "rosa.m@email.com", "Cliente", true,
                    null, "02 Sep 2026", "Hace 4 días"),
            new User(7, "Miguel Condori", "miguel.c@email.com", "Taxista", true,
                    null, "18 Feb 2025", "Hace 30 minutos"),
            new User(8, "Rosa Huamán", "rosa.h@email.com", "Taxista", true,
                    null, "09 Abr 2025", "Hace 3 horas"),
            new User(9, "Andrea Salas", "andrea.s@email.com", "Cliente", true,
                    null, "21 Ago 2026", "Hace 1 día"),
            new User(10, "Jorge Paredes", "jorge@libertador.com", "Admin Hotel", true,
                    "Libertador Lago Titicaca", "03 Mar 2025", "Hace 2 horas"),
            new User(11, "Valeria Quispe", "valeria.q@email.com", "Cliente", false,
                    null, "15 Jun 2026", "Hace 2 meses"),
            new User(12, "Luis Camacho", "luis@paracasbay.com", "Admin Hotel", true,
                    "Paracas Bay Resort", "27 Oct 2025", "Ayer"),
            // Administradores libres de prueba (hotelAsignado en null)
            new User(13, "Ricardo Mendoza", "ricardo.m@email.com", "Admin Hotel", true,
                    null, "18 Oct 2026", "Hace 1 hora"),
            new User(14, "Valeria Benavides", "valeria.b@email.com", "Admin Hotel", true,
                    null, "19 Oct 2026", "Hace 15 min")
    );

    /** Aplica sobre la semilla los cambios guardados. Idempotente. */
    public static void init(Context context) {
        if (initialized) return;
        SharedPreferences prefs = prefs(context);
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

    public static void setActivo(Context context, User user, boolean activo) {
        user.setActivo(activo);
        prefs(context).edit().putBoolean(KEY_ACTIVO + user.getId(), activo).apply();
        UsuarioFirestore.guardar(user); // Lab 6: set() en usuarios/{id}
    }

    public static void assignHotel(Context context, User admin, String hotelName) {
        admin.setHotelAsignado(hotelName);
        prefs(context).edit().putString(KEY_HOTEL + admin.getId(), hotelName).apply();
        UsuarioFirestore.guardar(admin);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static List<User> getUsers() {
        return usuarios;
    }

    /**
     * Filtro de la lista de usuarios: por rol ("Cliente", "Admin Hotel", "Taxista"; null = todos)
     * y por texto en nombre o correo.
     */
    public static List<User> filter(String query, String rol) {
        String q = ChipFilter.normalize(query);
        List<User> result = new ArrayList<>();
        for (User u : usuarios) {
            if ((rol == null || rol.equals(u.getRol())) && ChipFilter.matches(q, u.getNombre(), u.getEmail())) {
                result.add(u);
            }
        }
        return result;
    }

    public static User findById(int id) {
        for (User u : usuarios) {
            if (u.getId() == id) return u;
        }
        return usuarios.get(0);
    }
}
