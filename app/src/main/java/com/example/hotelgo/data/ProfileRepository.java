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
    private ProfileRepository() {}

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
        prefs(context, role).edit()
                .putString(KEY_FIRST_NAME, profile.getFirstName())
                .putString(KEY_LAST_NAME, profile.getLastName())
                .putString(KEY_EMAIL, profile.getEmail())
                .putString(KEY_PHONE, profile.getPhone())
                .putString(KEY_ADDRESS, profile.getAddress())
                .apply();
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
