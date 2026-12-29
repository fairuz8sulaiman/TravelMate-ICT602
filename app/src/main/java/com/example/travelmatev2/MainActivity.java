package com.example.travelmatev2;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * TravelMate - Main Activity
 * ICT602 Group Project
 * JAVON GROUP
 *
 * STEP 2G.16
 * Main Activity Navigation Controller
 *
 * Responsibilities:
 * 1. Host five application fragments.
 * 2. Manage Material BottomNavigationView.
 * 3. Prevent duplicate fragment creation.
 * 4. Preserve fragment state during tab switching.
 * 5. Restore selected navigation tab.
 * 6. Handle Android Back navigation.
 * 7. Maintain system window inset compatibility.
 * 8. Prepare Home dashboard shortcut integration.
 */
public class MainActivity extends AppCompatActivity {

    // ==========================================
    // FRAGMENT TAGS
    // ==========================================

    private static final String TAG_HOME_FRAGMENT =
            "travelmate_home_fragment";

    private static final String TAG_TOOLS_FRAGMENT =
            "travelmate_tools_fragment";

    private static final String TAG_TRIPS_FRAGMENT =
            "travelmate_trips_fragment";

    private static final String TAG_PROFILE_FRAGMENT =
            "travelmate_profile_fragment";

    private static final String TAG_ABOUT_FRAGMENT =
            "travelmate_about_fragment";


    // ==========================================
    // SAVED INSTANCE STATE
    // ==========================================

    private static final String STATE_SELECTED_TAB =
            "travelmate_selected_tab";


    // ==========================================
    // VIEW REFERENCES AND NAVIGATION STATE
    // ==========================================

    private BottomNavigationView bottomNavigationView;

    private int selectedTabId = R.id.nav_home;


    // ==========================================
    // ACTIVITY INITIALISATION
    // ==========================================

    @Override
    protected void onCreate(
            @Nullable Bundle savedInstanceState
    ) {

        super.onCreate(savedInstanceState);

        configureSystemBars();

        setContentView(R.layout.activity_main);

        initialiseViews();

        applyWindowInsets();

        restoreNavigationState(savedInstanceState);

        configureBottomNavigation();

        configureBackNavigation();
    }


    // ==========================================
    // INITIALISE VIEW REFERENCES
    // ==========================================

    private void initialiseViews() {

        bottomNavigationView =
                findViewById(
                        R.id.bottomNavigationView
                );
    }


    // ==========================================
    // SYSTEM BAR CONFIGURATION
    // ==========================================

    private void configureSystemBars() {

        Window window = getWindow();

        WindowCompat.setDecorFitsSystemWindows(
                window,
                false
        );

        window.setStatusBarColor(
                Color.TRANSPARENT
        );

        window.setNavigationBarColor(
                Color.TRANSPARENT
        );

        if (Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.Q) {

            window.setStatusBarContrastEnforced(
                    false
            );

            window.setNavigationBarContrastEnforced(
                    false
            );
        }

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        window,
                        window.getDecorView()
                );

        controller.setAppearanceLightStatusBars(
                false
        );

