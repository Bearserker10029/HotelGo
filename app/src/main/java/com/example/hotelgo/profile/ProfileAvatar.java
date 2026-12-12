package com.example.hotelgo.profile;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import com.example.hotelgo.data.ProfileRepository;

import java.io.File;

/** Muestra la foto de perfil del rol en un ImageView, si la persona subió una. */
public final class ProfileAvatar {

    /** Claves (archivo local) para las que ya se intentó bajar la foto en esta sesión: no se repite en cada pantalla. */
    private static final java.util.Set<String> intentadas = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ProfileAvatar() {
    }

    /** El celular no tiene la foto (otro dispositivo o app reinstalada): se baja de S3 si existe y se vuelve a pintar. */
    private static void traerDeLaNube(ImageView imageView, String role, File file) {
        if (!intentadas.add(file.getName())) return;
        com.example.hotelgo.storage.FotoStorage.descargarPerfil(imageView.getContext(), role, file, hayFoto -> {
            if (hayFoto) apply(imageView, role);
        });
    }

    /**
     * Si hay foto guardada la pinta (recortada al círculo) y devuelve true; si no, no toca el ImageView
     * y conserva su imagen por defecto. La foto pesa a lo sumo 512 px, así que decodificarla es barato.
     */
    public static boolean apply(ImageView imageView, String role) {
        File file = ProfileRepository.photoFile(imageView.getContext(), role);
        if (!file.exists()) {
            traerDeLaNube(imageView, role, file);
            return false;
        }
        Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());
        if (bitmap == null) return false;

        imageView.setImageTintList(null);        // el ícono por defecto va teñido; la foto no
        imageView.setPadding(0, 0, 0, 0);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setClipToOutline(true);
        imageView.setImageBitmap(bitmap);
        return true;
    }
}
