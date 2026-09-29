package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.model.MenuRow;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class AdminProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        View.OnClickListener comingSoon = v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();
        Runnable soon = () ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();

        view.findViewById(R.id.btnEditPhoto).setOnClickListener(comingSoon);
        view.findViewById(R.id.btnEditProfile).setOnClickListener(comingSoon);

        bindMenu(view, R.id.rvManagementMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Mis datos personales", soon),
                new MenuRow(R.drawable.ic_hotel, "Configuración del hotel", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_adminProfileFragment_to_adminHotelFragment)),
                new MenuRow(R.drawable.ic_list, "Gestión de personal", soon)));

        bindMenu(view, R.id.rvSupportMenu, Collections.singletonList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte técnico", soon)));

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            // Reutilizamos el login general si existe, o volvemos atrás
            Toast.makeText(requireContext(), "Cerrando sesión...", Toast.LENGTH_SHORT).show();
            requireActivity().finish();
        });
    }

    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView rv = root.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, rows));
    }
}
