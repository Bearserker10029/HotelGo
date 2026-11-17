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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.common.SupportInfoFragment;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.auth.Sesion;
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

        RecyclerView support = view.findViewById(R.id.rvSupportMenu);
        support.setLayoutManager(new LinearLayoutManager(requireContext()));
        support.setAdapter(new MenuRowAdapter(R.layout.item_profile_row, java.util.Arrays.asList(
                new MenuRow(R.drawable.ic_help, "Ayuda y soporte", () -> openInfo(view, SupportInfoFragment.HELP)),
                new MenuRow(R.drawable.ic_document, "Términos y condiciones", () -> openInfo(view, SupportInfoFragment.TERMS)),
                new MenuRow(R.drawable.ic_info, "Acerca de HotelGo", () -> openInfo(view, SupportInfoFragment.ABOUT)))));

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
