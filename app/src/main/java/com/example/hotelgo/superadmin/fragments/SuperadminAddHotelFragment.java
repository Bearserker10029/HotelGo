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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.ChipFilter;
import com.example.hotelgo.superadmin.SuperadminNotifications;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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

            if (adminSeleccionado == null) {
                Toast.makeText(requireContext(), "Debes seleccionar un administrador para el hotel", Toast.LENGTH_SHORT).show();
                return;
            }

            String estado = (switchStatus != null && switchStatus.isChecked()) ? "Activo" : "Pendiente";
            int nuevoId = SuperadminHotelRepository.nextId();

            // Guardar en repositorio (persiste en almacenamiento interno StorageHelper)
            SuperadminHotel nuevoHotel = new SuperadminHotel(
                    nuevoId, hotelName, "Lima", 25, 0.0, estado,
                    SuperadminHotelRepository.DEFAULT_IMAGE, 0, 0, 0
            );
            SuperadminHotelRepository.addHotel(requireContext(), nuevoHotel);

            // Asociar hotel al administrador elegido (se guarda para que no vuelva a figurar como libre)
            UserRepository.assignHotel(requireContext(), adminSeleccionado, hotelName);
            LogFirestore.agregar("Registró el hotel " + hotelName, SuperadminLog.TYPE_SYSTEM,
                    "Se registró el hotel " + hotelName + " (" + estado + ") y se asignó a "
                            + adminSeleccionado.getNombre() + " como administrador.",
                    "Gestión de hoteles");

            // Notificación del Hito 5
            SuperadminNotifications.notifyHotelRegistered(requireContext(), hotelName);

            v.setEnabled(false); // evita registrar el mismo hotel dos veces con un doble toque
            Toast.makeText(requireContext(), "Hotel registrado y asignado a " + adminSeleccionado.getNombre(), Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    private void mostrarSelectorAdministradores(TextView tvSelectedAdmin) {
        List<User> todosLosAdmins = UserRepository.filter("", "Admin Hotel");
        List<User> adminsLibres = new ArrayList<>();
        for (User u : todosLosAdmins) {
            String asignado = u.getHotelAsignado();
            if (asignado == null || asignado.trim().isEmpty() || asignado.equalsIgnoreCase("No aplica")) {
                adminsLibres.add(u);
            }
        }

        if (adminsLibres.isEmpty()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Sin administradores libres")
                    .setMessage("Todos los administradores registrados ya tienen un hotel asignado.")
                    .setPositiveButton("Aceptar", null)
                    .show();
            return;
        }

        BottomSheetDialog bottomSheet = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_select_admin, null);
        bottomSheet.setContentView(sheetView);

        RecyclerView rvAdmins = sheetView.findViewById(R.id.rvAdmins);
        EditText etSearchAdmin = sheetView.findViewById(R.id.etSearchAdmin);
        TextView tvEmptyAdmins = sheetView.findViewById(R.id.tvEmptyAdmins);

        rvAdmins.setLayoutManager(new LinearLayoutManager(requireContext()));

        List<User> listaFiltrada = new ArrayList<>(adminsLibres);
        AdminSelectAdapter adapter = new AdminSelectAdapter(listaFiltrada, admin -> {
            adminSeleccionado = admin;
            tvSelectedAdmin.setText(admin.getNombre());
            tvSelectedAdmin.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
            bottomSheet.dismiss();
        });
        rvAdmins.setAdapter(adapter);

        ChipFilter.bindSearch(etSearchAdmin, () -> {
            String query = etSearchAdmin.getText().toString().trim();
            listaFiltrada.clear();
            for (User u : adminsLibres) {
                if (ChipFilter.matches(ChipFilter.normalize(query), u.getNombre(), u.getEmail())) {
                    listaFiltrada.add(u);
                }
            }
            adapter.notifyDataSetChanged();
            ChipFilter.showEmpty(rvAdmins, tvEmptyAdmins, listaFiltrada.size(), "No hay administradores que coincidan");
        });

        bottomSheet.show();
    }

    private static class AdminSelectAdapter extends RecyclerView.Adapter<AdminSelectAdapter.ViewHolder> {
        private final List<User> items;
        private final OnAdminClickListener listener;

        interface OnAdminClickListener {
            void onClick(User user);
        }

        AdminSelectAdapter(List<User> items, OnAdminClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_select, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User user = items.get(position);
            holder.tvName.setText(user.getNombre());
            holder.tvEmail.setText(user.getEmail());
            holder.itemView.setOnClickListener(v -> listener.onClick(user));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            TextView tvEmail;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvAdminItemName);
                tvEmail = itemView.findViewById(R.id.tvAdminItemEmail);
            }
        }
    }
}