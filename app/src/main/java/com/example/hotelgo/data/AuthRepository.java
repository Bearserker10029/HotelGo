package com.example.hotelgo.data;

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
 * en Firestore, colección "users", con el uid de Auth como id del documento.
 */
public final class AuthRepository {

    public static final String COLLECTION_USERS = "users";
    public static final String ROLE_CLIENT = "cliente";

    public interface Callback {
        void onSuccess();

        /** @param message texto listo para mostrar al usuario */
        void onError(String message);
    }

    private AuthRepository() {
    }

    public static boolean isSignedIn() {
        return FirebaseAuth.getInstance().getCurrentUser() != null;
    }

    public static void signOut() {
        FirebaseAuth.getInstance().signOut();
    }

    public static void login(String email, String password, @NonNull Callback callback) {
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(describe(e)));
    }

    /** Crea la cuenta en Auth y guarda su perfil en Firestore; si el perfil falla, la cuenta queda creada igualmente. */
    public static void registerClient(String email, String password, Map<String, Object> profile,
                                      @NonNull Callback callback) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError("No se pudo crear la cuenta");
                        return;
                    }
                    Map<String, Object> doc = new HashMap<>(profile);
                    doc.put("email", email);
                    doc.put("rol", ROLE_CLIENT);
                    doc.put("creadoEn", System.currentTimeMillis());
                    FirebaseFirestore.getInstance().collection(COLLECTION_USERS).document(user.getUid())
                            .set(doc)
                            .addOnSuccessListener(v -> callback.onSuccess())
                            .addOnFailureListener(e -> callback.onError(
                                    "Cuenta creada, pero no se pudo guardar tu perfil: " + describe(e)));
                })
                .addOnFailureListener(e -> callback.onError(describe(e)));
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
