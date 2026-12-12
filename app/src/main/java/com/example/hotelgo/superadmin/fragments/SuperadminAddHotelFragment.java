package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.AdminPicker;
import com.example.hotelgo.superadmin.SuperadminNotifications;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class SuperadminAddHotelFragment extends Fragment {

    private User adminSeleccionado = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_add_hotel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnBack = view.findViewById(R.id.btnBack);
        TextView tvRegistrationDate = view.findViewById(R.id.tvRegistrationDate);
        EditText etHotelName = view.findViewById(R.id.etHotelName);
        EditText etHotelChain = view.findViewById(R.id.etHotelChain);
        EditText etHotelBranch = view.findViewById(R.id.etHotelBranch);
        View btnSelectAdmin = view.findViewById(R.id.btnSelectAdmin);
        TextView tvSelectedAdmin = view.findViewById(R.id.tvSelectedAdmin);
        SwitchCompat switchStatus = view.findViewById(R.id.switchStatus);
        TextView tvAccountStatus = view.findViewById(R.id.tvAccountStatus);
        View btnRegisterHotel = view.findViewById(R.id.btnRegisterHotel);

        // 2. Botón volver
        btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // 3. Fecha actual en zona horaria Lima
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        tvRegistrationDate.setText(sdf.format(new Date()));

        // 4. Switch Activo / Pendiente
        if (switchStatus != null) {
            switchStatus.setOnCheckedChangeListener((btn, isChecked) -> {
                if (tvAccountStatus != null) {
                    tvAccountStatus.setText(isChecked ? "Activo" : "Pendiente");
                }
            });
        }

        // 5. Selector de administrador (BottomSheet)
        btnSelectAdmin.setOnClickListener(v -> mostrarSelectorAdministradores(tvSelectedAdmin));

        // 6. Botón Registrar Hotel
        btnRegisterHotel.setOnClickListener(v -> {
            if (!v.isEnabled()) return;
            String hotelName = etHotelName.getText().toString().trim();

            if (hotelName.isEmpty()) {
                etHotelName.setError("Ingresa el nombre del hotel");
                etHotelName.requestFocus();
                return;
            }

            if (hotelName.length() < 3) {
                etHotelName.setError("El nombre debe tener al menos 3 caracteres");
                etHotelName.requestFocus();
                return;
            }

            if (SuperadminHotelRepository.nombreExiste(hotelName, -1)) {
                etHotelName.setError("Ya existe un hotel con ese nombre");
                etHotelName.requestFocus();
                return;
            }

            if (adminSeleccionado == null) {
                Toast.makeText(requireContext(), "Debes seleccionar un administrador para el hotel", Toast.LENGTH_SHORT).show();
                btnSelectAdmin.requestFocus();
                return;
            }

            String estado = (switchStatus != null && switchStatus.isChecked()) ? "Activo" : "Pendiente";
            int nuevoId = SuperadminHotelRepository.nextId();

            // Guardar en repositorio (persiste en almacenamiento interno StorageHelper)
            SuperadminHotel nuevoHotel = new SuperadminHotel(
                    nuevoId, hotelName, "Lima", 25, 0.0, estado,
                    SuperadminHotelRepository.DEFAULT_IMAGE, 0, 0, 0
            );
            nuevoHotel.setCadenaSede(etHotelChain.getText().toString().trim().replaceAll("\\s+", " "),
                    etHotelBranch.getText().toString().trim().replaceAll("\\s+", " "));
            SuperadminHotelRepository.addHotel(requireContext(), nuevoHotel);

            // Asociar hotel al administrador elegido (se guarda para que no vuelva a figurar como libre)
            UserRepository.assignHotel(requireContext(), adminSeleccionado, nuevoHotel);
            LogFirestore.agregar("Registró el hotel " + hotelName, SuperadminLog.TYPE_SYSTEM,
                    "Se registró el hotel " + hotelName + " (" + estado + ") y se asignó a "
                            + adminSeleccionado.getNombre() + " como administrador.",
                    "Gestión de hoteles");

            // Notificación del Hito 5
            SuperadminNotifications.notifyHotelRegistered(requireContext(), hotelName);

            v.setEnabled(false); // evita registrar el mismo hotel dos veces con un doble toque
            Toast.makeText(requireContext(), "Hotel registrado y asignado a " + adminSeleccionado.getNombre(), Toast.LENGTH_SHORT).show();

            etHotelName.setText("");
            etHotelChain.setText("");
            etHotelBranch.setText("");
            tvSelectedAdmin.setText("Seleccionar administrador");
            tvSelectedAdmin.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray));
            adminSeleccionado = null;

            Navigation.findNavController(v).navigateUp();
        });
    }

    /** Solo administradores sin hotel asignado (selector compartido con "Editar hotel"). */
    private void mostrarSelectorAdministradores(TextView tvSelectedAdmin) {
        AdminPicker.mostrar(this, UserRepository.adminsLibres(null), admin -> {
            adminSeleccionado = admin;
            tvSelectedAdmin.setText(admin.getNombre());
            tvSelectedAdmin.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        });
    }
}
