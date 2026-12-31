package com.example.travelmatev2;

import android.content.Intent;
import android.util.Log;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * TravelMate - Main Activity
 * ICT602 Group Project
 * JAVON GROUP
 * <p>
 * STEP 2H.4.1D.2C
 * Main Activity Navigation Controller
 * and AndroidX Edge-to-Edge Refinement
 * <p>
 * Responsibilities:
 * 1. Host five application fragments.
 * 2. Manage Material BottomNavigationView.
 * 3. Prevent duplicate fragment creation.
 * 4. Preserve fragment state during tab switching.
 * 5. Restore selected navigation tab.
 * 6. Handle Android Back navigation.
 * 7. Maintain system window inset compatibility.
 * 8. Support Home dashboard shortcut integration.
 * 9. Configure modern edge-to-edge display.
 * <p>
 * Minimum SDK: API 24
 * Target SDK: API 35
 * Compile SDK: API 36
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

    // FT-03D - Firebase session and Firestore synchronization
    private static final String LOG_TAG = "TravelMateFirestore";
    private boolean redirectingToAuth = false;
    private boolean profileSyncInProgress = false;
    private String syncedUserId;
    private String dashboardUserId;


    // ==========================================
    // ACTIVITY INITIALISATION
    // ==========================================

    @Override
    protected void onCreate(
            @Nullable Bundle savedInstanceState
    ) {

        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            redirectToAuthentication();
            return;
        }
        dashboardUserId = user.getUid();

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

    // FT-03D - Check session and synchronize on foreground entry.
    @Override
    protected void onStart() {
        super.onStart();

        if (redirectingToAuth || isFinishing()) {
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !user.getUid().equals(dashboardUserId)) {
            redirectToAuthentication();
            return;
        }

        synchronizeUserProfile(user.getUid());
    }

    private void synchronizeUserProfile(@NonNull String uid) {
        if (profileSyncInProgress || uid.equals(syncedUserId)) {
            return;
        }

        profileSyncInProgress = true;

        FirestoreRepository.getInstance()
                .syncCurrentUserProfile()
                .addOnCompleteListener(task -> {
                    profileSyncInProgress = false;

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    FirebaseUser currentUser =
                            FirebaseAuth.getInstance().getCurrentUser();
                    if (currentUser == null || !uid.equals(currentUser.getUid())) {
                        return;
                    }

                    if (task.isSuccessful()) {
                        syncedUserId = uid;
                        Log.i(LOG_TAG, "User profile synchronized successfully.");
                    } else {
                        Log.w(LOG_TAG, "Profile synchronization failed.",
                                task.getException());
                        android.widget.Toast.makeText(
                                MainActivity.this,
                                "Profile sync failed. Reopen the app to retry.",
                                android.widget.Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void redirectToAuthentication() {
        if (redirectingToAuth || isFinishing()) {
            return;
        }
        redirectingToAuth = true;
        Intent intent = new Intent(this, AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void initialiseViews() {

        bottomNavigationView =
                findViewById(
                        R.id.bottomNavigationView
                );
    }


    // ==========================================
    // SYSTEM BAR CONFIGURATION
    // ==========================================

    /**
     * Configures edge-to-edge display using AndroidX.
     * <p>
     * Maintains the TravelMate Premium Navy and Gold
     * appearance with light system bar icons.
     * <p>
     * AndroidX manages system bar compatibility
     * according to the Android platform version.
     */
    private void configureSystemBars() {

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
    }


    // ==========================================
    // SYSTEM WINDOW INSETS
    // ==========================================

    /**
     * Applies system bar and display cutout insets
     * to the main activity root layout.
     * <p>
     * Preserves the original layout padding and
     * prevents duplicate bottom navigation padding.
     */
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
     * <p>
     * Supports the Home dashboard Profile button
     * and My Journey card integration.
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
