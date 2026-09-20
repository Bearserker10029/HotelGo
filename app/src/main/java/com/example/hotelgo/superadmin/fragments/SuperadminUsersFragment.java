package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.UserAdapter;
import com.example.hotelgo.model.User;

import java.util.Arrays;
import java.util.List;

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

        List<User> usuarios = Arrays.asList(
                new User("Rodrigo Huamán", "rodrigo@email.com", "Cliente", true),
                new User("Carmen Solís", "carmen@kunturwasi.com", "Admin Hotel", true),
                new User("Carlos Quispe", "carlos.q@email.com", "Taxista", true),
                new User("Lucía Fernández", "lucia.f@email.com", "Cliente", true),
                new User("Manuel Torres", "manuel.t@email.com", "Admin Hotel", false),
                new User("Rosa Mamani", "rosa.m@email.com", "Cliente", true)
        );

        RecyclerView rvUsers = view.findViewById(R.id.rvUsers);
        rvUsers.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvUsers.setAdapter(new UserAdapter(usuarios, requireContext(), user ->
                Navigation.findNavController(view).navigate(R.id.action_users_to_userDetails)));
    }
}