        controller.setAppearanceLightNavigationBars(
                false
        );
    }


    // ==========================================
    // SYSTEM WINDOW INSETS
    // ==========================================

    private void applyWindowInsets() {

        View rootLayout =
                findViewById(R.id.main);

        final int initialPaddingLeft =
                rootLayout.getPaddingLeft();

        final int initialPaddingTop =
                rootLayout.getPaddingTop();

        final int initialPaddingRight =
                rootLayout.getPaddingRight();

        final int initialPaddingBottom =
                rootLayout.getPaddingBottom();


        ViewCompat.setOnApplyWindowInsetsListener(
                rootLayout,
                (view, windowInsets) -> {

                    Insets systemInsets =
                            windowInsets.getInsets(
                                    WindowInsetsCompat
                                            .Type.systemBars()

                                            | WindowInsetsCompat
                                            .Type.displayCutout()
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

                    /*
                     * System bar and display cutout insets
                     * are handled by the root layout.
                     *
                     * Remove these insets before passing
                     * them to child views to prevent
                     * duplicate bottom navigation padding.
                     */

                    return new WindowInsetsCompat.Builder(
                            windowInsets
                    )
                            .setInsets(
                                    WindowInsetsCompat
                                            .Type.systemBars()

                                            | WindowInsetsCompat
                                            .Type.displayCutout(),

                                    Insets.NONE
                            )
                            .build();
                }
        );

        ViewCompat.requestApplyInsets(rootLayout);
    }


    // ==========================================
    // RESTORE SELECTED NAVIGATION TAB
    // ==========================================

    private void restoreNavigationState(
            @Nullable Bundle savedInstanceState
    ) {

        if (savedInstanceState != null) {

            selectedTabId =
                    savedInstanceState.getInt(
                            STATE_SELECTED_TAB,
                            R.id.nav_home
                    );

        } else {

            selectedTabId = R.id.nav_home;
        }

        // Validate restored navigation ID.

        if (getFragmentTag(selectedTabId) == null) {

            selectedTabId = R.id.nav_home;
        }
    }


    // ==========================================
    // CONFIGURE BOTTOM NAVIGATION
    // ==========================================

    private void configureBottomNavigation() {

        /*
         * Display the default or restored fragment
         * before registering navigation listeners.
         */

        switchFragment(selectedTabId);

        bottomNavigationView.setSelectedItemId(
                selectedTabId
        );


        // Handle navigation item selection.

        bottomNavigationView
                .setOnItemSelectedListener(
                        item -> switchFragment(
                                item.getItemId()
                        )
                );


        /*
         * Repeatedly tapping the active tab
         * must not create another fragment.
         */

        bottomNavigationView
                .setOnItemReselectedListener(
                        item -> {
                            // Keep the current fragment.
                        }
                );
    }


    // ==========================================
    // MAP NAVIGATION ID TO FRAGMENT TAG
    // ==========================================

    @Nullable
    private String getFragmentTag(
            @IdRes int navigationItemId
    ) {

        if (navigationItemId == R.id.nav_home) {

            return TAG_HOME_FRAGMENT;

        } else if (
                navigationItemId == R.id.nav_tools
        ) {

            return TAG_TOOLS_FRAGMENT;

        } else if (
                navigationItemId == R.id.nav_trips
        ) {

            return TAG_TRIPS_FRAGMENT;

        } else if (
                navigationItemId == R.id.nav_profile
        ) {

            return TAG_PROFILE_FRAGMENT;

        } else if (
                navigationItemId == R.id.nav_about
        ) {

            return TAG_ABOUT_FRAGMENT;
        }

        return null;
    }


    // ==========================================
    // CREATE FRAGMENT WHEN REQUIRED
    // ==========================================

    @Nullable
    private Fragment createFragment(
            @IdRes int navigationItemId
    ) {

        if (navigationItemId == R.id.nav_home) {

            return new HomeFragment();

        } else if (
                navigationItemId == R.id.nav_tools
        ) {

            return new ToolsFragment();

        } else if (
                navigationItemId == R.id.nav_trips
        ) {

            return new TripsFragment();

        } else if (
                navigationItemId == R.id.nav_profile
        ) {

            return new ProfileFragment();

        } else if (
                navigationItemId == R.id.nav_about
        ) {

            return new AboutFragment();
        }

        return null;
    }


    // ==========================================
    // MAIN FRAGMENT NAVIGATION CONTROLLER
    // ==========================================

    private boolean switchFragment(
            @IdRes int navigationItemId
    ) {

        FragmentManager fragmentManager =
                getSupportFragmentManager();


        // Prevent unsafe Fragment transactions.

        if (isFinishing()
                || isDestroyed()
                || fragmentManager.isStateSaved()) {

            return false;
        }


        // Obtain the unique target Fragment tag.

        String targetTag =
                getFragmentTag(navigationItemId);

        if (targetTag == null) {

            return false;
        }


        // Reuse the existing Fragment if available.

        Fragment targetFragment =
                fragmentManager.findFragmentByTag(
                        targetTag
                );


        // Create a Fragment only on its first visit.

        if (targetFragment == null) {

            targetFragment =
                    createFragment(navigationItemId);

            if (targetFragment == null) {

                return false;
            }
        }


        // Begin a Fragment transaction.

        FragmentTransaction transaction =
                fragmentManager.beginTransaction();

        transaction.setReorderingAllowed(true);


        // Hide all inactive TravelMate fragments.

        for (Fragment fragment
                : fragmentManager.getFragments()) {

            if (fragment.isAdded()
                    && fragment.getId()
                    == R.id.fragmentContainer
                    && fragment != targetFragment) {

                transaction.hide(fragment);

                transaction.setMaxLifecycle(
                        fragment,
                        Lifecycle.State.STARTED
                );
            }
        }


        // Add or display the selected Fragment.

        if (targetFragment.isAdded()) {

            transaction.show(targetFragment);

        } else {

            transaction.add(
                    R.id.fragmentContainer,
                    targetFragment,
                    targetTag
            );
        }


        // Only the selected Fragment is RESUMED.

        transaction.setMaxLifecycle(
                targetFragment,
                Lifecycle.State.RESUMED
        );


        // Set the current primary navigation Fragment.

        transaction.setPrimaryNavigationFragment(
                targetFragment
        );


        /*
         * Execute immediately so rapid tab selections
         * cannot create duplicate Fragment instances.
         *
         * Tab switching does not use the back stack.
         */

        transaction.commitNow();


        // Update the current navigation state.

        selectedTabId = navigationItemId;

        return true;
    }


    // ==========================================
    // PUBLIC NAVIGATION METHOD
    // ==========================================

    /**
     * Allows HomeFragment and other application
     * components to navigate to a bottom tab.
     *
     * This method will be used in STEP 2G.17.
     */
    public void navigateToTab(
            @IdRes int navigationItemId
    ) {

        if (bottomNavigationView == null
                || isFinishing()
                || isDestroyed()
                || getSupportFragmentManager()
                .isStateSaved()) {

            return;
        }

        if (getFragmentTag(navigationItemId)
                == null) {

            return;
        }

        if (bottomNavigationView.getSelectedItemId()
                == navigationItemId) {

            return;
        }

        bottomNavigationView.setSelectedItemId(
                navigationItemId
        );
    }


    // ==========================================
    // ANDROID BACK NAVIGATION
    // ==========================================

    private void configureBackNavigation() {

        getOnBackPressedDispatcher().addCallback(

                this,

                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        /*
                         * From Tools, Trips, Profile
                         * or About, return to Home.
                         */

                        if (selectedTabId
                                != R.id.nav_home) {

                            navigateToTab(
                                    R.id.nav_home
                            );

                            return;
                        }


                        /*
                         * If already on Home,
                         * close MainActivity.
                         *
                         * SplashActivity was finished
                         * during initial navigation.
                         */

                        finish();
                    }
                }
        );
    }


    // ==========================================
    // SAVE SELECTED NAVIGATION TAB
    // ==========================================

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState
    ) {

        super.onSaveInstanceState(outState);

        outState.putInt(
                STATE_SELECTED_TAB,
                selectedTabId
        );
    }


    // ==========================================
    // RESTORE NAVIGATION VIEW CONSISTENCY
    // ==========================================

    @Override
    protected void onRestoreInstanceState(
            @NonNull Bundle savedInstanceState
    ) {

        super.onRestoreInstanceState(
                savedInstanceState
        );

        /*
         * Keep the selected navigation item
         * consistent with the restored Fragment.
         */

        if (bottomNavigationView != null) {

            bottomNavigationView
                    .getMenu()
                    .findItem(selectedTabId)
                    .setChecked(true);
        }
    }


    // ==========================================
    // ACTIVITY LIFECYCLE CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        if (bottomNavigationView != null) {

            bottomNavigationView
                    .setOnItemSelectedListener(null);

            bottomNavigationView
                    .setOnItemReselectedListener(null);

            bottomNavigationView = null;
        }

        super.onDestroy();
    }
}
