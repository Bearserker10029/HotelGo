package com.example.hotelgo.admin.fragments;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelPhotoAdapter;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.HotelPhoto;
import com.example.hotelgo.storage.FotoStorage;

import java.util.List;

/** Pestaña "Fotos" de Mi hotel; el enunciado exige un mínimo de 4 fotos. */
public class AdminPhotosFragment extends Fragment {

    private static final int MAX_PICK = 10;

    private RecyclerView rvPhotos;
    private View root;
    private Runnable alCambiar;

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (alCambiar != null) com.example.hotelgo.data.HotelPhotoRepository.removeListener(alCambiar);
    }

    // Selector de fotos del sistema (sin permisos de almacenamiento en Android 14+)
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK), uris -> {
                if (uris == null || uris.isEmpty()) return;
                android.content.Context app = requireContext().getApplicationContext();
                int n = AdminHotelRepository.getPhotos().size();
                int hotelId = AdminHotelRepository.getHotelId();
                int[] pendientes = {uris.size()};
                int[] agregadas = {0};
                Toast.makeText(app, "Subiendo fotos…", Toast.LENGTH_SHORT).show();
                for (Uri uri : uris) {
                    String caption = "Foto " + (++n);
                    Runnable alTerminar = () -> {
                        if (--pendientes[0] > 0) return;
                        Toast.makeText(app, agregadas[0] == 0 ? "No se pudo agregar la foto"
                                : agregadas[0] + (agregadas[0] == 1 ? " foto agregada" : " fotos agregadas"),
                                Toast.LENGTH_SHORT).show();
                        showPhotos();
                    };
                    if (hotelId == 0) { // hotel todavía sin guardar: no hay carpeta a la que subir
                        if (agregarIncrustada(app, uri, caption)) agregadas[0]++;
                        alTerminar.run();
                        continue;
                    }
                    FotoStorage.subir(app, uri, "hoteles/" + hotelId + "/fotos", new FotoStorage.Resultado() {
                        @Override public void ok(String url) {
                            AdminHotelRepository.addPhoto(new HotelPhoto(url, caption));
                            agregadas[0]++;
                            alTerminar.run();
                        }

                        @Override public void error(Exception e) {
                            // Sin Storage (reglas, sin internet...) se guarda la imagen reducida, como antes
                            android.util.Log.w("AdminPhotos", "No se pudo subir a Storage", e);
                            if (agregarIncrustada(app, uri, caption)) agregadas[0]++;
                            alTerminar.run();
                        }
                    });
                }
            });

    /** Plan B: la imagen reducida dentro del documento de Firestore (una URI de la galería solo sirve en este celular). */
    private static boolean agregarIncrustada(android.content.Context app, Uri uri, String caption) {
        try {
            String data = com.example.hotelgo.util.ReviewPhoto.toDataUri(app, uri);
            AdminHotelRepository.addPhoto(new HotelPhoto(data, caption));
            return true;
        } catch (java.io.IOException | RuntimeException e) {
            android.util.Log.w("AdminPhotos", "No se pudo leer una foto", e);
            return false;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_photos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        // FIX: es una pestaña del ViewPager de Mi hotel: no se dibuja barra superior propia

        rvPhotos = view.findViewById(R.id.rvPhotos);
        rvPhotos.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        showPhotos();
        // Las fotos llegan de Firestore: la lista se vuelve a dibujar cuando cambian (propias o de otro celular)
        alCambiar = this::showPhotos;
        com.example.hotelgo.data.HotelPhotoRepository.addListener(alCambiar);

        view.findViewById(R.id.btnAddPhotos).setOnClickListener(v ->
                pickPhotos.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
    }

    private void showPhotos() {
        if (!isAdded() || getView() == null) return;
        List<HotelPhoto> photos = AdminHotelRepository.getPhotos();
        rvPhotos.setAdapter(new HotelPhotoAdapter(photos, photo -> {
            if (AdminHotelRepository.getPhotos().size() <= AdminHotelRepository.MIN_PHOTOS) {
                Toast.makeText(requireContext(), "El hotel debe tener al menos " + AdminHotelRepository.MIN_PHOTOS
                        + " fotos. Agrega otra antes de eliminar esta.", Toast.LENGTH_LONG).show();
                return;
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Eliminar foto")
                    .setMessage("¿Eliminar \"" + photo.getCaption() + "\"?")
                    .setPositiveButton("Eliminar", (d, w) -> {
                        AdminHotelRepository.removePhoto(photo);
                        showPhotos();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        }));

        boolean ok = photos.size() >= AdminHotelRepository.MIN_PHOTOS;
        root.findViewById(R.id.bannerPhotos).setBackgroundResource(ok ? R.drawable.bg_badge_green : R.drawable.bg_badge_red);
        int color = ContextCompat.getColor(requireContext(), ok ? R.color.hg_green : R.color.hg_red);
        TextView status = root.findViewById(R.id.tvPhotosStatus);
        status.setTextColor(color);
        status.setText(ok
                ? photos.size() + " fotos • cumple el mínimo de " + AdminHotelRepository.MIN_PHOTOS
                : photos.size() + " fotos • faltan " + (AdminHotelRepository.MIN_PHOTOS - photos.size()) + " para el mínimo");
        ImageView icon = root.findViewById(R.id.imgPhotosStatus);
        icon.setImageResource(ok ? R.drawable.ic_check_circle : R.drawable.ic_info);
        icon.setColorFilter(color);
    }
}