package com.example.hotelgo.admin;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewTreeLifecycleOwner;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.profile.ProfileAvatar;

/** Encabezado común (layout admin_header) de las pestañas del Admin: sección, hotel y acceso al perfil. */
public final class AdminHeader {

    private AdminHeader() {
    }

    public static void bind(@NonNull View root, @NonNull String title) {
        ((TextView) root.findViewById(R.id.tvAdminHeaderTitle)).setText(title);
        com.example.hotelgo.model.Hotel hotel = AdminHotelRepository.getHotel();
        ((TextView) root.findViewById(R.id.tvAdminHeaderSubtitle)).setText(hotel != null ? hotel.getName() : "Sin hotel asignado");
        // Navegación por id de destino: funciona igual desde cualquier pestaña
        root.findViewById(R.id.btnAdminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.adminProfileFragment));

        // La foto se edita en el perfil: se pinta ahora y cada vez que la pestaña vuelve a verse
        refreshAvatar(root);
        LifecycleOwner owner = ViewTreeLifecycleOwner.get(root);
        if (owner != null) {
            owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
                @Override
                public void onResume(@NonNull LifecycleOwner o) {
                    refreshAvatar(root);
                }
            });
        }
    }

    private static void refreshAvatar(View root) {
        ImageView avatar = root.findViewById(R.id.imgAdminHeaderAvatar);
        if (avatar != null) ProfileAvatar.applyHeader(avatar, ProfileRepository.ROLE_ADMIN);
    }
}
