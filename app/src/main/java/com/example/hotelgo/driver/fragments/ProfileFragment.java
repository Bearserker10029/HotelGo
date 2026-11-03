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
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.profile.ProfileAvatar;

import java.util.Arrays;

public class ProfileFragment extends Fragment {

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public void onResume() {
        super.onResume();
        // Se refresca al volver de la edición
        View root = requireView();
        ((TextView) root.findViewById(R.id.tvProfileName))
                .setText(ProfileRepository.fullName(requireContext(), ProfileRepository.ROLE_DRIVER));
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_DRIVER);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvOptions = view.findViewById(R.id.rvProfileOptions);
        rvOptions.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOptions.setAdapter(new MenuRowAdapter(R.layout.item_driver_menu_row, Arrays.asList(
                new MenuRow(R.drawable.ic_person, "Información Personal", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment)),
                new MenuRow(R.drawable.ic_taxi, "Mi Vehículo", () ->
                        showHostPage(DriverProfileHostFragment.PAGE_VEHICLE)),
                new MenuRow(R.drawable.ic_help, "Configuración", () ->
                        showHostPage(DriverProfileHostFragment.PAGE_SETTINGS)))));

        // Tocar la foto también abre "Información Personal" (la edición del perfil)
        view.findViewById(R.id.imgProfileAvatar).setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment));

        // Logout: dejar de estar en línea y cancelar el pedido simulado pendiente
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, false);
            NewTripWorker.cancel(requireContext());
            DriverNotifications.cancelNewTrip(requireContext());
            Sesion.cerrar(requireActivity()); // Firebase Auth: AuthUI.signOut()
        });
    }

    /** Vehículo y Configuración ahora son pestañas del host de Perfil. */
    private void showHostPage(int page) {
        if (getParentFragment() instanceof DriverProfileHostFragment) {
            ((DriverProfileHostFragment) getParentFragment()).showPage(page);
        }
    }
}
