package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.common.SupportInfoFragment;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.profile.ProfileAvatar;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ProfileFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_profile, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Runnable editProfile = () -> Navigation.findNavController(view).navigate(R.id.profileEditFragment);
        view.findViewById(R.id.btnEditPhoto).setOnClickListener(v -> editProfile.run());
        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> editProfile.run());
        bindMenu(view, R.id.rvAccountMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Mis datos personales", editProfile),
                new MenuRow(R.drawable.ic_credit_card, "Métodos de pago", () -> openTab(view, ProfileHostFragment.TAB_PAYMENTS)),
                new MenuRow(R.drawable.ic_bookmark, "Hoteles favoritos", () -> openTab(view, ProfileHostFragment.TAB_ADDRESSES))));
        bindMenu(view, R.id.rvPreferencesMenu, Collections.singletonList(
                new MenuRow(R.drawable.ic_bell, "Notificaciones", () -> Navigation.findNavController(view)
                        .navigate(R.id.action_profileFragment_to_notificationsFragment))));
        bindMenu(view, R.id.rvSupportMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte", () -> openInfo(view, SupportInfoFragment.HELP)),
                new MenuRow(R.drawable.ic_document, "Términos y condiciones", () -> openInfo(view, SupportInfoFragment.TERMS)),
                new MenuRow(R.drawable.ic_info, "Acerca de HotelGo", () -> openInfo(view, SupportInfoFragment.ABOUT))));
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> Sesion.cerrar(requireActivity()));
        // Antes del primer dibujo: si se espera a onResume, se ven un instante los datos de ejemplo
        bindProfile(view);
    }
    @Override public void onResume() {
        super.onResume();
        bindProfile(requireView());
    }
    private void bindProfile(View root) {
        UserProfile profile = ProfileRepository.get(requireContext(), ProfileRepository.ROLE_CLIENT);
        ((TextView) root.findViewById(R.id.tvProfileName)).setText(profile.getFullName());
        ((TextView) root.findViewById(R.id.tvProfileEmail)).setText(profile.getEmail());
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_CLIENT);
    }
    private void openTab(View root, int tab) {
        if (getParentFragment() instanceof ProfileHostFragment) ((ProfileHostFragment) getParentFragment()).showTab(tab);
    }
    private void openInfo(View root, String section) {
        Bundle args = new Bundle();
        args.putString(SupportInfoFragment.ARG_SECTION, section);
        Navigation.findNavController(root).navigate(R.id.supportInfoFragment, args);
    }
    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView list = root.findViewById(recyclerId);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, rows));
    }
}
