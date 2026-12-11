package com.example.hotelgo.ai;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

/** Solo en builds debug: el token aparece en Logcat y se registra a mano en Firebase Console. */
public final class AppCheckInstaller {
    private AppCheckInstaller() {}

    public static void install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
    }
}
