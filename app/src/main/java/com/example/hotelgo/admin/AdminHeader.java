package com.example.hotelgo.admin;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AdminHotelRepository;

/** Encabezado común (layout admin_header) de las pestañas del Admin: sección, hotel y acceso al perfil. */
public final class AdminHeader {

    private AdminHeader() {
    }

    public static void bind(@NonNull View root, @NonNull String title) {
        ((TextView) root.findViewById(R.id.tvAdminHeaderTitle)).setText(title);
        com.example.hotelgo.model.Hotel hotel = AdminHotelRepository.getHotel();
        ((TextView) root.findViewById(R.id.tvAdminHeaderSubtitle)).setText(hotel != null ? hotel.getName() : "Sin hotel asignado");
        // Foto de perfil del admin (si subió una) en lugar del ícono por defecto; se repinta al volver
        // a la pantalla, p. ej. después de "Editar perfil"
        android.widget.ImageView avatar = root.findViewById(R.id.imgHeaderAvatar);
        androidx.lifecycle.LifecycleOwner owner = androidx.lifecycle.ViewTreeLifecycleOwner.get(root);
        if (owner != null) {
            owner.getLifecycle().addObserver((androidx.lifecycle.DefaultLifecycleObserver) new androidx.lifecycle.DefaultLifecycleObserver() {
                @Override public void onResume(@NonNull androidx.lifecycle.LifecycleOwner o) {
                    com.example.hotelgo.profile.ProfileAvatar.apply(avatar, com.example.hotelgo.data.ProfileRepository.ROLE_ADMIN);
                }
            });
        } else {
            com.example.hotelgo.profile.ProfileAvatar.apply(avatar, com.example.hotelgo.data.ProfileRepository.ROLE_ADMIN);
        }
        // Navegación por id de destino: funciona igual desde cualquier pestaña
        root.findViewById(R.id.btnAdminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.adminProfileFragment));
    }
}
