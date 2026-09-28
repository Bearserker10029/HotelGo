package com.example.hotelgo.superadmin;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.hotelgo.R;
import com.example.hotelgo.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

public class SuperadminActivity extends AppCompatActivity {

    // Definimos pantallas principales donde SÍ debe verse el menú inferior
    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.superadminDashboardFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminHotelsFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminUsersFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.superadminLogsFragment);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_superadmin);
        EdgeToEdgeUtils.apply(this);

        // Obtenemos el controlador de navegación desde el FragmentContainerView
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentSuperadmin);

        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();

            BottomNavigationView bottomNav = findViewById(R.id.bottomNavSuperadmin);
            NavigationUI.setupWithNavController(bottomNav, navController);
            EdgeToEdgeUtils.applyBottomInset(bottomNav);

            // Escuchamos los cambios de pantalla para ocultar/mostrar el menú
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
                bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
            });
        }
    }
}