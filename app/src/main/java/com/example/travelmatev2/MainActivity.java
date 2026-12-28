package com.example.travelmatev2;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.FragmentManager;

/**
 * TravelMate - Main Activity
 * ICT602 Group Project
 * JAVON GROUP
 *
 * STEP 2F.10
 *
 * Responsibilities:
 * 1. Initialise the main application layout.
 * 2. Configure edge-to-edge display.
 * 3. Configure white system bar icons.
 * 4. Handle system window insets.
 * 5. Display the Home Fragment.
 * 6. Prevent duplicate Fragment instances.
 * 7. Prepare for future Bottom Navigation.
 */
public class MainActivity extends AppCompatActivity {

    // ==========================================
    // FRAGMENT TAG
    // ==========================================

    private static final String TAG_HOME_FRAGMENT =
            "travelmate_home_fragment";

    // ==========================================
    // ACTIVITY INITIALISATION
    // ==========================================

    @Override
    protected void onCreate(
            @Nullable Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Configure edge-to-edge and system bars.

        configureSystemBars();

        // Load the existing main activity layout.

        setContentView(R.layout.activity_main);

        // Protect content from overlapping system bars.

        applyWindowInsets();

        // Display the main dashboard.

        loadHomeFragment();
    }

    // ==========================================
    // SYSTEM BAR CONFIGURATION
    // ==========================================

    private void configureSystemBars() {

        Window window = getWindow();

        // Enable edge-to-edge display.

        WindowCompat.setDecorFitsSystemWindows(
                window,
                false
        );

        // Allow the premium background to extend
        // behind the system bars.

        window.setStatusBarColor(
                Color.TRANSPARENT
        );

        window.setNavigationBarColor(
                Color.TRANSPARENT
        );

        // Disable automatic contrast backgrounds
        // on supported Android versions.

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.Q) {

            window.setStatusBarContrastEnforced(
                    false
            );

            window.setNavigationBarContrastEnforced(
                    false
            );
        }

        // Configure system bar icon appearance.

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        window,
                        window.getDecorView()
                );

        // False means light icons on dark background.

        controller.setAppearanceLightStatusBars(
                false
        );

        controller.setAppearanceLightNavigationBars(
                false
        );
    }

    // ==========================================
    // WINDOW INSETS HANDLING
    // ==========================================

    private void applyWindowInsets() {

        View rootLayout =
                findViewById(R.id.main);

        // Preserve original layout padding.

        final int initialPaddingLeft =
                rootLayout.getPaddingLeft();

        final int initialPaddingTop =
                rootLayout.getPaddingTop();

        final int initialPaddingRight =
                rootLayout.getPaddingRight();

        final int initialPaddingBottom =
                rootLayout.getPaddingBottom();

        // Apply system bar and display cutout insets.

        ViewCompat.setOnApplyWindowInsetsListener(
                rootLayout,
                (view, windowInsets) -> {

                    Insets systemInsets =
                            windowInsets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                                            | WindowInsetsCompat.Type.displayCutout()
                            );

                    view.setPadding(

                            initialPaddingLeft
                                    + systemInsets.left,

                            initialPaddingTop
                                    + systemInsets.top,

                            initialPaddingRight
                                    + systemInsets.right,

                            initialPaddingBottom
                                    + systemInsets.bottom
                    );

                    return windowInsets;
                }
        );

        // Request initial inset calculation.

        ViewCompat.requestApplyInsets(
                rootLayout
        );
    }

    // ==========================================
    // LOAD HOME FRAGMENT
    // ==========================================

    private void loadHomeFragment() {

        FragmentManager fragmentManager =
                getSupportFragmentManager();

        // Avoid duplicate fragments when Android
        // restores the Activity after rotation
        // or configuration changes.

        if (fragmentManager.findFragmentById(
                R.id.fragmentContainer
        ) != null) {

            return;
        }

        // Create and display the Home Fragment.

        fragmentManager
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(
                        R.id.fragmentContainer,
                        new HomeFragment(),
                        TAG_HOME_FRAGMENT
                )
                .commit();
    }
}
