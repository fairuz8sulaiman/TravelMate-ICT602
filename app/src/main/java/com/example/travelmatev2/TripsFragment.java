package com.example.travelmatev2;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;

/**
 * TravelMate - Trips Fragment
 * ICT602 Group Project
 * JAVON GROUP
 *
 * STEP 2G.10
 * My Trips Interaction Controller
 *
 * Responsibilities:
 * 1. Display the Trips Fragment layout.
 * 2. Initialise trip statistics.
 * 3. Manage the upcoming trips empty state.
 * 4. Handle Create Trip button interaction.
 * 5. Display Material information dialog.
 * 6. Support accessibility compatibility.
 * 7. Prepare for future Firebase integration.
 *
 * Actual trip storage and database operations
 * will be implemented in future development phases.
 */
public class TripsFragment extends Fragment {

    // ==========================================
    // INITIAL TRIP STATISTICS
    // ==========================================

    private static final int INITIAL_TOTAL_TRIPS = 0;

    private static final int INITIAL_UPCOMING_TRIPS = 0;


    // ==========================================
    // VIEW REFERENCES
    // ==========================================

    private TextView txtTotalTrips;

    private TextView txtUpcomingTrips;

    private View cardTripsEmptyState;

    private View tripsListContainer;

    private MaterialButton btnCreateTrip;

    private AlertDialog activeDialog;


    // ==========================================
    // FRAGMENT CONSTRUCTOR
    // ==========================================

    public TripsFragment() {
        super(R.layout.fragment_trips);
    }


    // ==========================================
    // FRAGMENT VIEW INITIALISATION
    // ==========================================

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {

        super.onViewCreated(view, savedInstanceState);

        initialiseViews(view);

        configureAccessibility(view);

        initialiseTripStatistics();

        configureClickListeners();
    }


    // ==========================================
    // INITIALISE VIEW REFERENCES
    // ==========================================

    private void initialiseViews(
            @NonNull View rootView
    ) {

        txtTotalTrips =
                rootView.findViewById(
                        R.id.txtTotalTrips
                );

        txtUpcomingTrips =
                rootView.findViewById(
                        R.id.txtUpcomingTrips
                );

        cardTripsEmptyState =
                rootView.findViewById(
                        R.id.cardTripsEmptyState
                );

        tripsListContainer =
                rootView.findViewById(
                        R.id.tripsListContainer
                );

        btnCreateTrip =
                rootView.findViewById(
                        R.id.btnCreateTrip
                );
    }


    // ==========================================
    // ACCESSIBILITY CONFIGURATION
    // ==========================================

    private void configureAccessibility(
            @NonNull View rootView
    ) {

        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(
                        R.id.txtTripsTitle
                ),
                true
        );

        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(
                        R.id.txtUpcomingTripsTitle
                ),
                true
        );

        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(
                        R.id.txtTripsEmptyTitle
                ),
                true
        );

        ViewCompat.setAccessibilityLiveRegion(
                txtTotalTrips,
                ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        ViewCompat.setAccessibilityLiveRegion(
                txtUpcomingTrips,
                ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE
        );
    }


    // ==========================================
    // INITIAL TRIP STATISTICS
    // ==========================================

    private void initialiseTripStatistics() {

        updateTripStatistics(
                INITIAL_TOTAL_TRIPS,
                INITIAL_UPCOMING_TRIPS
        );

        updateUpcomingTripsState(false);
    }


    // ==========================================
    // UPDATE TRIP STATISTICS
    // ==========================================

    private void updateTripStatistics(
            int totalTrips,
            int upcomingTrips
    ) {

        if (txtTotalTrips == null
                || txtUpcomingTrips == null) {
            return;
        }

        // Prevent invalid negative values.

        int safeTotalTrips =
                Math.max(0, totalTrips);

        int safeUpcomingTrips =
                Math.max(
                        0,
                        Math.min(
                                upcomingTrips,
                                safeTotalTrips
                        )
                );

        // Format numbers according to device locale.

        NumberFormat numberFormat =
                NumberFormat.getIntegerInstance();

        txtTotalTrips.setText(
                numberFormat.format(
                        safeTotalTrips
                )
        );

        txtUpcomingTrips.setText(
                numberFormat.format(
                        safeUpcomingTrips
                )
        );
    }


    // ==========================================
    // UPCOMING TRIPS EMPTY STATE
    // ==========================================

    private void updateUpcomingTripsState(
            boolean hasUpcomingTrips
    ) {

        if (cardTripsEmptyState == null
                || tripsListContainer == null) {
            return;
        }

        if (hasUpcomingTrips) {

            // Display populated trip list.
            // Future Firebase integration.

            cardTripsEmptyState.setVisibility(
                    View.GONE
            );

            tripsListContainer.setVisibility(
                    View.VISIBLE
            );

        } else {

            // Display empty state.

            cardTripsEmptyState.setVisibility(
                    View.VISIBLE
            );

            tripsListContainer.setVisibility(
                    View.GONE
            );
        }
    }


    // ==========================================
    // CLICK LISTENER CONFIGURATION
    // ==========================================

    private void configureClickListeners() {

        btnCreateTrip.setOnClickListener(
                view -> showCreateTripDialog()
        );
    }


    // ==========================================
    // CREATE TRIP INFORMATION DIALOG
    // ==========================================

    private void showCreateTripDialog() {

        // Ensure Fragment is attached.

        if (!isAdded() || getView() == null) {
            return;
        }


        // Prevent duplicate dialogs.

        if (activeDialog != null
                && activeDialog.isShowing()) {
            return;
        }


        // Reuse existing string resources.

        String developmentMessage =
                getString(
                        R.string.message_feature_development,
                        getString(R.string.trips_create)
                );


        // Create Material 3 information dialog.

        activeDialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle(
                                R.string.message_coming_soon
                        )
                        .setIcon(
                                R.drawable.ic_journey
                        )
                        .setMessage(
                                developmentMessage
                        )
                        .setPositiveButton(
                                R.string.button_ok,
                                (dialog, which) ->
                                        dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();


        // Clear dialog reference when dismissed.

        activeDialog.setOnDismissListener(
                dialog -> activeDialog = null
        );


        // Display dialog.

        activeDialog.show();


        // Apply TravelMate premium gold colour.

        activeDialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_gold
                )
        );
    }


    // ==========================================
    // FRAGMENT VIEW LIFECYCLE CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        // Safely dismiss active dialog.

        if (activeDialog != null) {

            activeDialog.setOnDismissListener(null);

            activeDialog.dismiss();

            activeDialog = null;
        }


        // Release view references.

        txtTotalTrips = null;

        txtUpcomingTrips = null;

        cardTripsEmptyState = null;

        tripsListContainer = null;

        btnCreateTrip = null;

        super.onDestroyView();
    }
}
