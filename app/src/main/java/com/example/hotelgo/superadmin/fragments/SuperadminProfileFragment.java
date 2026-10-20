package com.example.hotelgo.superadmin.fragments;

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

import com.example.hotelgo.R;
import com.example.hotelgo.data.AuthRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.profile.ProfileAvatar;

/** Perfil del Superadmin: muestra sus datos y abre la edición compartida. */
public class SuperadminProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        View.OnClickListener edit = v ->
                Navigation.findNavController(v).navigate(R.id.profileEditFragment);
        view.findViewById(R.id.btnEditProfile).setOnClickListener(edit);
        view.findViewById(R.id.btnEditPhoto).setOnClickListener(edit);

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            AuthRepository.signOut(requireContext());
            Toast.makeText(requireContext(), "Cerrando sesión...", Toast.LENGTH_SHORT).show();
            requireActivity().finish();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Se refresca al volver de la edición
        View root = requireView();
        UserProfile profile = ProfileRepository.get(requireContext(), ProfileRepository.ROLE_SUPERADMIN);
        ((TextView) root.findViewById(R.id.tvProfileName)).setText(profile.getFullName());
        ((TextView) root.findViewById(R.id.tvProfileEmail)).setText(profile.getEmail());
        ((TextView) root.findViewById(R.id.tvProfileRole)).setText(
                "Rol: " + ProfileRepository.roleLabel(ProfileRepository.ROLE_SUPERADMIN));
        ProfileAvatar.apply((ImageView) root.findViewById(R.id.imgProfileAvatar), ProfileRepository.ROLE_SUPERADMIN);
    }
}
