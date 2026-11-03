package com.example.hotelgo.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminActivity;
import com.example.hotelgo.client.ClientActivity;
import com.example.hotelgo.driver.DriverActivity;
import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.UsuarioDto;
import com.example.hotelgo.superadmin.SuperadminActivity;
import com.firebase.ui.auth.AuthMethodPickerLayout;
import com.firebase.ui.auth.AuthUI;
import com.firebase.ui.auth.FirebaseAuthUIActivityResultContract;
import com.firebase.ui.auth.IdpResponse;
import com.firebase.ui.auth.data.model.FirebaseAuthUIAuthenticationResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.Arrays;
import java.util.List;

/**
 * Única entrada de la app con Firebase Authentication + FirebaseUI (Clase 10). El rol NO se elige: sale de la
 * cuenta.
 * 1. ¿Ya hay sesión? (getCurrentUser) → si no, se lanza FirebaseUI con correo y Google.
 * 2. Si entró con correo y contraseña, el correo debe estar verificado (reload + isEmailVerified).
 * 3. El rol se lee de Firestore, cuentas/{uid}. En el primer ingreso:
 *    - correo de la lista de superadmins → superadmin
 *    - correo de un administrador creado por el superadmin (colección usuarios) → admin
 *    - cualquier otro → elige una sola vez: huésped (cliente) o taxista
 * 4. Se abre la pantalla del rol.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "msg-test";

    /**
     * TEMPORAL: true desactiva Firebase Auth y muestra una pantalla para entrar directo a cada rol.
     * Volver a false antes de entregar.
     */
    public static final boolean MODO_PRUEBA = false;

    /** Correos que entran como superadmin (no hay autorregistro para este rol). */
    private static final List<String> SUPERADMINS = Arrays.asList(
            "usuario5@example.com",
            "usuario9@example.com"
    );

    private TextView tvStatus;
    private View layoutLoading;
    private View layoutElegirRol;

    /** ActivityResultLauncher con el contrato de FirebaseUI (diapositiva 23): ingresó o canceló. */
    private final ActivityResultLauncher<Intent> signInLauncher = registerForActivityResult(
            new FirebaseAuthUIActivityResultContract(),
            this::onSignInResult);

    /** Abre el login limpiando la pila (p. ej. después de cerrar sesión desde cualquier rol). */
    public static void open(Context context) {
        context.startActivity(new Intent(context, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // HotelGo solo tiene diseño claro; el tema de FirebaseUI es DayNight y con el celular en modo oscuro
        // mostraba el texto de los campos en blanco sobre fondo claro
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        tvStatus = findViewById(R.id.tvLoginStatus);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutElegirRol = findViewById(R.id.layoutElegirRol);

        if (MODO_PRUEBA) {
            mostrarRolesDePrueba();
            return;
        }

        // Correos de Firebase (verificación, recuperar contraseña) en español latinoamericano (diapositiva 36)
        FirebaseAuth.getInstance().setLanguageCode("es-419");

        // Tras una muerte del proceso, FirebaseUI entrega su resultado al launcher: no se vuelve a empezar
        if (savedInstanceState != null) return;

        // Diapositivas 29-30: la sesión queda guardada; si ya hay usuario no se pide login de nuevo
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Log.d(TAG, "Sesión activa, uid: " + user.getUid());
            verificarCorreo(user);
        } else {
            lanzarLogin();
        }
    }

    /** Diapositivas 24, 30 y 40: FirebaseUI con correo y Google, y la pantalla de elección con diseño propio. */
    private void lanzarLogin() {
        mostrarEspera("Abriendo el inicio de sesión…");
        AuthMethodPickerLayout picker = new AuthMethodPickerLayout.Builder(R.layout.auth_picker)
                .setEmailButtonId(R.id.btnAuthEmail)
                .setGoogleButtonId(R.id.btnAuthGoogle)
                .build();

        Intent intent = AuthUI.getInstance()
                .createSignInIntentBuilder()
                .setAvailableProviders(Arrays.asList(
                        new AuthUI.IdpConfig.EmailBuilder().build(),
                        new AuthUI.IdpConfig.GoogleBuilder().build()))
                .setAuthMethodPickerLayout(picker)
                .setTheme(R.style.Theme_HotelGo_Auth)
                .build();
        signInLauncher.launch(intent);
    }

    private void onSignInResult(FirebaseAuthUIAuthenticationResult result) {
        IdpResponse response = result.getIdpResponse();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (result.getResultCode() == RESULT_OK) {
            Log.d(TAG, "Firebase uid: " + (user != null ? user.getUid() : "null"));
            if (user != null) verificarCorreo(user);
        } else if (user != null) {
            // FirebaseUI 9.1.1 con Google (Credential Manager) a veces devuelve "cancelado" aunque la sesión ya
            // quedó iniciada en Firebase (UserCancellationException en SignInKickstarter): se continúa con ese usuario
            Log.d(TAG, "Resultado cancelado pero hay sesión, uid: " + user.getUid());
            verificarCorreo(user);
        } else if (response == null) {
            Log.d(TAG, "Canceló el Log-in");
            finish(); // Atrás desde FirebaseUI: sale de la app
        } else {
            Log.e(TAG, "Error al iniciar sesión", response.getError());
            Toast.makeText(this, "No se pudo iniciar sesión. Revisa tu conexión.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    // ---------------- Verificación de correo (diapositivas 31-35) ----------------

    private void verificarCorreo(FirebaseUser user) {
        if (!entroConContrasena(user)) {
            resolverRol(user); // Google ya entrega el correo verificado
            return;
        }
        mostrarEspera("Verificando tu correo…");
        // reload(): trae de Firebase el estado actual; sin esto isEmailVerified() se queda en false (diapositiva 35)
        user.reload().addOnCompleteListener(task -> {
            FirebaseUser actualizado = FirebaseAuth.getInstance().getCurrentUser();
            if (actualizado == null) {
                lanzarLogin();
            } else if (actualizado.isEmailVerified()) {
                Log.d(TAG, "correo autenticado");
                resolverRol(actualizado);
            } else {
                pedirVerificacion(actualizado);
            }
        });
    }

    /** ¿Inició sesión con correo y contraseña? (con Google el proveedor es "google.com"). */
    private static boolean entroConContrasena(FirebaseUser user) {
        for (UserInfo info : user.getProviderData()) {
            if ("password".equals(info.getProviderId())) return true;
        }
        return false;
    }

    private void pedirVerificacion(FirebaseUser user) {
        user.sendEmailVerification()
                .addOnCompleteListener(task -> Log.d(TAG, task.isSuccessful() ? "correo enviado" : "no se pudo enviar el correo"));
        mostrarEspera("Esperando la verificación de tu correo…");
        new AlertDialog.Builder(this)
                .setTitle("Verifica tu correo")
                .setMessage("Te enviamos un enlace a " + user.getEmail()
                        + ". Ábrelo para confirmar tu cuenta y luego toca \"Ya lo verifiqué\".")
                .setCancelable(false)
                .setPositiveButton("Ya lo verifiqué", (d, w) -> verificarCorreo(user))
                .setNegativeButton("Usar otra cuenta", (d, w) -> cambiarDeCuenta())
                .show();
    }

    // ---------------- Rol en Firestore: cuentas/{uid} ----------------

    private void resolverRol(FirebaseUser user) {
        mostrarEspera("Cargando tu cuenta…");
        CuentaFirestore.obtener(user.getUid(), new CuentaFirestore.OnCuenta() {
            @Override
            public void onResultado(CuentaDto cuenta) {
                if (cuenta == null) {
                    primerIngreso(user);
                } else if (CuentaFirestore.ROL_ADMIN.equals(cuenta.getRol())) {
                    revisarAdminVigente(cuenta.getUsuarioId());
                } else if (CuentaFirestore.ROL_SUPERADMIN.equals(cuenta.getRol())) {
                    abrirRol(cuenta.getRol());
                } else {
                    ascenderSiCorresponde(user, cuenta);
                }
            }

            @Override
            public void onError(Exception e) {
                errorDeRed(e);
            }
        });
    }

    /**
     * La cuenta ya existía como huésped o taxista. Si desde entonces el correo quedó en la lista de superadmins
     * o el superadmin lo dio de alta como administrador, pasa a ese rol. Cualquier fallo de la consulta no
     * bloquea: entra con el rol que ya tenía.
     */
    private void ascenderSiCorresponde(FirebaseUser user, CuentaDto cuenta) {
        String correo = user.getEmail() != null ? user.getEmail().toLowerCase() : "";
        if (SUPERADMINS.contains(correo)) {
            ascender(user, CuentaFirestore.ROL_SUPERADMIN, 0, cuenta);
            return;
        }
        CuentaFirestore.buscarAdminPorCorreo(correo, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (admin != null && admin.isActivo()) {
                    ascender(user, CuentaFirestore.ROL_ADMIN, admin.getId(), cuenta);
                } else {
                    abrirRol(cuenta.getRol());
                }
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "No se pudo revisar si el correo es de un administrador", e);
                abrirRol(cuenta.getRol());
            }
        });
    }

    private void ascender(FirebaseUser user, String rol, int usuarioId, CuentaDto cuenta) {
        mostrarEspera("Actualizando tu cuenta…");
        CuentaFirestore.ascender(user.getUid(), rol, usuarioId, () -> abrirRol(rol), e -> {
            Log.e(TAG, "No se pudo ascender la cuenta a " + rol, e);
            abrirRol(cuenta.getRol()); // sin permiso en las reglas: sigue con el rol anterior
        });
    }

    /** Primer ingreso: el rol se detecta por el correo; si no es admin ni superadmin, el usuario elige. */
    private void primerIngreso(FirebaseUser user) {
        String correo = user.getEmail() != null ? user.getEmail().toLowerCase() : "";

        if (SUPERADMINS.contains(correo)) {
            registrar(user, CuentaFirestore.ROL_SUPERADMIN, 0);
            return;
        }
        // ¿El superadmin lo creó como administrador de hotel (CRUD de Usuarios) con este correo?
        CuentaFirestore.buscarAdminPorCorreo(correo, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (admin == null) {
                    elegirRol(user);
                } else if (!admin.isActivo()) {
                    rechazar("Tu cuenta de administrador está suspendida. Comunícate con el superadministrador.");
                } else {
                    registrar(user, CuentaFirestore.ROL_ADMIN, admin.getId());
                }
            }

            @Override
            public void onError(Exception e) {
                errorDeRed(e);
            }
        });
    }

    /** Huésped o taxista: lo elige una sola vez y queda guardado en cuentas/{uid}. */
    private void elegirRol(FirebaseUser user) {
        layoutLoading.setVisibility(View.GONE);
        layoutElegirRol.setVisibility(View.VISIBLE);
        String nombre = user.getDisplayName();
        ((TextView) findViewById(R.id.tvBienvenida)).setText(
                nombre != null && !nombre.trim().isEmpty() ? "¡Hola, " + nombre.trim().split(" ")[0] + "!" : "¡Hola!");

        findViewById(R.id.btnSoyHuesped).setOnClickListener(v -> registrar(user, CuentaFirestore.ROL_CLIENTE, 0));
        findViewById(R.id.btnSoyTaxista).setOnClickListener(v -> registrar(user, CuentaFirestore.ROL_TAXISTA, 0));
        findViewById(R.id.btnOtraCuenta).setOnClickListener(v -> cambiarDeCuenta());
    }

    private void registrar(FirebaseUser user, String rol, int usuarioId) {
        mostrarEspera("Creando tu cuenta…");
        CuentaDto cuenta = new CuentaDto();
        cuenta.setCorreo(user.getEmail() != null ? user.getEmail().toLowerCase() : "");
        cuenta.setNombre(user.getDisplayName());
        cuenta.setRol(rol);
        cuenta.setUsuarioId(usuarioId);
        CuentaFirestore.crear(user.getUid(), cuenta, () -> abrirRol(rol), this::errorDeRed);
    }

    /** Un admin ya vinculado solo entra si el superadmin no lo eliminó ni suspendió. */
    private void revisarAdminVigente(int usuarioId) {
        CuentaFirestore.obtenerAdmin(usuarioId, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (admin == null) {
                    rechazar("Tu cuenta de administrador fue eliminada por el superadministrador.");
                } else if (!admin.isActivo()) {
                    rechazar("Tu cuenta de administrador está suspendida. Comunícate con el superadministrador.");
                } else {
                    abrirRol(CuentaFirestore.ROL_ADMIN);
                }
            }

            @Override
            public void onError(Exception e) {
                errorDeRed(e);
            }
        });
    }

    private void abrirRol(String rol) {
        Class<?> destino;
        switch (rol) {
            case CuentaFirestore.ROL_TAXISTA:
                destino = DriverActivity.class;
                break;
            case CuentaFirestore.ROL_ADMIN:
                destino = AdminActivity.class;
                break;
            case CuentaFirestore.ROL_SUPERADMIN:
                destino = SuperadminActivity.class;
                break;
            default:
                destino = ClientActivity.class;
                break;
        }
        Log.d(TAG, "Entrando como " + rol);
        startActivity(new Intent(this, destino));
        finish();
    }

    private void rechazar(String mensaje) {
        new AlertDialog.Builder(this)
                .setTitle("No puedes entrar")
                .setMessage(mensaje)
                .setCancelable(false)
                .setPositiveButton("Usar otra cuenta", (d, w) -> cambiarDeCuenta())
                .show();
    }

    private void errorDeRed(Exception e) {
        Log.e(TAG, "Error al leer la cuenta en Firestore", e);
        // PERMISSION_DENIED no es un problema de red: las reglas de Firestore rechazaron la operación
        boolean sinPermiso = e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED;
        new AlertDialog.Builder(this)
                .setTitle(sinPermiso ? "Sin permiso" : "Sin conexión")
                .setMessage(sinPermiso
                        ? "Firestore rechazó guardar o leer tu cuenta (reglas de seguridad). Avisa al administrador del proyecto."
                        : "No se pudo cargar tu cuenta. Revisa tu conexión e inténtalo de nuevo.")
                .setCancelable(false)
                .setPositiveButton("Reintentar", (d, w) -> {
                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                    if (user != null) resolverRol(user); else lanzarLogin();
                })
                .setNeutralButton("Usar otra cuenta", (d, w) -> cambiarDeCuenta())
                .setNegativeButton("Salir", (d, w) -> finish())
                .show();
    }

    /** Diapositiva 43: AuthUI.signOut() y de vuelta a FirebaseUI para entrar con otra cuenta. */
    private void cambiarDeCuenta() {
        mostrarEspera("Cerrando sesión…");
        AuthUI.getInstance().signOut(this).addOnCompleteListener(t -> lanzarLogin());
    }

    /** TEMPORAL: cada botón abre la pantalla del rol sin pasar por Firebase. */
    private void mostrarRolesDePrueba() {
        layoutLoading.setVisibility(View.GONE);
        layoutElegirRol.setVisibility(View.GONE);
        findViewById(R.id.layoutRolesPrueba).setVisibility(View.VISIBLE);
        findViewById(R.id.btnPruebaCliente).setOnClickListener(v -> abrirRol(CuentaFirestore.ROL_CLIENTE));
        findViewById(R.id.btnPruebaTaxista).setOnClickListener(v -> abrirRol(CuentaFirestore.ROL_TAXISTA));
        findViewById(R.id.btnPruebaAdmin).setOnClickListener(v -> abrirRol(CuentaFirestore.ROL_ADMIN));
        findViewById(R.id.btnPruebaSuperadmin).setOnClickListener(v -> abrirRol(CuentaFirestore.ROL_SUPERADMIN));
    }

    private void mostrarEspera(String texto) {
        layoutElegirRol.setVisibility(View.GONE);
        layoutLoading.setVisibility(View.VISIBLE);
        tvStatus.setText(texto);
    }
}
