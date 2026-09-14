package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

public class SuperadminUsersFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_users, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Evento para abrir la vista de detalles del usuario
        View.OnClickListener openUserDetails = v ->
                Navigation.findNavController(v).navigate(R.id.action_users_to_userDetails);


        view.findViewById(R.id.cardUser1).setOnClickListener(openUserDetails);
        view.findViewById(R.id.cardUser2).setOnClickListener(openUserDetails);
        view.findViewById(R.id.cardUser3).setOnClickListener(openUserDetails);
        view.findViewById(R.id.cardUser4).setOnClickListener(openUserDetails);
    }
}