package com.example.hotelgo.driver;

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
 * Host Activity for the Taxista (Driver) role.
 */
public class DriverActivity extends AppCompatActivity {

    private static final Set<Integer> TAB_ROOT_DESTINATIONS = new HashSet<>();

    static {
        TAB_ROOT_DESTINATIONS.add(R.id.driverHomeFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverActiveTripFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverHistoryFragment);
        TAB_ROOT_DESTINATIONS.add(R.id.driverProfileFragment);
    }

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver);
        EdgeToEdgeUtils.apply(this);
        DriverNotifications.createChannel(this);

        if (savedInstanceState == null && !DriverNotifications.hasPermission(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragmentDriver);
        NavController navController = navHostFragment.getNavController();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavDriver);
        NavigationUI.setupWithNavController(bottomNav, navController);
        EdgeToEdgeUtils.applyBottomInset(bottomNav);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTabRoot = TAB_ROOT_DESTINATIONS.contains(destination.getId());
            bottomNav.setVisibility(isTabRoot ? View.VISIBLE : View.GONE);
        });
    }
}
