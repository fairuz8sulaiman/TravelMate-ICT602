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
    private View cardCurrencyConverter;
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

        cardCurrencyConverter =
                view.findViewById(R.id.cardCurrencyConverter);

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

        cardCurrencyConverter.setOnClickListener(
                view -> openCurrencyConverter()
        );

        cardMyJourney.setOnClickListener(
                view -> openMyJourney()
        );
    }

    private void setupAccessibility(@NonNull View view) {
        int[] headingIds = {
                R.id.txtDashboardTitle,
                R.id.txtLocationLabel,
                R.id.txtTravelEssentials,
                R.id.txtTravelUtilities,
                R.id.txtMyJourney
        };

        for (int id : headingIds) {
            View heading = view.findViewById(id);

            if (heading != null) {
                ViewCompat.setAccessibilityHeading(
                        heading,
                        true
                );
            }
        }

        View[] dashboardCards = {
                cardSmartNavigation,
                cardCameraTranslator,
                cardVoiceTranslator,
                cardQiblahFinder,
                cardCurrencyConverter,
                cardMyJourney
        };

        for (View card : dashboardCards) {
            if (card != null) {
                ViewCompat.setScreenReaderFocusable(
                        card,
                        true
                );
            }
        }

        txtCurrentLocation.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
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

    private void openProfile() {
        if (!canInteract()) {
            return;
        }

        if (getActivity() instanceof MainActivity) {
            MainActivity mainActivity =
                    (MainActivity) getActivity();

            mainActivity.navigateToTab(R.id.nav_profile);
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
        openFeatureActivity(
                VoiceTranslatorActivity.class
        );
    }

    private void openQiblahFinder() {
        openFeatureActivity(
                QiblahFinderActivity.class
        );
    }

    private void openCurrencyConverter() {
        openFeatureActivity(
                CurrencyConverterActivity.class
        );
    }

    private void openMyJourney() {
        if (!canInteract()) {
            return;
        }

        if (getActivity() instanceof MainActivity) {
            MainActivity mainActivity =
                    (MainActivity) getActivity();

            mainActivity.navigateToTab(R.id.nav_trips);
        }
    }

    private void openFeatureActivity(
            @NonNull Class<?> activityClass
    ) {
        if (!canInteract()) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                activityClass
        );

        startActivity(intent);
    }

    private void showComingSoonDialog(
            @StringRes int titleResId
    ) {
        if (!canInteract()) {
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
        if (!canInteract()) {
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
                                (dialog, which) -> dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();

        activeDialog.setOnDismissListener(
                dialog -> activeDialog = null
        );

        activeDialog.show();
    }

    private boolean canInteract() {
        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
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

    private void clearClickListeners() {
        View[] clickableViews = {
                btnDashboardProfile,
                btnRefreshLocation,
                cardSmartNavigation,
                cardCameraTranslator,
                cardVoiceTranslator,
                cardQiblahFinder,
                cardCurrencyConverter,
                cardMyJourney
        };

        for (View view : clickableViews) {
            if (view != null) {
                view.setOnClickListener(null);
            }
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
        cardCurrencyConverter = null;
        cardMyJourney = null;

        firebaseAuth = null;

        super.onDestroyView();
    }
}
