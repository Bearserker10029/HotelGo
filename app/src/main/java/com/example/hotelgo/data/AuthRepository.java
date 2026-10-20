package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Cuentas de HotelGo sobre Firebase Authentication (correo y contraseña). El perfil de cada usuario vive
 * en Firestore, colección "users", con el uid de Auth como id del documento; su campo "rol" decide a qué
 * parte de la app puede entrar. El rol de la sesión actual se recuerda en SharedPreferences para no
 * consultar la red cada vez que se abre una pantalla.
 */
public final class AuthRepository {

    public static final String COLLECTION_USERS = "users";

    public static final String ROLE_CLIENT = "cliente";
    public static final String ROLE_DRIVER = "taxista";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_SUPERADMIN = "superadmin";

    private static final String PREFS_NAME = "hg_auth";
    private static final String KEY_ROLE = "rol";

    public interface Callback {
        void onSuccess();

        /** @param message texto listo para mostrar al usuario */
        void onError(String message);
    }

    private AuthRepository() {
    }

    /** true si hay sesión de Firebase y fue iniciada con ese rol. */
    public static boolean isSignedInAs(Context context, String role) {
        return FirebaseAuth.getInstance().getCurrentUser() != null
                && role.equals(prefs(context).getString(KEY_ROLE, null));
    }

    public static void signOut(Context context) {
        FirebaseAuth.getInstance().signOut();
        prefs(context).edit().remove(KEY_ROLE).apply();
    }

    /** Inicia sesión y comprueba que la cuenta tenga el rol pedido; si no, cierra la sesión y avisa. */
    public static void login(Context context, String email, String password, String role,
                             @NonNull Callback callback) {
        Context app = context.getApplicationContext();
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError("No se pudo iniciar sesión");
                        return;
                    }
                    FirebaseFirestore.getInstance().collection(COLLECTION_USERS).document(user.getUid()).get()
                            .addOnSuccessListener(doc -> {
                                String actual = doc.getString("rol");
                                if (actual == null) {
                                    signOut(app);
                                    callback.onError("Tu cuenta no tiene perfil en HotelGo");
                                } else if (!actual.equals(role)) {
                                    signOut(app);
                                    callback.onError("Esta cuenta es de " + actual + ", no de " + role);
                                } else {
                                    prefs(app).edit().putString(KEY_ROLE, role).apply();
                                    callback.onSuccess();
                                }
                            })
                            .addOnFailureListener(e -> {
                                signOut(app);
                                callback.onError(describe(e));
                            });
                })
                .addOnFailureListener(e -> callback.onError(describe(e)));
    }

    /** Crea la cuenta en Auth y guarda su perfil (con el rol) en Firestore; queda con la sesión iniciada. */
    public static void register(Context context, String email, String password, String role,
                                Map<String, Object> profile, @NonNull Callback callback) {
        Context app = context.getApplicationContext();
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError("No se pudo crear la cuenta");
                        return;
                    }
                    Map<String, Object> doc = new HashMap<>(profile);
                    doc.put("email", email);
                    doc.put("rol", role);
                    doc.put("creadoEn", System.currentTimeMillis());
                    FirebaseFirestore.getInstance().collection(COLLECTION_USERS).document(user.getUid())
                            .set(doc)
                            .addOnSuccessListener(v -> {
                                prefs(app).edit().putString(KEY_ROLE, role).apply();
                                callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                // Sin perfil la cuenta no sirve: se borra para poder reintentar con el mismo correo
                                user.delete();
                                signOut(app);
                                callback.onError("No se pudo guardar tu perfil: " + describe(e));
                            });
                })
                .addOnFailureListener(e -> callback.onError(describe(e)));
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String describe(@Nullable Exception e) {
        if (e instanceof FirebaseAuthInvalidUserException || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Correo o contraseña incorrectos";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Ya existe una cuenta con ese correo";
        }
        if (e instanceof FirebaseNetworkException) {
            return "Sin conexión. Revisa tu internet";
        }
        return e != null && e.getMessage() != null ? e.getMessage() : "Ocurrió un error";
    }
}
