package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.common.SupportInfoFragment;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.profile.ProfileAvatar;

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

        Runnable editProfile = () ->
                Navigation.findNavController(view).navigate(R.id.profileEditFragment);

        // Las mismas cifras del dashboard
        AdminDashboardViewModel dashboard =
                new ViewModelProvider(requireActivity()).get(AdminDashboardViewModel.class);
        dashboard.getStats().observe(getViewLifecycleOwner(), stats -> {
            ((TextView) view.findViewById(R.id.tvProfileOccupancy)).setText(stats.ocupacion);
            ((TextView) view.findViewById(R.id.tvProfileCheckins)).setText(String.valueOf(stats.checkinsHoy));
        });
        dashboard.cargarDatos();

        view.findViewById(R.id.btnEditPhoto).setOnClickListener(v -> editProfile.run());
        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> editProfile.run());

        // FIX: se eliminó "Configuración del hotel" (la gestión del hotel vive en la pestaña Mi hotel)
        bindMenu(view, R.id.rvManagementMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Mis datos personales", editProfile)));

        bindMenu(view, R.id.rvSupportMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte", () -> openInfo(view, SupportInfoFragment.HELP)),
                new MenuRow(R.drawable.ic_document, "Términos y condiciones", () -> openInfo(view, SupportInfoFragment.TERMS)),
                new MenuRow(R.drawable.ic_info, "Acerca de HotelGo", () -> openInfo(view, SupportInfoFragment.ABOUT))));

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Cerrando sesión...", Toast.LENGTH_SHORT).show();
            Sesion.cerrar(requireActivity()); // Firebase Auth: AuthUI.signOut()
        });
    }

    private void openInfo(View root, String section) {
        Bundle args = new Bundle();
        args.putString(SupportInfoFragment.ARG_SECTION, section);
        Navigation.findNavController(root).navigate(R.id.supportInfoFragment, args);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Se refresca al volver de "Editar perfil"
        View root = requireView();
        UserProfile profile = ProfileRepository.get(requireContext(), ProfileRepository.ROLE_ADMIN);
        ((TextView) root.findViewById(R.id.tvProfileName)).setText(profile.getFullName());
        ((TextView) root.findViewById(R.id.tvProfileEmail)).setText(profile.getEmail());
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_ADMIN);
    }

    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView rv = root.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, rows));
    }
}