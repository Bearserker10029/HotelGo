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
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverActivity;
import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.firestore.UsuarioDto;
import com.example.hotelgo.firestore.UsuarioFirestore;
import com.example.hotelgo.model.UserProfile;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.FirebaseLoginResponse;
import com.example.hotelgo.network.dto.LoginRequest;
import com.example.hotelgo.network.dto.LoginResponse;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.superadmin.SuperadminActivity;
import com.firebase.ui.auth.AuthUI;
import com.firebase.ui.auth.FirebaseAuthUIActivityResultContract;
import com.firebase.ui.auth.IdpResponse;
import com.firebase.ui.auth.data.model.FirebaseAuthUIAuthenticationResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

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

    /** Máximo que se espera a la web de taxistas al iniciar sesión antes de seguir por Firebase. */
    private static final long TOPE_WEB_TAXISTAS_SEGUNDOS = 8;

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

    /** Administrador (usuarios/{id}) con el que se está entrando: dice si aún tiene la clave temporal. */
    private UsuarioDto adminPendiente;

    private TextView tvStatus;
    private View layoutCorreo;
    private boolean modoRegistro = false;
    private View layoutLoading;
    private View layoutElegirRol;
    private final ExecutorService authExecutor = Executors.newSingleThreadExecutor();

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
        layoutCorreo = findViewById(R.id.layoutCorreo);
        configurarFormulario();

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

    /** Muestra el formulario propio de HotelGo (correo y contraseña, o Google). */
    private void lanzarLogin() {
        layoutLoading.setVisibility(View.GONE);
        layoutElegirRol.setVisibility(View.GONE);
        layoutCorreo.setVisibility(View.VISIBLE);
        mostrarErrorAuth(null);
    }

    /** Google sigue con FirebaseUI (un solo proveedor: va directo a elegir la cuenta de Google). */
    private void lanzarGoogle() {
        mostrarEspera("Abriendo Google…");
        Intent intent = AuthUI.getInstance()
                .createSignInIntentBuilder()
                .setAvailableProviders(Arrays.asList(new AuthUI.IdpConfig.GoogleBuilder().build()))
                .setTheme(R.style.Theme_HotelGo_Auth)
                .build();
        signInLauncher.launch(intent);
    }

    // ---------------- Formulario propio: correo y contraseña ----------------

    private void configurarFormulario() {
        findViewById(R.id.btnAuthGoogle).setOnClickListener(v -> lanzarGoogle());
        findViewById(R.id.btnAuthPrincipal).setOnClickListener(v -> enviarFormulario());
        findViewById(R.id.btnAuthCambiarModo).setOnClickListener(v -> {
            modoRegistro = !modoRegistro;
            pintarModo();
        });
        findViewById(R.id.btnAuthOlvide).setOnClickListener(v -> recuperarClave());

        android.widget.EditText etClave = findViewById(R.id.etAuthClave);
        findViewById(R.id.btnAuthVerClave).setOnClickListener(v -> {
            boolean oculta = (etClave.getInputType() & android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0;
            etClave.setInputType(android.text.InputType.TYPE_CLASS_TEXT | (oculta
                    ? android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD));
            etClave.setSelection(etClave.getText().length());
        });
        pintarModo();
    }

    private void pintarModo() {
        ((TextView) findViewById(R.id.tvAuthSubtitulo)).setText(
                modoRegistro ? "Crea tu cuenta para continuar" : "Inicia sesión para continuar");
        ((TextView) findViewById(R.id.btnAuthPrincipal)).setText(modoRegistro ? "Crear cuenta" : "Iniciar sesión");
        ((TextView) findViewById(R.id.btnAuthCambiarModo)).setText(modoRegistro
                ? "¿Ya tienes cuenta? Inicia sesión" : "¿No tienes cuenta? Crear cuenta");
        findViewById(R.id.boxAuthNombre).setVisibility(modoRegistro ? View.VISIBLE : View.GONE);
        ((android.widget.EditText) findViewById(R.id.etAuthCorreo)).setHint(modoRegistro ? "Correo electrónico" : "Correo o nombre de usuario");
        findViewById(R.id.btnAuthOlvide).setVisibility(modoRegistro ? View.GONE : View.VISIBLE);
        mostrarErrorAuth(null);
    }

    private void mostrarErrorAuth(String mensaje) {
        TextView tv = findViewById(R.id.tvAuthError);
        tv.setText(mensaje);
        tv.setVisibility(mensaje == null ? View.GONE : View.VISIBLE);
    }

    private void enviarFormulario() {
        String correo = ((android.widget.EditText) findViewById(R.id.etAuthCorreo)).getText().toString().trim();
        // Al iniciar sesión se acepta el nombre de perfil de las cuentas de prueba («Juan Pérez») además del correo
        if (!modoRegistro) correo = AliasCuentas.resolver(correo);
        String clave = ((android.widget.EditText) findViewById(R.id.etAuthClave)).getText().toString();
        String nombre = ((android.widget.EditText) findViewById(R.id.etAuthNombre)).getText().toString()
                .trim().replaceAll("\\s+", " ");

        if (modoRegistro && nombre.split(" ").length < 2) {
            mostrarErrorAuth("Ingresa tu nombre y apellido.");
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            mostrarErrorAuth(modoRegistro ? "Escribe un correo electrónico válido." : "Escribe tu correo o tu nombre de usuario.");
        } else if (clave.isEmpty()) {
            mostrarErrorAuth("Escribe tu contraseña.");
        } else if (modoRegistro && PasswordPolicy.validar(clave, correo) != null) {
            mostrarErrorAuth("Contraseña: " + PasswordPolicy.validar(clave, correo));
        } else if (modoRegistro) {
            mostrarErrorAuth(null);
            mostrarEspera("Creando tu cuenta…");
            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.createUserWithEmailAndPassword(correo, clave).addOnCompleteListener(task -> {
                if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                    falloAuth(task.getException());
                    return;
                }
                FirebaseUser nuevo = auth.getCurrentUser();
                nuevo.updateProfile(new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                .setDisplayName(nombre).build())
                        .addOnCompleteListener(t -> verificarCorreo(nuevo));
            });
        } else {
            mostrarErrorAuth(null);
            mostrarEspera("Iniciando sesión…");
            iniciarSesion(correo, clave);
        }
    }

    /**
     * Un solo inicio de sesión para todos. Primero se pregunta a la web de taxistas (POST /api/auth/login): si el
     * correo y la contraseña son de un conductor, el servidor devuelve un Custom Token de Firebase y se entra como
     * conductor. En cualquier otro caso (no es conductor, no hay conexión con la web, etc.) se entra por Firebase
     * con correo y contraseña, como huésped, administrador o superadministrador.
     */
    private void iniciarSesion(String correo, String clave) {
        authExecutor.execute(() -> {
            LoginResponse conductor = null;
            int code = 0;
            try {
                retrofit2.Call<LoginResponse> llamada =
                        ApiClient.taxiApi().loginConContrasena(new LoginRequest(correo, clave));
                // Tope corto para TODA la llamada: si la web de taxistas está caída o no responde, el inicio de
                // sesión sigue por Firebase en pocos segundos (huéspedes y administradores no dependen de ella)
                llamada.timeout().timeout(TOPE_WEB_TAXISTAS_SEGUNDOS, java.util.concurrent.TimeUnit.SECONDS);
                Response<LoginResponse> response = llamada.execute();
                code = response.code();
                conductor = response.body();
            } catch (IOException e) {
                Log.w(TAG, "Sin respuesta de la web de taxistas, se prueba con Firebase: " + e.getMessage());
            }
            final int codigo = code;
            final LoginResponse cuerpo = conductor;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                resolverInicioDeSesion(correo, clave, codigo, cuerpo);
            });
        });
    }

    private void resolverInicioDeSesion(String correo, String clave, int code, LoginResponse body) {
        if (code == 403) {
            // El servidor solo lo revela a quien conoce la contraseña
            falloConductor("Tu cuenta de conductor está deshabilitada. Comunícate con la administración.");
        } else if (code >= 200 && code < 300 && body != null && "TAXISTA".equalsIgnoreCase(body.rol)) {
            if ("PENDIENTE".equalsIgnoreCase(body.estado)) {
                falloConductor("Tu cuenta está pendiente de aprobación por el Superadministrador.");
            } else if ("DESHABILITADO".equalsIgnoreCase(body.estado) || !body.habilitado) {
                falloConductor("Tu cuenta de conductor está deshabilitada. Comunícate con la administración.");
            } else if (body.firebaseToken == null || body.firebaseToken.isEmpty()) {
                // El servidor no firma Custom Tokens (sin clave de Firebase Admin): el registro web ya creó la
                // cuenta de Firebase del conductor con esta misma contraseña, así que entra por Firebase normal
                iniciarConFirebase(correo, clave);
            } else {
                canjearCustomToken(body);
            }
        } else {
            // No es conductor (401, otro rol, sin conexión...): inicio de sesión normal con Firebase
            iniciarConFirebase(correo, clave);
        }
    }

    private void iniciarConFirebase(String correo, String clave) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(correo, clave).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                falloAuth(task.getException());
            } else {
                verificarCorreo(auth.getCurrentUser());
            }
        });
    }

    private void canjearCustomToken(LoginResponse body) {
        mostrarEspera("Abriendo tu sesión…");
        FirebaseAuth.getInstance().signInWithCustomToken(body.firebaseToken).addOnCompleteListener(task -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (!task.isSuccessful() || user == null) {
                Log.e(TAG, "signInWithCustomToken falló", task.getException());
                falloConductor("No se pudo abrir tu sesión de Firebase. Inténtalo de nuevo.");
            } else {
                Log.d(TAG, "Sesión de Firebase por Custom Token, uid: " + user.getUid());
                validarTaxista(user, true);
            }
        });
    }

    private void falloConductor(String mensaje) {
        lanzarLogin();
        mostrarErrorAuth(mensaje);
    }

    private void recuperarClave() {
        String correo = AliasCuentas.resolver(((android.widget.EditText) findViewById(R.id.etAuthCorreo)).getText().toString().trim());
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            mostrarErrorAuth("Escribe tu correo arriba y vuelve a tocar \"¿Olvidaste tu contraseña?\".");
            return;
        }
        FirebaseAuth.getInstance().sendPasswordResetEmail(correo).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                mostrarErrorAuth(null);
                Toast.makeText(this, "Si el correo tiene cuenta, te enviamos un enlace para cambiar la contraseña.",
                        Toast.LENGTH_LONG).show();
            } else {
                falloAuth(task.getException());
            }
        });
    }

    /** Vuelve al formulario con un mensaje en español según el error de Firebase. */
    private void falloAuth(Exception e) {
        Log.e(TAG, "Error de autenticación", e);
        String mensaje;
        if (e instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
            mensaje = "Ese correo ya tiene una cuenta. Inicia sesión o usa \"¿Olvidaste tu contraseña?\".";
        } else if (e instanceof com.google.firebase.auth.FirebaseAuthWeakPasswordException) {
            mensaje = "La contraseña es muy débil. Usa al menos 8 caracteres.";
        } else if (e instanceof com.google.firebase.auth.FirebaseAuthInvalidUserException
                || e instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
            mensaje = "Correo o contraseña incorrectos.";
        } else if (e instanceof com.google.firebase.FirebaseNetworkException) {
            mensaje = "Sin conexión. Revisa tu internet e inténtalo de nuevo.";
        } else if (e instanceof com.google.firebase.FirebaseTooManyRequestsException) {
            mensaje = "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.";
        } else {
            mensaje = "No se pudo completar la operación. Inténtalo de nuevo.";
        }
        lanzarLogin();
        mostrarErrorAuth(mensaje);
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
            Log.d(TAG, "Canceló el Log-in con Google");
            lanzarLogin(); // vuelve al formulario en vez de salir de la app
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
                } else if (!cuenta.estaActiva()) {
                    rechazar("Tu cuenta está suspendida. Comunícate con el superadministrador.");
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
        if (correo.isEmpty()) {
            abrirRol(cuenta.getRol()); // sesión por Custom Token (conductor): no tiene correo que ascender
            return;
        }
        if (SUPERADMINS.contains(correo)) {
            ascender(user, CuentaFirestore.ROL_SUPERADMIN, 0, cuenta);
            return;
        }
        CuentaFirestore.buscarAdminPorCorreo(correo, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (admin != null && admin.isActivo()) {
                    adminPendiente = admin;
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

        if (correo.isEmpty()) {
            // Sesión por Custom Token (solo la usan los conductores) cuya cuenta de Firestore aún no existe
            validarTaxista(user, true);
            return;
        }
        if (SUPERADMINS.contains(correo)) {
            registrar(user, CuentaFirestore.ROL_SUPERADMIN, 0);
            return;
        }
        // ¿El superadmin lo creó como administrador de hotel (CRUD de Usuarios) con este correo?
        CuentaFirestore.buscarAdminPorCorreo(correo, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (admin == null) {
                    elegirRolOTaxista(user);
                } else if (!admin.isActivo()) {
                    rechazar("Tu cuenta de administrador está suspendida. Comunícate con el superadministrador.");
                } else {
                    adminPendiente = admin;
                    registrar(user, CuentaFirestore.ROL_ADMIN, admin.getId());
                }
            }

            @Override
            public void onError(Exception e) {
                errorDeRed(e);
            }
        });
    }

    /**
     * Primer ingreso de una cuenta sin rol: si la web de taxistas ya la reconoce como conductor registrado
     * (POST /api/auth/firebase responde 200), entra directo como conductor sin preguntar. Si no es conductor
     * (404) o la web no responde, se le pregunta como siempre: huésped o taxista.
     */
    private void elegirRolOTaxista(FirebaseUser user) {
        mostrarEspera("Verificando tu cuenta…");
        authExecutor.execute(() -> {
            int code;
            try {
                retrofit2.Call<FirebaseLoginResponse> consulta = ApiClient.taxiApi().loginFirebase();
                consulta.timeout().timeout(TOPE_WEB_TAXISTAS_SEGUNDOS, java.util.concurrent.TimeUnit.SECONDS);
                code = consulta.execute().code();
            } catch (IOException e) {
                Log.w(TAG, "No se pudo consultar si la cuenta es de un conductor: " + e.getMessage());
                code = -1;
            }
            final boolean esConductor = code >= 200 && code < 300;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (esConductor) {
                    validarTaxista(user, true);
                } else {
                    elegirRol(user);
                }
            });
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
        findViewById(R.id.btnSoyTaxista).setOnClickListener(v -> validarTaxista(user, true));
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

    /**
     * Valida la sesión del taxista contra POST /api/auth/firebase antes de permitir el ingreso al panel
     * de conductor:
     * - 200 OK con habilitado == true (estado == "HABILITADO"): guarda taxistaId y perfil y abre DriverActivity.
     * - 200 OK con habilitado == false:
     *     - PENDIENTE: "Tu cuenta está pendiente de aprobación por el Superadministrador"
     *     - DESHABILITADO: "Tu cuenta de conductor está deshabilitada"
     * - 404 Not Found: no está registrado en la web; indica registrarse en /registro-taxista.
     */
    private void validarTaxista(FirebaseUser user, boolean crearCuentaEnFirestore) {
        mostrarEspera("Verificando tu cuenta de conductor…");
        authExecutor.execute(() -> {
            try {
                Response<FirebaseLoginResponse> response = ApiClient.taxiApi().loginFirebase().execute();
                int code = response.code();
                FirebaseLoginResponse body = response.body();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (code == 404) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                                .setTitle("Registro de taxista requerido")
                                .setMessage("Tu cuenta no está registrada como taxista en la plataforma web. "
                                        + "Regístrate primero en /registro-taxista para poder ingresar como conductor.")
                                .setCancelable(false)
                                .setPositiveButton("Usar otra cuenta", (d, w) -> cambiarDeCuenta());
                        if (crearCuentaEnFirestore && user != null) {
                            builder.setNeutralButton("Volver", (d, w) -> elegirRol(user));
                        }
                        builder.show();
                        return;
                    }
                    if (!response.isSuccessful() || body == null) {
                        errorValidacionTaxista(user, crearCuentaEnFirestore,
                                "No se pudo verificar tu cuenta de conductor (código " + code + ").");
                        return;
                    }

                    DriverPreferences.saveDriverSession(this, body);
                    guardarPerfilLocalTaxista(body);

                    if (crearCuentaEnFirestore && user != null) {
                        CuentaDto cuenta = new CuentaDto();
                        // Con Custom Token el usuario de Firebase no tiene correo ni nombre: salen de la respuesta
                        String correoCuenta = user.getEmail() != null ? user.getEmail() : body.correo;
                        cuenta.setCorreo(correoCuenta != null ? correoCuenta.toLowerCase() : "");
                        String nombreCuenta = user.getDisplayName() != null ? user.getDisplayName()
                                : ((body.nombres != null ? body.nombres : "") + " "
                                + (body.apellidos != null ? body.apellidos : "")).trim();
                        cuenta.setNombre(nombreCuenta);
                        cuenta.setRol(CuentaFirestore.ROL_TAXISTA);
                        cuenta.setUsuarioId(body.taxistaId != null ? body.taxistaId.intValue() : 0);
                        CuentaFirestore.crear(user.getUid(), cuenta, () -> {},
                                e -> Log.w(TAG, "No se pudo guardar rol taxista en Firestore", e));
                    }

                    boolean habilitado = body.habilitado || "HABILITADO".equalsIgnoreCase(body.estado);
                    if (habilitado) {
                        Log.d(TAG, "Taxista habilitado, taxistaId=" + body.taxistaId);
                        registrarInicioDeSesion(CuentaFirestore.ROL_TAXISTA);
                        startActivity(new Intent(this, DriverActivity.class));
                        finish();
                    } else if ("PENDIENTE".equalsIgnoreCase(body.estado)) {
                        rechazar("Tu cuenta está pendiente de aprobación por el Superadministrador");
                    } else if ("DESHABILITADO".equalsIgnoreCase(body.estado)) {
                        rechazar("Tu cuenta de conductor está deshabilitada");
                    } else {
                        rechazar(body.message != null && !body.message.isEmpty()
                                ? body.message
                                : "Tu cuenta de conductor no está habilitada.");
                    }
                });
            } catch (IOException e) {
                Log.e(TAG, "Error de red al validar taxista en /api/auth/firebase", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    errorValidacionTaxista(user, crearCuentaEnFirestore,
                            "No se pudo conectar con el servicio de taxistas. Revisa tu conexión e inténtalo de nuevo.");
                });
            }
        });
    }

    private void guardarPerfilLocalTaxista(FirebaseLoginResponse body) {
        TaxistaDto p = body.perfil;
        String nombres = p != null && p.nombres != null ? p.nombres : body.nombres;
        String apellidos = p != null && p.apellidos != null ? p.apellidos : body.apellidos;
        String correo = p != null && p.correoElectronico != null ? p.correoElectronico : body.correo;
        String telefono = p != null && p.telefono != null ? p.telefono : "";
        UserProfile actual = ProfileRepository.get(this, ProfileRepository.ROLE_DRIVER);
        ProfileRepository.saveLocal(this, ProfileRepository.ROLE_DRIVER, new UserProfile(
                nombres != null && !nombres.isEmpty() ? nombres : actual.getFirstName(),
                apellidos != null && !apellidos.isEmpty() ? apellidos : actual.getLastName(),
                correo != null && !correo.isEmpty() ? correo : actual.getEmail(),
                !telefono.isEmpty() ? telefono : actual.getPhone(),
                actual.getAddress()
        ));
    }

    private void errorValidacionTaxista(FirebaseUser user, boolean crearCuentaEnFirestore, String mensaje) {
        new AlertDialog.Builder(this)
                .setTitle("Sin conexión")
                .setMessage(mensaje)
                .setCancelable(false)
                .setPositiveButton("Reintentar", (d, w) -> validarTaxista(user, crearCuentaEnFirestore))
                .setNeutralButton("Usar otra cuenta", (d, w) -> cambiarDeCuenta())
                .setNegativeButton("Salir", (d, w) -> finish())
                .show();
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
                    adminPendiente = admin;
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
        if (CuentaFirestore.ROL_ADMIN.equals(rol) && !MODO_PRUEBA && adminPendiente != null
                && adminPendiente.isClaveTemporal()) {
            FirebaseUser actual = FirebaseAuth.getInstance().getCurrentUser();
            if (actual != null && entroConContrasena(actual)) {
                UsuarioDto admin = adminPendiente;
                adminPendiente = null; // "Más tarde" entra sin volver a preguntar en este ingreso
                pedirCambioDeClave(actual, admin);
                return;
            }
        }
        if (CuentaFirestore.ROL_TAXISTA.equals(rol) && !MODO_PRUEBA) {
            validarTaxista(FirebaseAuth.getInstance().getCurrentUser(), false);
            return;
        }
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
        registrarInicioDeSesion(rol);
        startActivity(new Intent(this, destino));
        finish();
    }

    /**
     * El superadmin le asignó una contraseña temporal: se le pide cambiarla ahora. Puede dejarlo para después,
     * pero se le vuelve a pedir en cada ingreso hasta que la cambie.
     */
    private void pedirCambioDeClave(FirebaseUser user, UsuarioDto admin) {
        layoutLoading.setVisibility(View.GONE);
        int dp = (int) (getResources().getDisplayMetrics().density * 20);
        android.widget.LinearLayout caja = new android.widget.LinearLayout(this);
        caja.setOrientation(android.widget.LinearLayout.VERTICAL);
        caja.setPadding(dp, dp / 2, dp, 0);
        android.widget.EditText etNueva = campoClave("Nueva contraseña");
        android.widget.EditText etRepetir = campoClave("Repite la nueva contraseña");
        caja.addView(etNueva);
        caja.addView(etRepetir);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Cambia tu contraseña temporal")
                .setMessage("Entraste con una contraseña temporal que te asignó el superadministrador. "
                        + "Cámbiala a la brevedad para proteger tu cuenta.\n\nRequisitos: "
                        + PasswordPolicy.requisitos())
                .setView(caja)
                .setCancelable(false)
                .setPositiveButton("Cambiar ahora", null) // se asigna abajo para no cerrarse si hay un error
                .setNegativeButton("Más tarde", (d, w) -> abrirRol(CuentaFirestore.ROL_ADMIN))
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nueva = etNueva.getText().toString();
            String problema = PasswordPolicy.validar(nueva, user.getEmail());
            if (problema != null) {
                etNueva.setError(problema);
            } else if (!nueva.equals(etRepetir.getText().toString())) {
                etRepetir.setError("Las contraseñas no coinciden");
            } else {
                v.setEnabled(false);
                // Si la nueva sirve para re-autenticarse, es IGUAL a la actual: no se permite
                com.google.firebase.auth.AuthCredential prueba =
                        com.google.firebase.auth.EmailAuthProvider.getCredential(user.getEmail(), nueva);
                user.reauthenticate(prueba).addOnCompleteListener(reauth -> {
                    if (reauth.isSuccessful()) {
                        v.setEnabled(true);
                        etNueva.setError("La nueva contraseña no puede ser igual a la actual");
                    } else if (reauth.getException() instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
                        cambiarClave(user, admin, nueva, v, dialogo); // es distinta: se puede cambiar
                    } else {
                        v.setEnabled(true);
                        Log.e(TAG, "No se pudo comprobar la contraseña actual", reauth.getException());
                        Toast.makeText(this, "No se pudo verificar la contraseña. Revisa tu conexión e inténtalo "
                                + "de nuevo.", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }));
        dialogo.show();
    }

    private void cambiarClave(FirebaseUser user, UsuarioDto admin, String nueva, View boton, AlertDialog dialogo) {
        user.updatePassword(nueva).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                UsuarioFirestore.marcarClaveCambiada(admin.getId());
                LogFirestore.evento(CuentaFirestore.ROL_ADMIN, "Cambió su contraseña temporal",
                        "El administrador reemplazó la contraseña temporal por una propia.", "Autenticación");
                Toast.makeText(this, "Contraseña actualizada", Toast.LENGTH_SHORT).show();
                dialogo.dismiss();
                abrirRol(CuentaFirestore.ROL_ADMIN);
            } else {
                boton.setEnabled(true);
                Log.e(TAG, "No se pudo cambiar la contraseña", task.getException());
                Toast.makeText(this, "No se pudo cambiar la contraseña. Cierra sesión, vuelve a entrar "
                        + "e inténtalo de nuevo.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private android.widget.EditText campoClave(String pista) {
        android.widget.EditText campo = new android.widget.EditText(this);
        campo.setHint(pista);
        campo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return campo;
    }

    /** Deja en "logs" que esta cuenta inició sesión (el superadmin lo ve en Logs, filtrable por rol). */
    private void registrarInicioDeSesion(String rol) {
        if (MODO_PRUEBA) return;
        LogFirestore.evento(rol, "Inicio de sesión", "La cuenta entró a la app como " + rol + ".", "Autenticación");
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
        Sesion.detenerListeners();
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
        layoutCorreo.setVisibility(View.GONE);
        layoutLoading.setVisibility(View.VISIBLE);
        tvStatus.setText(texto);
    }
}
