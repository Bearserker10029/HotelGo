package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelgo.model.UserProfile;

import java.io.File;

/**
 * Perfil de cada rol (cliente, admin, taxista, superadmin) guardado en SharedPreferences (Lab 5) y su foto
 * en el almacenamiento interno. Mientras no exista Firebase Auth (Lab 6) los valores iniciales son los datos de ejemplo.
 * TODO(Lab6-Firebase): el perfil vendrá del usuario autenticado y de su documento en la base de datos.
 */
public final class ProfileRepository {

    public static final String ROLE_CLIENT = "cliente";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_DRIVER = "taxista";
    public static final String ROLE_SUPERADMIN = "superadmin";

    private static final String KEY_FIRST_NAME = "first_name";
    private static final String KEY_LAST_NAME = "last_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_ADDRESS = "address";

    private ProfileRepository() {
    }

    /** Perfil guardado del rol; si todavía no editó nada, los datos de ejemplo. */
    public static UserProfile get(Context context, String role) {
        UserProfile defaults = defaults(role);
        SharedPreferences prefs = prefs(context, role);
        return new UserProfile(
                prefs.getString(KEY_FIRST_NAME, defaults.getFirstName()),
                prefs.getString(KEY_LAST_NAME, defaults.getLastName()),
                prefs.getString(KEY_EMAIL, defaults.getEmail()),
                prefs.getString(KEY_PHONE, defaults.getPhone()),
                prefs.getString(KEY_ADDRESS, defaults.getAddress()));
    }

    public static String fullName(Context context, String role) {
        return get(context, role).getFullName();
    }

    /** Guarda el perfil (apply: asíncrono, nunca commit en el hilo de UI). */
    public static void save(Context context, String role, UserProfile profile) {
        prefs(context, role).edit()
                .putString(KEY_FIRST_NAME, profile.getFirstName())
                .putString(KEY_LAST_NAME, profile.getLastName())
                .putString(KEY_EMAIL, profile.getEmail())
                .putString(KEY_PHONE, profile.getPhone())
                .putString(KEY_ADDRESS, profile.getAddress())
                .apply();
    }

    /** El domicilio solo lo piden los roles que lo registran (cliente y taxista). */
    public static boolean hasAddress(String role) {
        return ROLE_CLIENT.equals(role) || ROLE_DRIVER.equals(role);
    }

    /** Documento de identidad de solo lectura que se muestra en el perfil (null si el rol no lo muestra). */
    public static String documentLabel(String role) {
        return ROLE_CLIENT.equals(role) ? "DNI 72 845 190" : null;
    }

    /** Nombre del rol tal como se le muestra al usuario. */
    public static String roleLabel(String role) {
        switch (role) {
            case ROLE_ADMIN: return "Administrador de hotel";
            case ROLE_DRIVER: return "Taxista";
            case ROLE_SUPERADMIN: return "Superadministrador";
            default: return "Cliente";
        }
    }

    public static File photoFile(Context context, String role) {
        return new File(context.getFilesDir(), "perfil_" + role + ".jpg");
    }

    private static SharedPreferences prefs(Context context, String role) {
        return context.getSharedPreferences("perfil_" + role, Context.MODE_PRIVATE);
    }

    private static UserProfile defaults(String role) {
        switch (role) {
            case ROLE_ADMIN:
                return new UserProfile("Administrador", "Kuntur", "admin@kunturwasi.com.pe", "084 234 567", "");
            case ROLE_DRIVER:
                return new UserProfile("Juan", "Pérez", "juan.perez@hotelgo.pe", "951 234 567",
                        "Av. La Marina 2355, San Miguel");
            case ROLE_SUPERADMIN:
                return new UserProfile("Super", "Administrador", "superadmin@hotelgo.pe", "999 000 111", "");
            default:
                return new UserProfile("Harold", "Cueva", "usuario3@example.com", "987 654 321",
                        "Av. Universitaria 1801, San Miguel");
        }
    }
}
