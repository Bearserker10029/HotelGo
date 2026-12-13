package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

/**
 * Colección "cuentas": une la cuenta de Firebase Authentication (uid) con el rol que tiene en HotelGo.
 * También consulta "usuarios" para vincular a un administrador que creó el superadmin.
 */
public final class CuentaFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "cuentas";

    public static final String ROL_CLIENTE = "cliente";
    public static final String ROL_TAXISTA = "taxista";
    public static final String ROL_ADMIN = "admin";
    public static final String ROL_SUPERADMIN = "superadmin";

    public interface OnCuenta {
        /** @param cuenta null si el documento no existe (primer ingreso) */
        void onResultado(CuentaDto cuenta);

        void onError(Exception e);
    }

    public interface OnAdmin {
        /** @param admin null si el superadmin no creó un administrador con ese correo */
        void onResultado(UsuarioDto admin);

        void onError(Exception e);
    }

    private CuentaFirestore() {
    }

    /** get() de cuentas/{uid}. */
    public static void obtener(String uid, OnCuenta callback) {
        FirebaseFirestore.getInstance().collection(COLECCION).document(uid).get()
                .addOnSuccessListener(doc -> callback.onResultado(doc.exists() ? doc.toObject(CuentaDto.class) : null))
                .addOnFailureListener(callback::onError);
    }

    /** set() de cuentas/{uid}: el primer ingreso de un usuario queda registrado con su rol. */
    public static void crear(String uid, CuentaDto cuenta, Runnable onListo, OnError onError) {
        cuenta.setCreadaEn(System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection(COLECCION).document(uid).set(cuenta)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Cuenta " + uid + " registrada con rol " + cuenta.getRol());
                    onListo.run();
                })
                .addOnFailureListener(onError::onError);
    }

    public interface OnError {
        void onError(Exception e);
    }

    /**
     * update() de cuentas/{uid}: una cuenta que ya existía como huésped o taxista pasa a admin o superadmin
     * (el superadmin la dio de alta después de que el usuario entró por primera vez).
     */
    public static void ascender(String uid, String rol, int usuarioId, Runnable onListo, OnError onError) {
        FirebaseFirestore.getInstance().collection(COLECCION).document(uid)
                .update("rol", rol, "usuarioId", usuarioId)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Cuenta " + uid + " ascendida a " + rol);
                    onListo.run();
                })
                .addOnFailureListener(onError::onError);
    }

    public interface OnCuentas {
        void onResultado(java.util.List<CuentaDto> cuentas);

        void onError(Exception e);
    }

    /** get() de las cuentas de un rol (clientes) para la lista de usuarios del superadmin. */
    public static void listarPorRol(String rol, OnCuentas callback) {
        FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("rol", rol).get()
                .addOnSuccessListener(result -> {
                    java.util.List<CuentaDto> lista = new java.util.ArrayList<>();
                    for (QueryDocumentSnapshot doc : result) {
                        CuentaDto cuenta = doc.toObject(CuentaDto.class);
                        cuenta.setUid(doc.getId());
                        lista.add(cuenta);
                    }
                    callback.onResultado(lista);
                })
                .addOnFailureListener(callback::onError);
    }

    /** El superadmin activa o suspende una cuenta: update() solo del campo "activo". */
    /**
     * El nombre que la persona puso en su perfil pasa a su cuenta (y, si es admin de hotel, a su ficha en
     * "usuarios"): es lo que muestra el superadmin en la lista de usuarios.
     */
    public static void cambiarNombre(String uid, String nombre) {
        com.google.firebase.firestore.DocumentReference cuenta =
                FirebaseFirestore.getInstance().collection(COLECCION).document(uid);
        cuenta.update("nombre", nombre)
                .addOnFailureListener(e -> android.util.Log.w("CuentaFirestore", "No se guardó el nombre", e));
        cuenta.get().addOnSuccessListener(doc -> {
            Long usuarioId = doc.getLong("usuarioId");
            if (!"admin".equals(doc.getString("rol")) || usuarioId == null) return;
            FirebaseFirestore.getInstance().collection("usuarios").document(String.valueOf(usuarioId))
                    .update("nombre", nombre)
                    .addOnFailureListener(e -> android.util.Log.w("CuentaFirestore", "No se guardó el nombre", e));
        });
    }

    public static void cambiarActivo(String uid, boolean activo, Runnable onListo, OnError onError) {
        FirebaseFirestore.getInstance().collection(COLECCION).document(uid)
                .update("activo", activo)
                .addOnSuccessListener(unused -> onListo.run())
                .addOnFailureListener(onError::onError);
    }

    /** Busca en "usuarios" un administrador de hotel con ese correo (lo crea el superadmin con su CRUD). */
    public static void buscarAdminPorCorreo(String correo, OnAdmin callback) {
        FirebaseFirestore.getInstance().collection(UsuarioFirestore.COLECCION)
                .whereEqualTo("correo", correo.toLowerCase())
                .whereEqualTo("rol", User.ROL_ADMIN)
                .get()
                .addOnSuccessListener(result -> {
                    UsuarioDto admin = null;
                    for (QueryDocumentSnapshot doc : result) {
                        admin = doc.toObject(UsuarioDto.class);
                    }
                    callback.onResultado(admin);
                })
                .addOnFailureListener(callback::onError);
    }

    /** get() de usuarios/{id}: para revisar que el administrador vinculado siga existiendo y activo. */
    public static void obtenerAdmin(int usuarioId, OnAdmin callback) {
        FirebaseFirestore.getInstance().collection(UsuarioFirestore.COLECCION)
                .document(String.valueOf(usuarioId)).get()
                .addOnSuccessListener((DocumentSnapshot doc) ->
                        callback.onResultado(doc.exists() ? doc.toObject(UsuarioDto.class) : null))
                .addOnFailureListener(callback::onError);
    }
}
