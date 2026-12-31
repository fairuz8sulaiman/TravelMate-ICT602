package com.example.travelmatev2;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * TravelMate - Home Fragment
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-03F.1 - Personalized Dashboard Greeting
 *
 * Responsibilities:
 * 1. Display premium dashboard.
 * 2. Display authenticated user's name.
 * 3. Refresh greeting when returning to Home.
 * 4. Handle dashboard navigation.
 * 5. Manage feature information dialogs.
 * 6. Manage Fragment lifecycle safely.
 */
public class HomeFragment extends Fragment {

    // ==========================================
    // FIREBASE AUTHENTICATION
    // ==========================================

    private FirebaseAuth firebaseAuth;

    // ==========================================
    // DASHBOARD TEXT COMPONENTS
    // ==========================================

    private TextView txtDashboardWelcome;
    private TextView txtCurrentLocation;
    private TextView txtLocationDescription;

    // ==========================================
    // DASHBOARD BUTTONS
    // ==========================================

    private ImageButton btnDashboardProfile;
    private ImageButton btnRefreshLocation;

    // ==========================================
    // DASHBOARD FEATURE CARDS
    // ==========================================

    private View cardSmartNavigation;
    private View cardCameraTranslator;
    private View cardVoiceTranslator;
    private View cardQiblahFinder;
    private View cardMyJourney;

    // ==========================================
    // ACTIVE DIALOG
    // ==========================================

    private AlertDialog activeDialog;

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public HomeFragment() {
        // Required empty public constructor.
    }

