package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.DriverAccountRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.model.DriverAccount;
import com.example.hotelgo.profile.ProfileAvatar;

/**
 * Datos personales del taxista en solo lectura obtenidos por API REST (GET /api/taxistas/me).
 */
public class DriverPersonalInfoFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_personal_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Mostrar primero datos en caché/respaldo y luego actualizar desde la API REST
        renderAccount(view, DriverAccountRepository.getCached(requireContext()));

        DriverAccountRepository.fetchMyProfile(requireContext(), account -> {
            if (!isAdded() || getView() == null) return;
            renderAccount(getView(), account);
        });
    }

    private void renderAccount(View root, DriverAccount a) {
        ImageView imgAvatar = root.findViewById(R.id.imgAvatar);
        if (!ProfileAvatar.apply(imgAvatar, ProfileRepository.ROLE_DRIVER)) {
            DriverAccountRepository.loadImage(imgAvatar, a.photoUrl);
        }

        LinearLayout box = root.findViewById(R.id.containerFields);
        box.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        addField(inflater, box, "NOMBRES", a.firstName);
        addField(inflater, box, "APELLIDOS", a.lastName);
        addField(inflater, box, "TIPO DE DOCUMENTO", a.documentType);
        addField(inflater, box, "NÚMERO DE DOCUMENTO", a.documentNumber);
        addField(inflater, box, "FECHA DE NACIMIENTO", a.birthDate);
        addField(inflater, box, "CORREO ELECTRÓNICO", a.email);
        addField(inflater, box, "TELÉFONO", a.phone);
        addField(inflater, box, "DOMICILIO", a.address);
    }

    private void addField(LayoutInflater inflater, LinearLayout parent, String label, String value) {
        View row = inflater.inflate(R.layout.item_readonly_field, parent, false);
        ((TextView) row.findViewById(R.id.tvFieldLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvFieldValue)).setText(value != null ? value : "-");
        parent.addView(row);
    }
}
