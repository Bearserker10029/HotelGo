package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.Room;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

/**
 * Colección "habitaciones" del admin: set() con el número de habitación como id. Registrar o editar la misma
 * habitación escribe el mismo documento.
 */
public final class HabitacionFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "habitaciones";

    private HabitacionFirestore() {
    }

    public static void guardar(Room room) {
        if (room.getHotelId() == 0) {
            Log.w(TAG, "No se guarda " + room.getNumero() + ": aún no se conoce el hotel del admin");
            return;
        }
        HabitacionDto dto = new HabitacionDto();
        dto.setNumero(room.getNumero());
        dto.setTipo(room.getTipo());
        dto.setPrecioNoche(precio(room.getPrecio()));
        dto.setEstado(room.getEstado());
        dto.setAdultos(room.getAdultos());
        dto.setNinos(room.getNinos());
        dto.setArea(room.getArea());
        dto.setHotelId(room.getHotelId());
        // Se conservan las fotos: set() reemplaza el documento entero y sin esto se borraban las de S3
        dto.setImagen(room.getImageName());
        dto.setImagenUrl(room.getImageUrl());
        dto.setActualizadoEn(System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(COLECCION)
                // id = número, igual que la Lambda sembrar-firestore (CA-101, KW-201...). Por eso el número debe ser
                // único en toda la colección: RoomRepository.existsAdminRoom lo valida contra todos los hoteles
                .document(room.getNumero().replace("/", "-"))
                .set(dto)
                .addOnSuccessListener(unused -> Log.d(TAG, room.getNumero() + " guardada en Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar " + room.getNumero(), e));
    }

    public static void guardarTodas(List<Room> rooms) {
        for (Room r : rooms) guardar(r);
    }

    /** "S/ 280" → 280.0 */
    private static double precio(String texto) {
        try {
            return Double.parseDouble(texto.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
