package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.User;
import com.google.firebase.firestore.FirebaseFirestore;

/** Colección "usuarios": el superadmin guarda con set() (id = id del usuario) cada cambio de estado o de hotel. */
public final class UsuarioFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "usuarios";

    private UsuarioFirestore() {
    }

    public static void guardar(User user) {
        UsuarioDto usuario = new UsuarioDto();
        usuario.setId(user.getId());
        usuario.setNombre(user.getNombre());
        usuario.setCorreo(user.getEmail());
        usuario.setRol(user.getRol());
        usuario.setActivo(user.isActivo());
        usuario.setHotelAsignado(user.getHotelAsignado());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(user.getId()))
                .set(usuario)
                .addOnSuccessListener(unused -> Log.d(TAG, "Usuario " + user.getNombre()
                        + " guardado (activo=" + user.isActivo() + ")"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el usuario " + user.getId(), e));
    }
}
