package com.example.hotelgo.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Copia en Firestore de los datos personales de cada cuenta (colección "preferencias", un documento por uid):
 * perfil, favoritos, tarjetas (solo marca y últimos 4 dígitos), direcciones, respuestas rápidas,
 * notificaciones y cargos extra aún sin cobrar. El celular conserva su copia local; al entrar manda lo que
 * haya en la nube y, lo que la cuenta aún no tenga allí, se sube desde el celular.
 */
public final class PrefsSync {
    private static final String TAG = "PrefsSync";
    static final String PROFILES = "perfiles";
    static final String FAVORITES = "favoritos";
    static final String CARDS = "tarjetas";
    static final String ADDRESSES = "direcciones";
    static final String REPLIES = "respuestas";
    static final String NOTIFICATIONS = "notificaciones";
    static final String CHARGES = "cargosPendientes";

    private static ListenerRegistration registration;
    private static String listeningUid;

    private PrefsSync() {}

    /** Sigue a la sesión: escucha el documento de quien entra y deja de hacerlo al salir. */
    public static void install(Context context) {
        Context app = context.getApplicationContext();
        FirebaseAuth.getInstance().addAuthStateListener(auth -> listen(app, auth.getCurrentUser()));
    }

    private static synchronized void listen(Context app, FirebaseUser user) {
        String uid = user == null ? null : user.getUid();
        if (java.util.Objects.equals(uid, listeningUid)) return;
        if (registration != null) registration.remove();
        registration = null;
        listeningUid = uid;
        if (uid == null) return;
        registration = document(uid).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                Log.w(TAG, "No se pudieron leer las preferencias", error);
                return;
            }
            // Desde el caché "no existe" no dice nada: se espera la respuesta del servidor
            if (!snapshot.exists() && snapshot.getMetadata().isFromCache()) return;
            apply(app, snapshot);
        });
    }

    private static void apply(Context app, DocumentSnapshot snapshot) {
        ProfileRepository.sync(app, snapshot.get(PROFILES));
        FavoritesRepository.sync(app, snapshot.get(FAVORITES));
        PaymentRepository.sync(app, snapshot.get(CARDS));
        AddressRepository.sync(app, snapshot.get(ADDRESSES));
        QuickRepliesRepository.sync(app, snapshot.get(REPLIES));
        NotificationRepository.sync(app, snapshot.get(NOTIFICATIONS));
        CheckoutChargeRepository.sync(snapshot.get(CHARGES));
    }

    private static DocumentReference document(String uid) {
        return FirebaseFirestore.getInstance().collection("preferencias").document(uid);
    }

    /** Reemplaza ese campo del documento (sin tocar los demás). */
    static void save(String field, Object value) {
        write(Collections.singletonMap(field, value), field);
    }

    /** Reemplaza solo el perfil de ese rol. */
    static void saveProfile(String role, Map<String, String> profile) {
        write(Collections.singletonMap(PROFILES, Collections.singletonMap(role, profile)), PROFILES + "." + role);
    }

    private static void write(Map<String, ?> data, String field) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        document(user.getUid()).set(data, SetOptions.mergeFields(field))
                .addOnFailureListener(e -> Log.w(TAG, "No se guardó " + field, e));
    }
}
