package com.example.hotelgo.auth;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBackUnconditionally;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.espresso.matcher.BoundedMatcher;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.hotelgo.R;
import com.example.hotelgo.SplashActivity;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Pruebas de interfaz del login (Firebase Authentication + FirebaseUI).
 * <p>
 * Solo cubren lo que NO depende de la red ni de una cuenta real: el selector de método, la pantalla de correo
 * con su validación local, el botón Atrás y el paso Splash → Login. Ingresar con una cuenta de verdad (y la
 * elección huésped/taxista del primer ingreso) necesita el emulador de Firebase Auth o una cuenta de prueba.
 * <p>
 * Cada prueba cierra la sesión de Firebase antes de empezar: el login solo muestra el selector si no hay sesión.
 */
@RunWith(AndroidJUnit4.class)
public class LoginEspressoTest {

    /** La actividad tarda en abrir FirebaseUI; en un emulador lento puede pasar de un par de segundos. */
    private static final long TIMEOUT_MS = 8_000;

    private ActivityScenario<?> scenario;

    @Before
    public void sinSesion() {
        FirebaseAuth.getInstance().signOut();
    }

    @After
    public void cerrar() {
        if (scenario != null) scenario.close();
    }

    // ---- selector de método de ingreso ----

    @Test
    public void sinSesion_muestraElSelectorConCorreoYGoogle() {
        scenario = ActivityScenario.launch(LoginActivity.class);

        esperarVisible(R.id.btnAuthEmail);
        onView(withId(R.id.btnAuthGoogle)).check(matches(isDisplayed()));
        onView(withText("Bienvenido a HotelGo")).check(matches(isDisplayed()));
        onView(withText("Continuar con correo")).check(matches(isDisplayed()));
        onView(withText("Continuar con Google")).check(matches(isDisplayed()));
    }

    // ---- ingreso con correo ----

    @Test
    public void continuarConCorreo_abreLaPantallaParaEscribirElCorreo() {
        scenario = ActivityScenario.launch(LoginActivity.class);
        esperarVisible(R.id.btnAuthEmail);

        onView(withId(R.id.btnAuthEmail)).perform(click());

        esperarVisible(idDeFirebaseUi("email"));
        onView(withId(idDeFirebaseUi("button_sign_in"))).check(matches(isDisplayed()));
        onView(withId(idDeFirebaseUi("button_sign_up"))).check(matches(isDisplayed()));
    }

    @Test
    public void correoSinFormato_noAvanzaYMuestraError() {
        irALaPantallaDeCorreo();

        onView(withId(idDeFirebaseUi("email"))).perform(replaceText("correo-sin-arroba"));
        closeSoftKeyboard();
        onView(withId(idDeFirebaseUi("button_sign_in"))).perform(click());

        // Se queda en la misma pantalla y el campo marca el error (validación local, sin red)
        onView(withId(idDeFirebaseUi("email_layout"))).check(matches(tieneError()));
        onView(withId(idDeFirebaseUi("email"))).check(matches(isDisplayed()));
    }

    @Test
    public void correoVacio_noAvanzaYMuestraError() {
        irALaPantallaDeCorreo();

        onView(withId(idDeFirebaseUi("button_sign_in"))).perform(click());

        onView(withId(idDeFirebaseUi("email_layout"))).check(matches(tieneError()));
    }

    // ---- salir y entrada desde el Splash ----

    @Test
    public void atrasEnElSelector_cierraElLogin() {
        scenario = ActivityScenario.launch(LoginActivity.class);
        esperarVisible(R.id.btnAuthEmail);

        // Se guarda la actividad: ActivityScenario lanza excepción si se le pregunta por una ya destruida
        AtomicReference<Activity> login = new AtomicReference<>();
        scenario.onActivity(login::set);

        pressBackUnconditionally();

        // FirebaseUI devuelve "cancelado" sin respuesta y LoginActivity hace finish()
        long limite = SystemClock.uptimeMillis() + TIMEOUT_MS;
        while (!login.get().isFinishing() && SystemClock.uptimeMillis() < limite) {
            SystemClock.sleep(200);
        }
        assertTrue("LoginActivity debía cerrarse al volver atrás", login.get().isFinishing());
        scenario = null; // se cierra sola: llamar a scenario.close() después lanzaría NullPointerException
    }

    @Test
    public void splash_terminaEnElSelectorDeIngreso() {
        scenario = ActivityScenario.launch(SplashActivity.class);

        // El Splash dura unos 3 s antes de abrir el login
        esperarVisible(R.id.btnAuthEmail, TIMEOUT_MS + 4_000);
        onView(withId(R.id.btnAuthGoogle)).check(matches(isDisplayed()));
    }

    // ---- ayudas ----

    private void irALaPantallaDeCorreo() {
        scenario = ActivityScenario.launch(LoginActivity.class);
        esperarVisible(R.id.btnAuthEmail);
        onView(withId(R.id.btnAuthEmail)).perform(click());
        esperarVisible(idDeFirebaseUi("email"));
    }

    /** Los ids de las pantallas de FirebaseUI viven en su librería: se buscan por nombre en los recursos de la app. */
    private static int idDeFirebaseUi(String nombre) {
        Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int id = target.getResources().getIdentifier(nombre, "id", target.getPackageName());
        assertNotEquals("No existe el id " + nombre + " en los recursos", 0, id);
        return id;
    }

    private static void esperarVisible(int viewId) {
        esperarVisible(viewId, TIMEOUT_MS);
    }

    /** Espera (sondeando) a que una vista se muestre: la pantalla de FirebaseUI llega de forma asíncrona. */
    private static void esperarVisible(int viewId, long timeoutMs) {
        long limite = SystemClock.uptimeMillis() + timeoutMs;
        while (true) {
            try {
                onView(withId(viewId)).check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException | AssertionError e) {
                if (SystemClock.uptimeMillis() > limite) throw e;
                SystemClock.sleep(250);
            }
        }
    }

    /** El TextInputLayout tiene un mensaje de error visible. */
    private static Matcher<View> tieneError() {
        return new BoundedMatcher<View, TextInputLayout>(TextInputLayout.class) {
            @Override
            protected boolean matchesSafely(TextInputLayout layout) {
                CharSequence error = layout.getError();
                return error != null && error.length() > 0;
            }

            @Override
            public void describeTo(Description description) {
                description.appendText("TextInputLayout con mensaje de error");
            }
        };
    }
}
