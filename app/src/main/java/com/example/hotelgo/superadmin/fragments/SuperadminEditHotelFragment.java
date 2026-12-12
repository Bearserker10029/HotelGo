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

import java.util.ArrayList;
import java.util.List;

/**
 * El superadmin edita el nombre de un hotel y cambia su administrador. La relación hotel-admin está en el admin
 * (campo hotelAsignado = nombre del hotel), así que al renombrar o reasignar se actualizan los dos lados.
 */
public class SuperadminEditHotelFragment extends Fragment {

    public static final String ARG_HOTEL_ID = "hotelId";
    private static final String STATE_ADMIN_ID = "adminId";

    private SuperadminHotel hotel;
    private User adminActual;      // el que tenía el hotel al abrir la pantalla (puede ser null)
    private User adminSeleccionado;

    private EditText etHotelName;
    private TextView tvSelectedAdmin;
    private TextView tvAdminChangeHint;

    public static Bundle args(int hotelId) {
        Bundle args = new Bundle();
        args.putInt(ARG_HOTEL_ID, hotelId);
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_edit_hotel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int hotelId = getArguments() != null ? getArguments().getInt(ARG_HOTEL_ID, 1) : 1;
        hotel = SuperadminHotelRepository.findById(hotelId);
        if (hotel == null) {
            Navigation.findNavController(view).navigateUp(); return;
        }
        adminActual = UserRepository.adminDeHotel(hotel);

        etHotelName = view.findViewById(R.id.etHotelName);
        etHotelChain = view.findViewById(R.id.etHotelChain);
        etHotelBranch = view.findViewById(R.id.etHotelBranch);
        tvSelectedAdmin = view.findViewById(R.id.tvSelectedAdmin);
        tvAdminChangeHint = view.findViewById(R.id.tvAdminChangeHint);

        if (savedInstanceState == null) {
            etHotelName.setText(hotel.getNombre());
            etHotelChain.setText(hotel.getCadena());
            etHotelBranch.setText(hotel.getSede()); // al rotar, el EditText restaura lo que se escribió
            adminSeleccionado = adminActual;
        } else {
            int adminId = savedInstanceState.getInt(STATE_ADMIN_ID, -1);
            adminSeleccionado = adminId > 0 ? UserRepository.findByIdOrNull(adminId) : null;
        }
        mostrarAdmin();

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnSelectAdmin).setOnClickListener(v ->
                AdminPicker.mostrar(this, UserRepository.adminsLibres(hotel), admin -> {
                    adminSeleccionado = admin;
                    mostrarAdmin();
                }));
        view.findViewById(R.id.btnSaveHotel).setOnClickListener(v -> guardar());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ADMIN_ID, adminSeleccionado != null ? adminSeleccionado.getId() : -1);
    }

    private void mostrarAdmin() {
        boolean tiene = adminSeleccionado != null;
        tvSelectedAdmin.setText(tiene ? adminSeleccionado.getNombre() : "Seleccionar administrador");
        tvSelectedAdmin.setTextColor(ContextCompat.getColor(requireContext(), tiene ? R.color.hg_ink : R.color.hg_gray));

        // Aviso antes de guardar: el admin anterior quedará libre
        boolean cambia = adminActual != null && adminSeleccionado != adminActual;
        tvAdminChangeHint.setVisibility(cambia ? View.VISIBLE : View.GONE);
        if (cambia) {
            tvAdminChangeHint.setText(adminActual.getNombre() + " dejará de administrar este hotel y quedará libre.");
        }
    }

    private EditText etHotelChain, etHotelBranch;

    private void guardar() {
        String nuevoNombre = etHotelName.getText().toString().trim().replaceAll("\\s+", " ");
        if (nuevoNombre.isEmpty()) {
            etHotelName.setError("Ingresa el nombre del hotel");
            return;
        }
        if (SuperadminHotelRepository.nombreExiste(nuevoNombre, hotel.getId())) {
            etHotelName.setError("Ya existe otro hotel con ese nombre");
            return;
        }
        if (adminSeleccionado == null) {
            Toast.makeText(requireContext(), "Debes seleccionar un administrador para el hotel", Toast.LENGTH_SHORT).show();
            return;
        }

        String nombreAnterior = hotel.getNombre();
        boolean renombrado = !nuevoNombre.equals(nombreAnterior);
        boolean cambioAdmin = adminSeleccionado != adminActual;
        String nuevaCadena = etHotelChain.getText().toString().trim().replaceAll("\\s+", " ");
        String nuevaSede = etHotelBranch.getText().toString().trim().replaceAll("\\s+", " ");
        boolean cambioSede = !nuevaCadena.equals(hotel.getCadena()) || !nuevaSede.equals(hotel.getSede());
        if (!renombrado && !cambioAdmin && !cambioSede) {
            Navigation.findNavController(requireView()).navigateUp();
            return;
        }

        // 1. Hotel: nombre nuevo (caché interno + Firestore hoteles/{id})
        if (renombrado) {
            SuperadminHotelRepository.renombrar(requireContext(), hotel, nuevoNombre);
        }
        if (cambioSede) {
            SuperadminHotelRepository.actualizarCadenaSede(requireContext(), hotel, nuevaCadena, nuevaSede);
        }
        // 2. Admin anterior: si lo reemplazan, queda libre
        if (cambioAdmin && adminActual != null) {
            UserRepository.assignHotel(requireContext(), adminActual, null);
        }
        // 3. Admin nuevo (o el mismo, con el nombre ya actualizado en el objeto "hotel")
        UserRepository.assignHotel(requireContext(), adminSeleccionado, hotel);

        // 4. Registro de la acción (add() en logs)
        List<String> cambios = new ArrayList<>();
        if (renombrado) cambios.add("nombre: \"" + nombreAnterior + "\" → \"" + nuevoNombre + "\"");
        if (cambioSede) cambios.add("cadena/sede: \"" + nuevaCadena + " / " + nuevaSede + "\"");
        if (cambioAdmin) {
            cambios.add("administrador: " + (adminActual != null ? adminActual.getNombre() : "ninguno")
                    + " → " + adminSeleccionado.getNombre());
        }
        LogFirestore.agregar("Editó el hotel " + nuevoNombre, SuperadminLog.TYPE_SYSTEM,
                "Cambios en el hotel: " + String.join("; ", cambios) + ".", "Gestión de hoteles");

        Toast.makeText(requireContext(), "Hotel actualizado", Toast.LENGTH_SHORT).show();
        Navigation.findNavController(requireView()).navigateUp();
    }
}
