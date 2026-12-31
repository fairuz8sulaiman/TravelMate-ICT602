package com.example.travelmatev2;

import android.content.Intent;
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

public class HomeFragment extends Fragment {

    private FirebaseAuth firebaseAuth;

    private TextView txtDashboardWelcome;
    private TextView txtCurrentLocation;
    private TextView txtLocationDescription;

    private ImageButton btnDashboardProfile;
    private ImageButton btnRefreshLocation;

    private View cardSmartNavigation;
    private View cardCameraTranslator;
    private View cardVoiceTranslator;
    private View cardQiblahFinder;
    private View cardMyJourney;

    private AlertDialog activeDialog;

    public HomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        initialiseViews(view);
        setupDefaultDashboard();
        setupClickListeners();
        setupAccessibility(view);
        updatePersonalizedGreeting();
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePersonalizedGreeting();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);

        if (!hidden) {
            updatePersonalizedGreeting();
        }
    }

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

    private void updatePersonalizedGreeting() {
        if (txtDashboardWelcome == null || !isAdded()) {
            return;
        }

        if (firebaseAuth == null) {
            firebaseAuth = FirebaseAuth.getInstance();
        }

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        if (currentUser == null) {
            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );
            return;
        }

        String displayName = currentUser.getDisplayName();

        if (displayName == null
                || displayName.trim().isEmpty()) {

            txtDashboardWelcome.setText(
                    R.string.dashboard_welcome
            );
            return;
        }

        String greeting =
                "Welcome, " + displayName.trim() + "!";

        txtDashboardWelcome.setText(greeting);
    }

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
                cardSmartNavigation,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardCameraTranslator,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardVoiceTranslator,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardQiblahFinder,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardMyJourney,
                true
        );

        txtCurrentLocation.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );
    }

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

    private void openProfile() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity())
                    .navigateToTab(R.id.nav_profile);
        }
    }

    private void refreshCurrentLocation() {
        showComingSoonDialog(
                R.string.dashboard_location_refresh
        );
    }

    private void openSmartNavigation() {
        openFeatureActivity(
                SmartNavigationActivity.class
        );
    }

    private void openCameraTranslator() {
        openFeatureActivity(
                CameraTranslatorActivity.class
        );
    }

    private void openVoiceTranslator() {
        showFeatureDialog(
                R.string.feature_voice_title,
                R.string.feature_voice_detail
        );
    }

    private void openQiblahFinder() {
        openFeatureActivity(
                QiblahFinderActivity.class
        );
    }

    private void openMyJourney() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity())
                    .navigateToTab(R.id.nav_trips);
        }
    }

    private void openFeatureActivity(
            @NonNull Class<?> activityClass
    ) {
        if (!canShowDialog()) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                activityClass
        );

        startActivity(intent);
    }

    private void showFeatureDialog(
            @StringRes int titleResId,
            @StringRes int detailResId
    ) {
        if (!canShowDialog()) {
            return;
        }

        String featureTitle = getString(titleResId);
        String featureDetail = getString(detailResId);

        String developmentMessage = getString(
                R.string.message_feature_development,
                featureTitle
        );

        String message = featureDetail
                + "\n\n"
                + developmentMessage;

        showInformationDialog(featureTitle, message);
    }

    private void showComingSoonDialog(
            @StringRes int titleResId
    ) {
        if (!canShowDialog()) {
            return;
        }

        String title = getString(titleResId);

        String message = getString(
                R.string.message_feature_development,
                title
        );

        showInformationDialog(title, message);
    }

    private void showInformationDialog(
            @NonNull String title,
            @NonNull String message
    ) {
        if (!canShowDialog()) {
            return;
        }

        if (activeDialog != null
                && activeDialog.isShowing()) {
            return;
        }

        activeDialog =
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(title)
                        .setMessage(message)
                        .setPositiveButton(
                                R.string.button_ok,
                                (dialog, which) -> dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();

        activeDialog.setOnDismissListener(
                dialog -> activeDialog = null
        );

        activeDialog.show();
    }

    private boolean canShowDialog() {
        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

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
