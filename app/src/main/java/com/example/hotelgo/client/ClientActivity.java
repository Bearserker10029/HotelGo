package com.example.hotelgo.client;

import android.Manifest;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.hotelgo.R;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

/**
 * Host Activity for the Cliente role: a single NavHostFragment driven by
 * nav_graph_client.xml, plus a BottomNavigationView that is only shown on
 * the four tab-root destinations (Home, Buscar, Reservas, Perfil).
 */

public class ClientActivity extends AppCompatActivity {

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.homeFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.searchFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.reservationsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.profileFragment);
    }

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    private boolean permissionAsked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_client);
        EdgeToEdgeUtils.apply(this);
        ClientNotifications.createChannels(this);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentClient);
        NavController navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavClient);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
            bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);

            // Se pide el permiso de notificaciones al entrar al Home (ya con sesión iniciada)
            if (destination.getId() == R.id.homeFragment && !permissionAsked
                    && !ClientNotifications.hasPermission(this)) {
                permissionAsked = true;
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });
    }

}
