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
import com.example.hotelgo.data.DriverAccountRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.DriverAccount;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.profile.ProfileAvatar;

import java.util.Arrays;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public void onResume() {
        super.onResume();
        View root = requireView();
        renderHeader(root, DriverAccountRepository.getCached(requireContext()));

        DriverAccountRepository.fetchMyProfile(requireContext(), account -> {
            if (!isAdded() || getView() == null) return;
            renderHeader(getView(), account);
        });
    }

    private void renderHeader(View root, DriverAccount account) {
        TextView tvName = root.findViewById(R.id.tvProfileName);
        TextView tvPlate = root.findViewById(R.id.tvProfilePlate);
        TextView tvRating = root.findViewById(R.id.tvProfileRating);
        ImageView imgAvatar = root.findViewById(R.id.imgProfileAvatar);

        tvName.setText(account.getFullName());
        if (tvPlate != null && account.vehiclePlate != null) {
            tvPlate.setText("Conductor - Placa: " + account.vehiclePlate);
        }
        if (tvRating != null) {
            if (account.ratingAverage != null) {
                tvRating.setText(String.format(Locale.US, "%.1f de Calificación", account.ratingAverage));
            } else {
                tvRating.setText("Sin calificaciones");
            }
        }
        if (!ProfileAvatar.apply(imgAvatar, ProfileRepository.ROLE_DRIVER)) {
            DriverAccountRepository.loadImage(imgAvatar, account.photoUrl);
        }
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
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverVehicleFragment)),
                new MenuRow(R.drawable.ic_help, "Configuración", () ->
                        Navigation.findNavController(view)
                                .navigate(R.id.action_driverProfileFragment_to_driverSettingsFragment)))));

        // Tocar la foto también abre "Información Personal"
        view.findViewById(R.id.imgProfileAvatar).setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_driverProfileFragment_to_driverPersonalInfoFragment));

        // Logout: limpiar sesión JWT, dejar de estar en línea y cancelar el pedido simulado pendiente
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            DriverPreferences.clearAuthSession(requireContext());
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, false);
            NewTripWorker.cancel(requireContext());
            DriverNotifications.cancelNewTrip(requireContext());
            requireActivity().finish();
        });
    }
}
