package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;

public class LoginFragment extends Fragment {

    private boolean passwordVisible = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Firebase Auth: el usuario ya inició sesión en LoginActivity → directo al Home, sin pasar por este login
        if (LoginActivity.MODO_PRUEBA || FirebaseAuth.getInstance().getCurrentUser() != null) {
            Navigation.findNavController(view).navigate(R.id.action_loginFragment_to_homeFragment);
            return;
        }

        EditText etPassword = view.findViewById(R.id.etPassword);

        view.findViewById(R.id.ivTogglePassword).setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            int selection = etPassword.getSelectionEnd();
            etPassword.setInputType(passwordVisible
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPassword.setSelection(Math.max(selection, 0));
        });

        view.findViewById(R.id.btnLogin).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_loginFragment_to_homeFragment));

        view.findViewById(R.id.tvRegister).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_loginFragment_to_registerFragment));

        view.findViewById(R.id.btnGoogle).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());
    }
     
}
