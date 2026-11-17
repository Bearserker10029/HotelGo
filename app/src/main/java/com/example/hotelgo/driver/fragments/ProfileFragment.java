package com.example.hotelgo.driver.fragments;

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
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.common.SupportInfoFragment;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.profile.ProfileAvatar;
import java.util.Arrays;
import java.util.Collections;

/** Perfil del taxista con el mismo encabezado, tarjetas y tipografía de los demás roles. */
public class ProfileFragment extends Fragment {
    @Override public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.driver_profile, container, false);
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Runnable editProfile = () -> Navigation.findNavController(view)
                .navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment);
        view.findViewById(R.id.btnEditPhoto).setOnClickListener(v -> editProfile.run());
        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> editProfile.run());
        bindMenu(view, R.id.rvAccountMenu, Collections.singletonList(
                new MenuRow(R.drawable.ic_person, "Mis datos personales", editProfile)));
        bindMenu(view, R.id.rvSupportMenu, Arrays.asList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte", () -> openInfo(view, SupportInfoFragment.HELP)),
                new MenuRow(R.drawable.ic_document, "Términos y condiciones", () -> openInfo(view, SupportInfoFragment.TERMS)),
                new MenuRow(R.drawable.ic_info, "Acerca de HotelGo", () -> openInfo(view, SupportInfoFragment.ABOUT))));
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, false);
            DriverPreferences.clearDriverSession(requireContext());
            DriverPreferences.clearActiveTrip(requireContext());
            NewTripWorker.cancel(requireContext());
            DriverNotifications.cancelNewTrip(requireContext());
            Sesion.cerrar(requireActivity());
        });
    }

    @Override public void onResume() {
        super.onResume();
        View root = getView();
        if (root == null) return;
        UserProfile profile = ProfileRepository.get(requireContext(), ProfileRepository.ROLE_DRIVER);
        ((TextView) root.findViewById(R.id.tvProfileName)).setText(profile.getFullName());
        ((TextView) root.findViewById(R.id.tvProfileEmail)).setText(profile.getEmail());
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_DRIVER);
    }

    private void bindMenu(View root, int id, java.util.List<MenuRow> rows) {
        RecyclerView recycler = root.findViewById(id);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, rows));
    }
    private void openInfo(View root, String section) {
        Bundle args = new Bundle();
        args.putString(SupportInfoFragment.ARG_SECTION, section);
        Navigation.findNavController(root).navigate(R.id.supportInfoFragment, args);
    }
}
