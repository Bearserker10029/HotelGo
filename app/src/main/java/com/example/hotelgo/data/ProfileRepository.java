package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.hotelgo.model.UserProfile;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;

/** Perfil guardado por rol. Los valores iniciales provienen de la cuenta autenticada, no de ejemplos. */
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
    private static final String KEY_EMERGENCY_NAME = "emergency_name";
    private static final String KEY_EMERGENCY_PHONE = "emergency_phone";
    private ProfileRepository() {}

    /** Contacto de emergencia del cliente (opcional): nombre y teléfono, vacíos si no puso ninguno. */
    public static String emergencyName(Context context) {
        return prefs(context, ROLE_CLIENT).getString(KEY_EMERGENCY_NAME, "");
    }
    public static String emergencyPhone(Context context) {
        return prefs(context, ROLE_CLIENT).getString(KEY_EMERGENCY_PHONE, "");
    }
    /** Se llama antes de {@link #save}, que es quien lo sube a la nube junto con el perfil. */
    public static void setEmergencyContact(Context context, String name, String phone) {
        prefs(context, ROLE_CLIENT).edit()
                .putString(KEY_EMERGENCY_NAME, name)
                .putString(KEY_EMERGENCY_PHONE, phone)
                .apply();
    }

    public static UserProfile get(Context context, String role) {
        SharedPreferences prefs = prefs(context, role);
        return new UserProfile(
                prefs.getString(KEY_FIRST_NAME, accountName(true)),
                prefs.getString(KEY_LAST_NAME, accountName(false)),
                prefs.getString(KEY_EMAIL, accountEmail()),
                prefs.getString(KEY_PHONE, ""),
                prefs.getString(KEY_ADDRESS, ""));
    }
    public static String fullName(Context context, String role) { return get(context, role).getFullName(); }
    public static void save(Context context, String role, UserProfile profile) {
        saveLocal(context, role, profile);
        PrefsSync.saveProfile(role, toMap(context, role, profile));
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        // El nombre del taxista lo administra el servidor de taxis
        if (user != null && !ROLE_DRIVER.equals(role)) {
            com.example.hotelgo.firestore.CuentaFirestore.cambiarNombre(user.getUid(), profile.getFullName());
        }
    }
    /** Solo en este celular: para datos que vienen del servidor y no deben pisar la copia de la nube. */
    public static void saveLocal(Context context, String role, UserProfile profile) {
        prefs(context, role).edit()
                .putString(KEY_FIRST_NAME, profile.getFirstName())
                .putString(KEY_LAST_NAME, profile.getLastName())
                .putString(KEY_EMAIL, profile.getEmail())
                .putString(KEY_PHONE, profile.getPhone())
                .putString(KEY_ADDRESS, profile.getAddress())
                .apply();
    }
    private static java.util.Map<String, String> toMap(Context context, String role, UserProfile profile) {
        java.util.Map<String, String> data = new java.util.HashMap<>();
        data.put(KEY_FIRST_NAME, profile.getFirstName());
        data.put(KEY_LAST_NAME, profile.getLastName());
        data.put(KEY_EMAIL, profile.getEmail());
        data.put(KEY_PHONE, profile.getPhone());
        data.put(KEY_ADDRESS, profile.getAddress());
        if (ROLE_CLIENT.equals(role)) {
            data.put(KEY_EMERGENCY_NAME, emergencyName(context));
            data.put(KEY_EMERGENCY_PHONE, emergencyPhone(context));
        }
        return data;
    }
    static void sync(Context context, Object value) {
        java.util.Map<?, ?> remote = value instanceof java.util.Map ? (java.util.Map<?, ?>) value
                : java.util.Collections.emptyMap();
        for (String role : new String[]{ROLE_CLIENT, ROLE_ADMIN, ROLE_DRIVER, ROLE_SUPERADMIN}) {
            Object data = remote.get(role);
            if (data instanceof java.util.Map) {
                SharedPreferences.Editor editor = prefs(context, role).edit();
                for (java.util.Map.Entry<?, ?> entry : ((java.util.Map<?, ?>) data).entrySet()) {
                    editor.putString(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
                editor.apply();
            } else if (!prefs(context, role).getAll().isEmpty()) {
                PrefsSync.saveProfile(role, toMap(context, role, get(context, role)));
            }
        }
    }
    public static boolean hasAddress(String role) { return ROLE_CLIENT.equals(role) || ROLE_DRIVER.equals(role); }
    public static String documentLabel(String role) { return null; }
    public static String roleLabel(String role) {
        if (ROLE_ADMIN.equals(role)) return "Administrador de hotel";
        if (ROLE_DRIVER.equals(role)) return "Taxista";
        if (ROLE_SUPERADMIN.equals(role)) return "Superadministrador";
        return "Cliente";
    }
    public static File photoFile(Context context, String role) {
        return new File(context.getFilesDir(), "perfil_" + role + "_" + uidActual() + ".jpg");
    }
    /**
     * El nombre de archivo/preferencia incluye el uid: antes era solo "perfil_" + role, así que dos cuentas
     * del mismo rol en el mismo celular (p. ej. dos clientes distintos) veían y pisaban el mismo perfil.
     */
    private static SharedPreferences prefs(Context context, String role) {
        return context.getSharedPreferences("perfil_" + role + "_" + uidActual(), Context.MODE_PRIVATE);
    }
    private static String uidActual() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : "anonimo";
    }
    private static String accountEmail() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.getEmail() != null ? user.getEmail() : "";
    }
    private static String accountName(boolean first) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String name = user != null && user.getDisplayName() != null ? user.getDisplayName().trim() : "";
        if (name.isEmpty()) return "";
        int split = name.indexOf(' ');
        return first ? (split >= 0 ? name.substring(0, split) : name) : (split >= 0 ? name.substring(split + 1) : "");
    }
}
