package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.hotelgo.R;
import com.example.hotelgo.auth.Sesion;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.profile.ProfileEditFragment;

/** Pestaña Perfil del taxista: su información personal (formulario compartido) y el cierre de sesión. */
public class ProfileFragment extends Fragment {

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Al rotar, el FragmentManager restaura el formulario hijo: solo se agrega la primera vez
        if (savedInstanceState == null) {
            Bundle args = new Bundle();
            args.putString(ProfileEditFragment.ARG_ROLE, ProfileRepository.ROLE_DRIVER);
            args.putBoolean(ProfileEditFragment.ARG_EMBEDDED, true);
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.containerPersonalInfo, ProfileEditFragment.class, args)
                    .commit();
        }

        // Logout: dejar de estar en línea, limpiar sesión de taxista y cancelar el pedido pendiente
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, false);
            DriverPreferences.clearDriverSession(requireContext());
            DriverPreferences.clearActiveTrip(requireContext());
            NewTripWorker.cancel(requireContext());
            DriverNotifications.cancelNewTrip(requireContext());
            Sesion.cerrar(requireActivity()); // Firebase Auth: AuthUI.signOut()
        });
    }
}