    // ==========================================
    // CREATE FRAGMENT VIEW
    // ==========================================

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );
    }

    // ==========================================
    // INITIALISE FRAGMENT
    // ==========================================

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        initialiseViews(view);
        setupDefaultDashboard();
        setupClickListeners();
        setupAccessibility(view);

        updatePersonalizedGreeting();
    }

    // ==========================================
    // REFRESH DASHBOARD WHEN RESUMED
    // ==========================================

    @Override
    public void onResume() {

        super.onResume();

        updatePersonalizedGreeting();
    }

    // ==========================================
    // REFRESH WHEN HOME BECOMES VISIBLE
    // ==========================================

    @Override
    public void onHiddenChanged(boolean hidden) {

        super.onHiddenChanged(hidden);

        if (!hidden) {
            updatePersonalizedGreeting();
        }
    }

    // ==========================================
    // INITIALISE DASHBOARD COMPONENTS
    // ==========================================

    private void initialiseViews(@NonNull View view) {

        txtDashboardWelcome =
                view.findViewById(R.id.txtDashboardWelcome);

        txtCurrentLocation =
                view.findViewById(R.id.txtCurrentLocation);

        txtLocationDescription =
                view.findViewById(R.id.txtLocationDescription);

        btnDashboardProfile =
                view.findViewById(R.id.btnDashboardProfile);

        btnRefreshLocation =
                view.findViewById(R.id.btnRefreshLocation);

        cardSmartNavigation =
                view.findViewById(R.id.cardSmartNavigation);

        cardCameraTranslator =
                view.findViewById(R.id.cardCameraTranslator);

        cardVoiceTranslator =
                view.findViewById(R.id.cardVoiceTranslator);

        cardQiblahFinder =
                view.findViewById(R.id.cardQiblahFinder);

        cardMyJourney =
                view.findViewById(R.id.cardMyJourney);
    }

    // ==========================================
    // DEFAULT DASHBOARD INFORMATION
    // ==========================================

    private void setupDefaultDashboard() {

        txtDashboardWelcome.setText(
                R.string.dashboard_welcome
        );

        txtCurrentLocation.setText(
                R.string.dashboard_location_default
        );

        txtLocationDescription.setText(
                R.string.dashboard_location_description
        );
    }

    // ==========================================
    // PERSONALIZED DASHBOARD GREETING
    // ==========================================

    private void updatePersonalizedGreeting() {

        if (txtDashboardWelcome == null || !isAdded()) {
            return;
        }

        if (firebaseAuth == null) {
            firebaseAuth = FirebaseAuth.getInstance();
        }

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        // Display default greeting if no user is signed in.

        if (currentUser == null) {

            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );

            return;
        }

        String displayName =
                currentUser.getDisplayName();

        // Display default greeting if name is unavailable.

        if (displayName == null
                || displayName.trim().isEmpty()) {

            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );

            return;
        }

        // Display the authenticated user's full name.

        String greeting =
                "Welcome, " + displayName.trim() + "!";

        txtDashboardWelcome.setText(greeting);
    }

    // ==========================================
    // DASHBOARD ACCESSIBILITY
    // ==========================================

    private void setupAccessibility(@NonNull View view) {

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtDashboardTitle),
                true
        );

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtLocationLabel),
                true
        );

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtTravelEssentials),
                true
        );

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtMyJourney),
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardSmartNavigation, true
        );

        ViewCompat.setScreenReaderFocusable(
                cardCameraTranslator, true
        );

        ViewCompat.setScreenReaderFocusable(
                cardVoiceTranslator, true
        );

        ViewCompat.setScreenReaderFocusable(
                cardQiblahFinder, true
        );

        ViewCompat.setScreenReaderFocusable(
                cardMyJourney, true
        );

        txtCurrentLocation.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );
    }

    // ==========================================
    // DASHBOARD CLICK LISTENERS
    // ==========================================

    private void setupClickListeners() {

        btnDashboardProfile.setOnClickListener(
                view -> openProfile()
        );

        btnRefreshLocation.setOnClickListener(
                view -> refreshCurrentLocation()
        );

        cardSmartNavigation.setOnClickListener(
                view -> openSmartNavigation()
        );

        cardCameraTranslator.setOnClickListener(
                view -> openCameraTranslator()
        );

        cardVoiceTranslator.setOnClickListener(
                view -> openVoiceTranslator()
        );

        cardQiblahFinder.setOnClickListener(
                view -> openQiblahFinder()
        );

        cardMyJourney.setOnClickListener(
                view -> openMyJourney()
        );
    }

    // ==========================================
    // PROFILE BUTTON
    // ==========================================

    private void openProfile() {

        if (getActivity() instanceof MainActivity) {

            ((MainActivity) getActivity())
                    .navigateToTab(R.id.nav_profile);
        }
    }

    // ==========================================
    // CURRENT LOCATION REFRESH
    // ==========================================

    private void refreshCurrentLocation() {

        // Future implementation:
        // Request location permission.
        // Check GPS and location services.
        // Retrieve current coordinates.
        // Convert coordinates to readable address.

        showComingSoonDialog(
                R.string.dashboard_location_refresh
        );
    }

    // ==========================================
    // CORE FEATURE 1 - SMART NAVIGATION
    // ==========================================

    private void openSmartNavigation() {

        // Future implementation:
        // Open NavigationActivity.
        // GPS and location services.
        // Maps and nearby places.

        showFeatureDialog(
                R.string.feature_navigation_title,
                R.string.feature_navigation_detail
        );
    }

    // ==========================================
    // CORE FEATURE 2 - CAMERA TRANSLATOR
    // ==========================================

    private void openCameraTranslator() {

        // Future implementation:
        // Open CameraTranslatorActivity.
        // Camera permission.
        // Optical Character Recognition.
        // Text translation.

        showFeatureDialog(
                R.string.feature_camera_title,
                R.string.feature_camera_detail
        );
    }

    // ==========================================
    // CORE FEATURE 3 - VOICE TRANSLATOR
    // ==========================================

    private void openVoiceTranslator() {

        // Future implementation:
        // Open VoiceTranslatorActivity.
        // Microphone permission.
        // Speech recognition.
        // Language translation.
        // Text-to-speech output.

        showFeatureDialog(
                R.string.feature_voice_title,
                R.string.feature_voice_detail
        );
    }

    // ==========================================
    // CORE FEATURE 4 - QIBLAH FINDER
    // ==========================================

    private void openQiblahFinder() {

        // Future implementation:
        // Open QiblahFinderActivity.
        // GPS coordinates.
        // Magnetometer and accelerometer.
        // Qiblah bearing calculation.

        showFeatureDialog(
                R.string.feature_qiblah_title,
                R.string.feature_qiblah_detail
        );
    }

    // ==========================================
    // MY JOURNEY
    // ==========================================

    private void openMyJourney() {

        if (getActivity() instanceof MainActivity) {

            ((MainActivity) getActivity())
                    .navigateToTab(R.id.nav_trips);
        }
    }

    // ==========================================
    // FEATURE INFORMATION DIALOG
    // ==========================================

    private void showFeatureDialog(
            @StringRes int titleResId,
            @StringRes int detailResId) {

        if (!canShowDialog()) {
            return;
        }

        String featureTitle =
                getString(titleResId);

        String featureDetail =
                getString(detailResId);

        String developmentMessage =
                getString(
                        R.string.message_feature_development,
                        featureTitle
                );

        String message =
                featureDetail
                        + "\n\n"
                        + developmentMessage;

        showInformationDialog(
                featureTitle,
                message
        );
    }

    // ==========================================
    // COMING SOON DIALOG
    // ==========================================

    private void showComingSoonDialog(
            @StringRes int titleResId) {

        if (!canShowDialog()) {
            return;
        }

        String featureTitle =
                getString(titleResId);

        String message =
                getString(
                        R.string.message_feature_development,
                        featureTitle
                );

        showInformationDialog(
                featureTitle,
                message
        );
    }

    // ==========================================
    // REUSABLE INFORMATION DIALOG
    // ==========================================

    private void showInformationDialog(
            @NonNull String title,
            @NonNull String message) {

        if (!canShowDialog()) {
            return;
        }

        if (activeDialog != null
                && activeDialog.isShowing()) {

            return;
        }

        activeDialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle(title)
                        .setMessage(message)
                        .setPositiveButton(
                                R.string.button_ok,
                                (dialog, which) ->
                                        dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();

        activeDialog.setOnDismissListener(
                dialog -> activeDialog = null
        );

        activeDialog.show();
    }

    // ==========================================
    // CHECK FRAGMENT AND ACTIVITY STATE
    // ==========================================

    private boolean canShowDialog() {

        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

    // ==========================================
    // REMOVE CLICK LISTENERS
    // ==========================================

    private void clearClickListeners() {

        if (btnDashboardProfile != null) {
            btnDashboardProfile.setOnClickListener(null);
        }

        if (btnRefreshLocation != null) {
            btnRefreshLocation.setOnClickListener(null);
        }

        if (cardSmartNavigation != null) {
            cardSmartNavigation.setOnClickListener(null);
        }

        if (cardCameraTranslator != null) {
            cardCameraTranslator.setOnClickListener(null);
        }

        if (cardVoiceTranslator != null) {
            cardVoiceTranslator.setOnClickListener(null);
        }

        if (cardQiblahFinder != null) {
            cardQiblahFinder.setOnClickListener(null);
        }

        if (cardMyJourney != null) {
            cardMyJourney.setOnClickListener(null);
        }
    }

    // ==========================================
    // FRAGMENT VIEW LIFECYCLE CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        if (activeDialog != null) {

            activeDialog.setOnDismissListener(null);
            activeDialog.dismiss();
            activeDialog = null;
        }

        clearClickListeners();

        txtDashboardWelcome = null;
        txtCurrentLocation = null;
        txtLocationDescription = null;

        btnDashboardProfile = null;
        btnRefreshLocation = null;

        cardSmartNavigation = null;
        cardCameraTranslator = null;
        cardVoiceTranslator = null;
        cardQiblahFinder = null;
        cardMyJourney = null;

        firebaseAuth = null;

        super.onDestroyView();
    }
}
