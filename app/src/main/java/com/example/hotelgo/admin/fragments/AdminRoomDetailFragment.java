package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.R;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;

/** Detalle de una habitación del inventario del hotel (antes se mostraba en un diálogo). */
public class AdminRoomDetailFragment extends Fragment {

    public static final String ARG_ROOM_ID = "roomId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        Room room = findRoom(requireArguments().getString(ARG_ROOM_ID));
        if (room == null) {
            NavHostFragment.findNavController(this).navigateUp(); // la habitación ya no existe
            return;
        }

        text(view, R.id.tvDetailNumero, room.getNumero());
        text(view, R.id.tvDetailTipo, room.getTipo());
        text(view, R.id.tvDetailTipoValor, room.getTipo());
        text(view, R.id.tvDetailCapacidad, room.getCapacidad());
        text(view, R.id.tvDetailArea, room.getArea() + " m²");
        text(view, R.id.tvDetailPrecio, room.getPrecio());
        text(view, R.id.tvDetailEstado, estadoLabel(room.getEstado()));

        TextView badge = view.findViewById(R.id.tvDetailEstadoBadge);
        badge.setText(estadoLabel(room.getEstado()));
        badge.setTextColor(ContextCompat.getColor(requireContext(), estadoColor(room.getEstado())));
        badge.setBackgroundResource(estadoFondo(room.getEstado()));
    }

    @Nullable
    private static Room findRoom(@Nullable String numero) {
        if (numero == null) return null;
        for (Room r : RoomRepository.getAdminRooms()) {
            if (numero.equalsIgnoreCase(r.getNumero())) return r;
        }
        return null;
    }

    private static void text(View root, int id, String value) {
        ((TextView) root.findViewById(id)).setText(value);
    }

    private static String estadoLabel(String estado) {
        switch (estado) {
            case "available": return "Disponible";
            case "occupied": return "Ocupada";
            case "maintenance": return "Mantenimiento";
            default: return estado;
        }
    }

    private static int estadoColor(String estado) {
        switch (estado) {
            case "available": return R.color.hg_green;
            case "occupied": return R.color.hg_orange;
            default: return R.color.hg_red;
        }
    }

    private static int estadoFondo(String estado) {
        switch (estado) {
            case "available": return R.drawable.bg_badge_green;
            case "occupied": return R.drawable.bg_badge_gold;
            default: return R.drawable.bg_badge_red;
        }
    }
}
