package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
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
import com.example.hotelgo.data.AuthRepository;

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

        EditText etPassword = view.findViewById(R.id.etPassword);

        view.findViewById(R.id.ivTogglePassword).setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            int selection = etPassword.getSelectionEnd();
            etPassword.setInputType(passwordVisible
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPassword.setSelection(Math.max(selection, 0));
        });

        EditText etEmail = view.findViewById(R.id.etEmail);
        View btnLogin = view.findViewById(R.id.btnLogin);
        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Correo electrónico inválido");
                return;
            }
            if (password.isEmpty()) {
                etPassword.setError("Ingresa tu contraseña");
                return;
            }
            btnLogin.setEnabled(false);
            AuthRepository.login(requireContext(), email, password, AuthRepository.ROLE_CLIENT, new AuthRepository.Callback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    Navigation.findNavController(v).navigate(R.id.action_loginFragment_to_homeFragment);
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btnLogin.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });

        view.findViewById(R.id.tvRegister).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_loginFragment_to_registerFragment));

        view.findViewById(R.id.btnGoogle).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());
    }
     
}
