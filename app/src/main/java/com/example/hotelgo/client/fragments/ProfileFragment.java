package com.example.hotelgo.client.fragments;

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
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.profile.ProfileAvatar;

import java.util.Arrays;
import java.util.List;

public class ProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Runnable soon = () ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();
        Runnable editProfile = () ->
                Navigation.findNavController(view).navigate(R.id.profileEditFragment);

        view.findViewById(R.id.btnEditPhoto).setOnClickListener(v -> editProfile.run());
        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> editProfile.run());

        bindMenu(view, R.id.rvAccountMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Mis datos personales", editProfile),
                new MenuRow(R.drawable.ic_credit_card, "Métodos de pago", soon),
                new MenuRow(R.drawable.ic_location, "Direcciones guardadas", soon),
                new MenuRow(R.drawable.ic_bar_chart_24, "Mis estadísticas", () ->
                        openSection(view, ProfileHostFragment.TAB_STATS,
                                R.id.action_profileFragment_to_clientStatsFragment))));

        bindMenu(view, R.id.rvPreferencesMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_bell, "Notificaciones", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_profileFragment_to_notificationsFragment)),
                new MenuRow(R.drawable.ic_document, "Almacenamiento local", () ->
                        openSection(view, ProfileHostFragment.TAB_STORAGE,
                                R.id.action_profileFragment_to_storageFragment))));

        bindMenu(view, R.id.rvSupportMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte", soon),
                new MenuRow(R.drawable.ic_document, "Términos y condiciones", soon),
                new MenuRow(R.drawable.ic_info, "Acerca de HotelGo", soon)));

        // Firebase Auth: AuthUI.signOut() y vuelta al selector de rol (el login ahora es LoginActivity)
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> Sesion.cerrar(requireActivity()));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Se refresca al volver de "Editar perfil"
        View root = requireView();
        UserProfile profile = ProfileRepository.get(requireContext(), ProfileRepository.ROLE_CLIENT);
        ((TextView) root.findViewById(R.id.tvProfileName)).setText(profile.getFullName());
        ((TextView) root.findViewById(R.id.tvProfileEmail)).setText(profile.getEmail());
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_CLIENT);
    }

    /** Dentro del host del perfil la sección es una pestaña; fuera de él, una pantalla apilada. */
    private void openSection(View root, int tab, int actionId) {
        Fragment parent = getParentFragment();
        if (parent instanceof ProfileHostFragment) {
            ((ProfileHostFragment) parent).showTab(tab);
        } else {
            Navigation.findNavController(root).navigate(actionId);
        }
    }

    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView rv = root.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, rows));
    }
}
