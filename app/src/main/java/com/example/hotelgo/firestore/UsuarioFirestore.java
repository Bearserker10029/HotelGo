package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Colección "usuarios" (id del documento = id del usuario). CRUD de administradores del superadmin:
 * - Crear / Editar: set() → crea el documento o lo reemplaza entero con los datos nuevos
 * - Leer: get() de los administradores (whereEqualTo por rol)
 * - Eliminar: delete() del documento
 */
public final class UsuarioFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "usuarios";

    public interface OnUsuarios {
        void onResultado(List<UsuarioDto> usuarios);
    }

    private UsuarioFirestore() {
    }

    /** Crear o editar: set() con el id del usuario. */
    public static void guardar(User user) {
        UsuarioDto usuario = new UsuarioDto();
        usuario.setId(user.getId());
        usuario.setNombre(user.getNombre());
        // En minúsculas: el login busca al admin por este campo con el correo de la cuenta en minúsculas
        usuario.setCorreo(user.getEmail() != null ? user.getEmail().trim().toLowerCase() : null);
        usuario.setRol(user.getRol());
        usuario.setActivo(user.isActivo());
        usuario.setHotelAsignado(user.getHotelAsignado());
        usuario.setHotelAsignadoId(user.getHotelAsignadoId());
        usuario.setFechaRegistro(user.getFechaRegistro());
        usuario.setUltimoLogin(user.getUltimoLogin());
        usuario.setClaveTemporal(user.isClaveTemporal());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(user.getId()))
                .set(usuario)
                .addOnSuccessListener(unused -> Log.d(TAG, "Usuario " + user.getNombre()
                        + " guardado (activo=" + user.isActivo() + ")"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el usuario " + user.getId(), e));
    }

    /** El administrador ya cambió su contraseña temporal: deja de pedírsela al entrar. */
    public static void marcarClaveCambiada(int id) {
        java.util.Map<String, Object> campo = new java.util.HashMap<>();
        campo.put("claveTemporal", false);
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(id))
                .set(campo, com.google.firebase.firestore.SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo marcar la clave del usuario " + id, e));
    }

    /** Leer: get() de los administradores de hotel. */
    public static void obtenerAdmins(OnUsuarios onUsuarios) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .whereEqualTo("rol", User.ROL_ADMIN)
                .get()
                .addOnCompleteListener(task -> {
                    List<UsuarioDto> admins = new ArrayList<>();
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            admins.add(document.toObject(UsuarioDto.class));
                        }
                        Log.d(TAG, admins.size() + " administradores leídos de Firestore");
                    } else {
                        Log.d(TAG, "Error getting documents: ", task.getException());
                    }
                    onUsuarios.onResultado(admins);
                });
    }

    /**
     * Migración: un administrador vinculado por nombre (documento de antes de que existiera hotelAsignadoId)
     * se resolvió por nombre en este celular; se completa el id para que las próximas lecturas (y las reglas
     * de Firestore) ya no dependan del nombre.
     */
    public static void migrarHotelId(int usuarioId, int hotelId) {
        java.util.Map<String, Object> campo = new java.util.HashMap<>();
        campo.put("hotelAsignadoId", hotelId);
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(usuarioId))
                .set(campo, com.google.firebase.firestore.SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo migrar el hotelAsignadoId del usuario " + usuarioId, e));
    }

    /** Eliminar: delete() borra el documento entero (no queda ni el id). */
    public static void eliminar(int id) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(id))
                .delete()
                .addOnSuccessListener(unused -> Log.d(TAG, "Usuario " + id + " eliminado de Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo eliminar el usuario " + id, e));
    }
}
