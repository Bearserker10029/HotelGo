package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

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

        View.OnClickListener comingSoon = v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();

        view.findViewById(R.id.btnEditPhoto).setOnClickListener(comingSoon);
        view.findViewById(R.id.btnEditProfile).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuPersonalData).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuPaymentMethods).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuAddresses).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuNotifications).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profileFragment_to_notificationsFragment));
        view.findViewById(R.id.menuHelp).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuTerms).setOnClickListener(comingSoon);
        view.findViewById(R.id.menuAbout).setOnClickListener(comingSoon);

        view.findViewById(R.id.btnLogout).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profileFragment_to_loginFragment));
    }
}
