package com.example.hotelgo;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelgo.admin.AdminActivity;
import com.example.hotelgo.data.AuthRepository;
import com.example.hotelgo.driver.DriverActivity;
import com.example.hotelgo.superadmin.SuperadminActivity;

import java.util.HashMap;
import java.util.Map;

/**
 * Inicio de sesión (Firebase) para taxista, administrador y superadministrador. El taxista puede crear su
 * cuenta; admin y superadmin no se auto-registran, así que en debug hay un botón que crea su cuenta de prueba.
 * El rol guardado en Firestore tiene que coincidir con el que se eligió, y con eso se abre su pantalla.
 */
public class RoleLoginActivity extends AppCompatActivity {

    private static final String EXTRA_ROLE = "role";

    /** Cuentas de prueba de admin y superadmin; las reglas de Firestore solo dejan crear estas con rol alto. */
    private static final String SEED_PASSWORD = "HotelGo#2026";

    private String role;
    private boolean registerMode;

    private View groupRegister;
    private TextView btnSubmit;
    private TextView tvSwitchMode;
    private TextView tvRoleSubtitle;
    private EditText etFirstName;
    private EditText etLastName;
    private EditText etPhone;
    private EditText etPlate;
    private EditText etEmail;
    private EditText etPassword;

    /** Abre la pantalla del rol: directo si ya hay sesión con ese rol, o pasando por el login. */
    public static void open(Context context, String role) {
        Intent intent;
        if (AuthRepository.isSignedInAs(context, role)) {
            intent = new Intent(context, targetFor(role));
        } else {
            intent = new Intent(context, RoleLoginActivity.class).putExtra(EXTRA_ROLE, role);
        }
        context.startActivity(intent);
    }

    private static Class<?> targetFor(String role) {
        switch (role) {
            case AuthRepository.ROLE_DRIVER:
                return DriverActivity.class;
            case AuthRepository.ROLE_SUPERADMIN:
                return SuperadminActivity.class;
            default:
                return AdminActivity.class;
        }
    }

    private static String labelFor(String role) {
        switch (role) {
            case AuthRepository.ROLE_DRIVER:
                return "Taxista";
            case AuthRepository.ROLE_SUPERADMIN:
                return "Superadmin";
            default:
                return "Administrador";
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_login);

        role = getIntent().getStringExtra(EXTRA_ROLE);
        if (role == null) {
            finish();
            return;
        }

        groupRegister = findViewById(R.id.groupRegister);
        btnSubmit = findViewById(R.id.btnSubmit);
        tvSwitchMode = findViewById(R.id.tvSwitchMode);
        tvRoleSubtitle = findViewById(R.id.tvRoleSubtitle);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etPlate = findViewById(R.id.etPlate);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        ((TextView) findViewById(R.id.tvRoleTitle)).setText(labelFor(role));

        btnSubmit.setOnClickListener(v -> submit());

        if (AuthRepository.ROLE_DRIVER.equals(role)) {
            tvSwitchMode.setVisibility(View.VISIBLE);
            tvSwitchMode.setOnClickListener(v -> setRegisterMode(!registerMode));
        }

        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable && !AuthRepository.ROLE_DRIVER.equals(role)) {
            View btnSeed = findViewById(R.id.btnSeed);
            btnSeed.setVisibility(View.VISIBLE);
            btnSeed.setOnClickListener(v -> createSeedAccount());
        }

        setRegisterMode(false);
    }

    private void setRegisterMode(boolean register) {
        registerMode = register;
        groupRegister.setVisibility(register ? View.VISIBLE : View.GONE);
        btnSubmit.setText(register ? "Crear cuenta" : "Iniciar sesión");
        tvRoleSubtitle.setText(register ? "Regístrate para recibir pedidos" : "Inicia sesión para continuar");
        tvSwitchMode.setText(register ? "¿Ya tienes cuenta? Inicia sesión" : "¿No tienes cuenta? Regístrate");
    }

    private void submit() {
        String email = text(etEmail);
        String password = etPassword.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Correo electrónico inválido");
            return;
        }
        if (registerMode) {
            if (!validateRegister(password)) return;
            run(() -> AuthRepository.register(this, email, password, role, buildProfile(), callback()));
        } else {
            if (password.isEmpty()) {
                etPassword.setError("Ingresa tu contraseña");
                return;
            }
            run(() -> AuthRepository.login(this, email, password, role, callback()));
        }
    }

    private boolean validateRegister(String password) {
        boolean ok = true;
        if (text(etFirstName).isEmpty()) {
            etFirstName.setError("Ingresa tus nombres");
            ok = false;
        }
        if (text(etLastName).isEmpty()) {
            etLastName.setError("Ingresa tus apellidos");
            ok = false;
        }
        if (!text(etPhone).matches("9\\d{8}")) {
            etPhone.setError("Celular de 9 dígitos que empiece con 9");
            ok = false;
        }
        if (text(etPlate).length() < 6) {
            etPlate.setError("Ingresa la placa");
            ok = false;
        }
        if (password.length() < 8) {
            etPassword.setError("Mínimo 8 caracteres");
            ok = false;
        }
        return ok;
    }

    private Map<String, Object> buildProfile() {
        Map<String, Object> profile = new HashMap<>();
        profile.put("nombres", text(etFirstName));
        profile.put("apellidos", text(etLastName));
        profile.put("telefono", text(etPhone));
        profile.put("placa", text(etPlate));
        return profile;
    }

    private void createSeedAccount() {
        String email = role + "@hotelgo.test";
        etEmail.setText(email);
        etPassword.setText(SEED_PASSWORD);
        Map<String, Object> profile = new HashMap<>();
        profile.put("nombres", labelFor(role));
        profile.put("apellidos", "HotelGo");
        run(() -> AuthRepository.register(this, email, SEED_PASSWORD, role, profile, callback()));
    }

    /** Evita doble envío mientras Firebase responde. */
    private void run(Runnable action) {
        btnSubmit.setEnabled(false);
        action.run();
    }

    private AuthRepository.Callback callback() {
        return new AuthRepository.Callback() {
            @Override
            public void onSuccess() {
                if (isDestroyed()) return;
                startActivity(new Intent(RoleLoginActivity.this, targetFor(role)));
                finish();
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                btnSubmit.setEnabled(true);
                Toast.makeText(RoleLoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };
    }

    private static String text(EditText field) {
        return field.getText().toString().trim();
    }
}
