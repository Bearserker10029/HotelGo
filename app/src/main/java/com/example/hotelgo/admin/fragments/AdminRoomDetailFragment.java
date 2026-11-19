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

        render(view, room);
        view.findViewById(R.id.btnToggleMantenimiento).setOnClickListener(v -> alternarMantenimiento(view, room));
    }

    private void render(View view, Room room) {
        text(view, R.id.tvDetailNumero, room.getNumero());
        text(view, R.id.tvDetailTipo, room.getTipo());
        text(view, R.id.tvDetailTipoValor, room.getTipo());
        text(view, R.id.tvDetailCapacidad, room.getCapacidad());
        text(view, R.id.tvDetailArea, room.getArea() + " m²");
        text(view, R.id.tvDetailPrecio, room.getPrecio());
        text(view, R.id.tvDetailEstado, estadoLabel(room.getEstadoEfectivo()));

        TextView badge = view.findViewById(R.id.tvDetailEstadoBadge);
        badge.setText(estadoLabel(room.getEstadoEfectivo()));
        badge.setTextColor(ContextCompat.getColor(requireContext(), estadoColor(room.getEstadoEfectivo())));
        badge.setBackgroundResource(estadoFondo(room.getEstadoEfectivo()));

        boolean enMantenimiento = "maintenance".equals(room.getEstadoEfectivo());
        ((TextView) view.findViewById(R.id.btnToggleMantenimiento)).setText(
                enMantenimiento ? "Quitar de mantenimiento" : "Poner en mantenimiento");
    }

    /**
     * Pone la habitación en mantenimiento (los clientes ya no la ven ni pueden reservarla) o la vuelve a dejar
     * disponible. No se permite si está ocupada o si tiene noches reservadas de hoy en adelante.
     */
    private void alternarMantenimiento(View view, Room room) {
        if ("maintenance".equals(room.getEstadoEfectivo())) {
            aplicarEstado(view, room, "available", "Quitó de mantenimiento la habitación " + room.getNumero());
            return;
        }
        if ("occupied".equals(room.getEstadoEfectivo()) || "reserved".equals(room.getEstadoEfectivo())) {
            avisar("Habitación ocupada", room.getNumero() + " está ocupada ahora. Podrás ponerla en mantenimiento "
                    + "cuando el huésped haga el checkout.");
            return;
        }
        view.findViewById(R.id.btnToggleMantenimiento).setEnabled(false);
        String hoy = java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString();
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("ocupacion")
                .whereEqualTo("hotelId", room.getHotelId())
                .whereEqualTo("habitacionId", room.getId())
                .get()
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;
                    view.findViewById(R.id.btnToggleMantenimiento).setEnabled(true);
                    if (!task.isSuccessful()) {
                        avisar("No se pudo comprobar", "No se pudo revisar si la habitación tiene reservas. "
                                + "Revisa tu conexión e inténtalo de nuevo.");
                        return;
                    }
                    String proxima = null;
                    String codigo = null;
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : task.getResult()) {
                        String fecha = doc.getString("fecha");
                        if (fecha != null && fecha.compareTo(hoy) >= 0 && (proxima == null || fecha.compareTo(proxima) < 0)) {
                            proxima = fecha;
                            codigo = doc.getString("reservaCodigo");
                        }
                    }
                    if (proxima != null) {
                        avisar("Tiene reservas", room.getNumero() + " tiene noches reservadas desde el " + proxima
                                + (codigo != null ? " (reserva " + codigo + ")" : "")
                                + ". Cancela o reubica esas reservas antes de ponerla en mantenimiento.");
                        return;
                    }
                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                            .setTitle("Poner en mantenimiento")
                            .setMessage(room.getNumero() + " dejará de aparecer para los clientes y no se podrá reservar.")
                            .setPositiveButton("Poner en mantenimiento", (d, w) -> aplicarEstado(view, room,
                                    "maintenance", "Puso en mantenimiento la habitación " + room.getNumero()))
                            .setNegativeButton("Cancelar", null)
                            .show();
                });
    }

    private void aplicarEstado(View view, Room room, String estado, String accionLog) {
        room.setEstado(estado);
        RoomRepository.updateAdminRoom(room);
        com.example.hotelgo.firestore.HabitacionFirestore.guardar(room);
        com.example.hotelgo.firestore.LogFirestore.evento(com.example.hotelgo.firestore.CuentaFirestore.ROL_ADMIN,
                accionLog, "Estado de la habitación " + room.getNumero() + ": " + estadoLabel(estado) + ".",
                "Habitaciones");
        render(view, room);
        android.widget.Toast.makeText(requireContext(), "maintenance".equals(estado)
                ? "Habitación en mantenimiento" : "Habitación disponible", android.widget.Toast.LENGTH_SHORT).show();
    }

    private void avisar(String titulo, String mensaje) {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(titulo).setMessage(mensaje).setPositiveButton("Entendido", null).show();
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
            case "reserved": return "Reservada (pendiente)";
            case "maintenance": return "Mantenimiento";
            default: return estado;
        }
    }

    private static int estadoColor(String estado) {
        switch (estado) {
            case "available": return R.color.hg_green;
            case "occupied": return R.color.hg_orange;
            case "reserved": return R.color.hg_gold_dark;
            default: return R.color.hg_red;
        }
    }

    private static int estadoFondo(String estado) {
        switch (estado) {
            case "available": return R.drawable.bg_badge_green;
            case "occupied": return R.drawable.bg_badge_gold;
            case "reserved": return R.drawable.bg_badge_gold;
            default: return R.drawable.bg_badge_red;
        }
    }
}
