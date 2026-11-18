package com.example.hotelgo.superadmin.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.TaxistaAdminRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.SuperadminNotifications;

public class SuperadminUserDetailsFragment extends Fragment {

    public static final String ARG_USER_ID = "userId";

    public static Bundle args(int userId) {
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_user_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Usuario tocado en la lista
        int userId = getArguments() != null ? getArguments().getInt(ARG_USER_ID, 1) : 1;
        User user = UserRepository.findByIdOrNull(userId);
        if (user == null) {
            // p. ej. una notificación de un administrador que ya se eliminó
            Toast.makeText(requireContext(), "Este usuario ya no existe", Toast.LENGTH_SHORT).show();
            view.post(() -> Navigation.findNavController(view).navigateUp());
            return;
        }
        boolean esAdmin = User.ROL_ADMIN.equals(user.getRol());

        ((TextView) view.findViewById(R.id.tvUserName)).setText(user.getNombre());
        ((TextView) view.findViewById(R.id.tvUserEmail)).setText(user.getEmail());
        ((TextView) view.findViewById(R.id.tvUserRole)).setText(user.getRol());
        ((TextView) view.findViewById(R.id.tvUserHotel)).setText(user.getHotelAsignado() != null
                ? user.getHotelAsignado() : esAdmin ? "Sin hotel asignado" : "No aplica");
        ((TextView) view.findViewById(R.id.tvUserRegistered)).setText(user.getFechaRegistro());
        ((TextView) view.findViewById(R.id.tvUserLastLogin)).setText(user.getUltimoLogin());

        // Volver a la lista de usuarios
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // CRUD de administradores: Editar y Eliminar solo para "Admin Hotel"
        view.findViewById(R.id.layoutAdminActions).setVisibility(esAdmin ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.btnEditAdmin).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_userDetails_to_adminForm,
                        SuperadminAdminFormFragment.argsEditar(user.getId())));
        view.findViewById(R.id.btnDeleteAdmin).setOnClickListener(v -> confirmarEliminar(user));

        // Lógica visual del Switch de estado de cuenta
        SwitchCompat switchUserStatus = view.findViewById(R.id.switchUserStatus);
        TextView tvAccountStatus = view.findViewById(R.id.tvAccountStatus);

        // Estado inicial del usuario (sin disparar el Toast)
        switchUserStatus.setChecked(user.isActivo());
        pintarEstado(tvAccountStatus, user.isActivo());

        switchUserStatus.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!buttonView.isPressed()) return; // cambios hechos por código (revertir un error) no cuentan
            if (!esAdmin) {
                cambiarEstadoRemoto(user, isChecked, switchUserStatus, tvAccountStatus);
                return;
            }
            UserRepository.setActivo(requireContext(), user, isChecked);
            LogFirestore.agregar((isChecked ? "Activó" : "Suspendió") + " al usuario " + user.getNombre(),
                    SuperadminLog.TYPE_SYSTEM,
                    "La cuenta de " + user.getNombre() + " (" + user.getRol() + ") quedó "
                            + (isChecked ? "activa." : "suspendida."),
                    "Gestión de usuarios");
            pintarEstado(tvAccountStatus, isChecked);

            //Notificación al suspender / activar usuario
            SuperadminNotifications.notifyUserStatusChanged(requireContext(), user.getId(), user.getNombre(), isChecked);

            Toast.makeText(requireContext(), isChecked ? "Usuario activado" : "Usuario suspendido",
                    Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * Clientes: update() de cuentas/{uid}.activo en Firestore. Taxistas: PATCH /api/taxistas/{id}/estado en la web.
     * El cambio solo se muestra cuando el servidor lo confirma; si falla, el interruptor vuelve a como estaba.
     */
    private void cambiarEstadoRemoto(User user, boolean activar, SwitchCompat sw, TextView tvEstado) {
        sw.setEnabled(false);
        Context contexto = requireContext().getApplicationContext();
        Runnable alConfirmar = () -> {
            UserRepository.setActivoLocal(user, activar);
            LogFirestore.agregar((activar ? "Activó" : "Suspendió") + " al usuario " + user.getNombre(),
                    SuperadminLog.TYPE_SYSTEM,
                    "La cuenta de " + user.getNombre() + " (" + user.getRol() + ") quedó "
                            + (activar ? "activa." : "suspendida."), "Gestión de usuarios");
            SuperadminNotifications.notifyUserStatusChanged(contexto, user.getId(), user.getNombre(), activar);
            if (!isAdded()) return;
            sw.setEnabled(true);
            pintarEstado(tvEstado, activar);
            Toast.makeText(contexto, activar ? "Usuario activado" : "Usuario suspendido", Toast.LENGTH_SHORT).show();
        };
        java.util.function.Consumer<String> alFallar = mensaje -> {
            if (!isAdded()) return;
            sw.setEnabled(true);
            sw.setChecked(user.isActivo()); // vuelve al estado real
            pintarEstado(tvEstado, user.isActivo());
            Toast.makeText(contexto, mensaje, Toast.LENGTH_LONG).show();
        };

        if (User.ROL_TAXISTA.equals(user.getRol())) {
            TaxistaAdminRepository.cambiarEstado(user.getTaxistaId(), activar, (ok, mensaje) -> {
                if (ok) alConfirmar.run(); else alFallar.accept(mensaje);
            });
        } else {
            CuentaFirestore.cambiarActivo(user.getUid(), activar, alConfirmar, e -> alFallar.accept(
                    "No se pudo cambiar el estado del cliente. Revisa las reglas de Firestore y tu conexión."));
        }
    }

    /** CRUD - Eliminar: confirmación, borrado local + delete() en Firestore y registro en logs. */
    private void confirmarEliminar(User admin) {
        String detalleHotel = admin.getHotelAsignado() != null
                ? " El hotel " + admin.getHotelAsignado() + " quedará sin administrador." : "";
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar administrador")
                .setMessage("¿Eliminar a " + admin.getNombre() + "? Esta acción no se puede deshacer." + detalleHotel)
                .setPositiveButton("Eliminar", (d, w) -> {
                    UserRepository.deleteAdmin(requireContext(), admin);
                    LogFirestore.agregar("Eliminó al administrador " + admin.getNombre(), SuperadminLog.TYPE_WARNING,
                            "Se eliminó la cuenta de " + admin.getNombre() + " (" + admin.getEmail() + ")."
                                    + detalleHotel, "Gestión de usuarios");
                    Toast.makeText(requireContext(), "Administrador eliminado", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).navigateUp();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void pintarEstado(TextView tvAccountStatus, boolean activo) {
        tvAccountStatus.setText(activo ? "Activo" : "Suspendido");
        tvAccountStatus.setTextColor(requireContext().getColor(activo ? R.color.hg_green : R.color.hg_red));
    }
}
