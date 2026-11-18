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
        // Navegación por id de destino: funciona igual desde cualquier pestaña
        root.findViewById(R.id.btnAdminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.adminProfileFragment));
    }
}
