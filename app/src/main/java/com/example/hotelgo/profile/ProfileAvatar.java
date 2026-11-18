package com.example.hotelgo.profile;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;
import com.example.hotelgo.data.ProfileRepository;

import java.io.File;

/** Muestra la foto de perfil del rol en un ImageView, si la persona subió una. */
public final class ProfileAvatar {

    private ProfileAvatar() {
    }

    /**
     * Si hay foto guardada la pinta (recortada al círculo) y devuelve true; si no, no toca el ImageView
     * y conserva su imagen por defecto. La foto pesa a lo sumo 512 px, así que decodificarla es barato.
     */
    public static boolean apply(ImageView imageView, String role) {
        File file = ProfileRepository.photoFile(imageView.getContext(), role);
        if (!file.exists()) return false;
        Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());
        if (bitmap == null) return false;

        imageView.setImageTintList(null);        // el ícono por defecto va teñido; la foto no
        imageView.setPadding(0, 0, 0, 0);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setClipToOutline(true);
        imageView.setImageBitmap(bitmap);
        return true;
    }

    /**
     * Para el botón de perfil de un encabezado (círculo de 44 dp): pinta la foto si hay una y, si no (o si se
     * acaba de eliminar), vuelve al ícono por defecto con su tinte y margen. Así el encabezado siempre refleja la foto
     * actual cuando se vuelve a la pantalla.
     */
    public static void applyHeader(ImageView imageView, String role) {
        if (apply(imageView, role)) return;
        Context context = imageView.getContext();
        int padding = Math.round(10 * context.getResources().getDisplayMetrics().density);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setImageResource(R.drawable.ic_person);
        imageView.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.hg_gold_dark)));
        imageView.setPadding(padding, padding, padding, padding);
    }
}
