package com.example.travelmatev2;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private FirebaseAuth firebaseAuth;

    private TextView txtProfileName;
    private TextView txtProfileStatus;
    private TextView txtProfileEmail;
    private TextView txtProfileDescription;

    private View profileGuestActions;
    private View profileAuthenticatedActions;

    private MaterialButton btnProfileLogin;
    private MaterialButton btnProfileRegister;
    private MaterialButton btnProfileLogout;

    private View rowEditProfile;
    private View rowAccountSettings;

    private View cardProfileTravelSummary;
    private TextView txtProfileTotalTrips;
    private TextView txtProfileUpcomingTrips;
    private TextView txtProfileOngoingTrips;
    private TextView txtProfileCompletedTrips;
    private TextView txtProfileTripsSyncStatus;
    private MaterialButton btnProfileMyJourney;

    private TripRepository tripRepository;
    private ListenerRegistration tripRegistration;
    private FirebaseAuth.AuthStateListener authStateListener;
    private String summaryUid;
    private long summaryGeneration;
    private boolean summaryActive;
    private List<Trip> latestTrips;
    private final Handler summaryHandler = new Handler(Looper.getMainLooper());
    private final Runnable summaryClock = new Runnable() {
        @Override
        public void run() {
            if (!summaryActive || !isViewAvailable()) {
                return;
            }
            if (latestTrips != null && isCurrentUid(summaryUid)) {
                renderTripCounts(latestTrips);
            }
            summaryHandler.postDelayed(this, 60_000L);
        }
    };

    private AlertDialog activeDialog;
    private String dialogUid;

    private boolean isUpdatingProfile = false;

    public ProfileFragment() {

        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {

        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();
        tripRepository = TripRepository.getInstance();

        initialiseViews(view);

        configureAccessibility(view);

        configureClickListeners();

        refreshUserProfile();
    }

    @Override
    public void onResume() {

        super.onResume();

        if (!isViewAvailable()) {
            return;
        }

        summaryActive = true;
        discardStaleDialog();
        refreshUserProfile();
        reconcileTripSummary();

        authStateListener = auth -> {
            if (!summaryActive || !isViewAvailable()) {
                return;
            }
            discardStaleDialog();
            refreshUserProfile();
            reconcileTripSummary();
        };
        firebaseAuth.addAuthStateListener(authStateListener);

        summaryHandler.removeCallbacks(summaryClock);
        summaryHandler.postDelayed(summaryClock, 60_000L);
    }

    @Override
    public void onPause() {
        stopSummaryObservation();
        super.onPause();
    }

    private void initialiseViews(@NonNull View view) {

        txtProfileName =
                view.findViewById(R.id.txtProfileName);

        txtProfileStatus =
                view.findViewById(R.id.txtProfileStatus);

        txtProfileEmail =
                view.findViewById(R.id.txtProfileEmail);

        txtProfileDescription =
                view.findViewById(R.id.txtProfileDescription);

        profileGuestActions =
                view.findViewById(R.id.profileGuestActions);

        profileAuthenticatedActions =
                view.findViewById(R.id.profileAuthenticatedActions);

        btnProfileLogin =
                view.findViewById(R.id.btnProfileLogin);

        btnProfileRegister =
                view.findViewById(R.id.btnProfileRegister);

        btnProfileLogout =
                view.findViewById(R.id.btnProfileLogout);

        rowEditProfile =
                view.findViewById(R.id.rowEditProfile);

        rowAccountSettings =
                view.findViewById(R.id.rowAccountSettings);

        cardProfileTravelSummary = view.findViewById(R.id.cardProfileTravelSummary);
        txtProfileTotalTrips = view.findViewById(R.id.txtProfileTotalTrips);
        txtProfileUpcomingTrips = view.findViewById(R.id.txtProfileUpcomingTrips);
        txtProfileOngoingTrips = view.findViewById(R.id.txtProfileOngoingTrips);
        txtProfileCompletedTrips = view.findViewById(R.id.txtProfileCompletedTrips);
        txtProfileTripsSyncStatus = view.findViewById(R.id.txtProfileTripsSyncStatus);
        btnProfileMyJourney = view.findViewById(R.id.btnProfileMyJourney);
        clearTripCounts();
    }

    private void configureAccessibility(
            @NonNull View view
    ) {

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtProfileTitle),
                true
        );

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtAccountSettingsTitle),
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rowEditProfile,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rowAccountSettings,
                true
        );

        txtProfileStatus.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtProfileTravelSummaryTitle), true);
        ViewCompat.setAccessibilityLiveRegion(
                txtProfileTripsSyncStatus, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    private void refreshUserProfile() {

        if (!isViewAvailable()) {
            return;
        }

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        if (currentUser == null) {

            displayGuestProfile();

        } else {

            displayAuthenticatedProfile(currentUser);
        }
    }

    private void displayGuestProfile() {

        txtProfileName.setText(
                R.string.profile_guest
        );

        txtProfileStatus.setText(
                R.string.profile_status_signed_out
        );

        txtProfileStatus.setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_gold
                )
        );

        txtProfileEmail.setText("");

        txtProfileEmail.setVisibility(View.GONE);

        txtProfileDescription.setText(
                R.string.profile_guest_trips_description
        );

        txtProfileDescription.setVisibility(
                View.VISIBLE
        );

        profileGuestActions.setVisibility(
                View.VISIBLE
        );

        profileAuthenticatedActions.setVisibility(
                View.GONE
        );
    }

    private void displayAuthenticatedProfile(
            @NonNull FirebaseUser user
    ) {

        String name = user.getDisplayName();

        String email = user.getEmail();

        if (TextUtils.isEmpty(name)
                || name.trim().isEmpty()) {

            name = getString(
                    R.string.profile_default_name
            );
        }

        txtProfileName.setText(name);

        txtProfileStatus.setText(
                R.string.profile_status_signed_in
        );

        txtProfileStatus.setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_success
                )
        );

        if (TextUtils.isEmpty(email)) {

            txtProfileEmail.setText("");

            txtProfileEmail.setVisibility(View.GONE);

        } else {

            txtProfileEmail.setText(email);

            txtProfileEmail.setVisibility(View.VISIBLE);
        }

        txtProfileDescription.setVisibility(
                View.GONE
        );

        profileGuestActions.setVisibility(
                View.GONE
        );

        profileAuthenticatedActions.setVisibility(
                View.VISIBLE
        );
    }

    private void configureClickListeners() {

        btnProfileLogin.setOnClickListener(
                view -> openAuthentication(false)
        );

        btnProfileRegister.setOnClickListener(
                view -> openAuthentication(true)
        );

        btnProfileLogout.setOnClickListener(
                view -> showLogoutConfirmation()
        );

        rowEditProfile.setOnClickListener(
                view -> showEditProfileDialog()
        );

        rowAccountSettings.setOnClickListener(
                view -> showAccountSettingsDialog()
        );
        btnProfileMyJourney.setOnClickListener(view -> openMyJourney());
    }

    private boolean isCurrentUid(@Nullable String uid) {
        if (uid == null || firebaseAuth == null) {
            return false;
        }
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && uid.equals(user.getUid());
    }

    private void reconcileTripSummary() {
        if (!summaryActive || !isViewAvailable()) {
            return;
        }

        String uid = tripRepository.getCurrentUserId();
        if (uid == null) {
            detachTripListener();
            hideTripSummary();
            return;
        }

        if (uid.equals(summaryUid)) {
            return;
        }

        detachTripListener();
        summaryUid = uid;
        final long generation = summaryGeneration;

        clearTripCounts();
        cardProfileTravelSummary.setVisibility(View.VISIBLE);
        btnProfileMyJourney.setEnabled(true);
        setSummaryStatus("Loading your travel summary...", R.color.dashboard_text_secondary);

        try {
            ListenerRegistration registration =
                    tripRepository.observeTrips(new TripRepository.TripsListener() {
                        @Override
                        public void onTripsChanged(@NonNull List<Trip> trips,
                                                   boolean fromCache,
                                                   boolean hasPendingWrites) {
                            if (!canRenderSummary(uid, generation)) {
                                return;
                            }
                            showTripSnapshot(trips, fromCache, hasPendingWrites);
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            if (!canRenderSummary(uid, generation)) {
                                return;
                            }
                            showSummaryError(message);
                        }
                    });

            if (canRenderSummary(uid, generation)) {
                tripRegistration = registration;
            } else {
                registration.remove();
            }
        } catch (RuntimeException exception) {
            if (canRenderSummary(uid, generation)) {
                showSummaryError("Unable to load your trips.");
            }
        }
    }

    private boolean canRenderSummary(@NonNull String uid, long generation) {
        return summaryActive
                && isViewAvailable()
                && cardProfileTravelSummary != null
                && generation == summaryGeneration
                && uid.equals(summaryUid)
                && isCurrentUid(uid);
    }

    private void showTripSnapshot(@NonNull List<Trip> trips,
                                  boolean fromCache,
                                  boolean hasPendingWrites) {
        if (fromCache && trips.isEmpty() && !hasPendingWrites) {
            latestTrips = null;
            clearTripCounts();
            setSummaryStatus("No cached trips available. Waiting for server...",
                    R.color.dashboard_text_secondary);
            return;
        }

        latestTrips = new ArrayList<>(trips);
        renderTripCounts(latestTrips);

        if (hasPendingWrites) {
            setSummaryStatus("Local changes pending synchronization.",
                    R.color.dashboard_warning);
        } else if (fromCache) {
            setSummaryStatus("Showing cached trips. Data may not be up to date.",
                    R.color.dashboard_warning);
        } else {
            setSummaryStatus(trips.isEmpty()
                            ? "No trips yet. Start your next journey!"
                            : "Travel summary synchronized.",
                    R.color.dashboard_success);
        }
    }

    private void renderTripCounts(@NonNull List<Trip> trips) {
        String today = TripRepository.getTodayDate();
        int total = 0;
        int upcoming = 0;
        int ongoing = 0;
        int completed = 0;

        for (Trip trip : trips) {
            if (trip == null) {
                continue;
            }
            total++;

            String departure = trip.getDepartureDate();
            String end = trip.getReturnDate();
            if (!TripRepository.isValidDate(departure)
                    || !TripRepository.isValidDate(end)
                    || departure.compareTo(end) > 0) {
                continue;
            }

            if (today.compareTo(departure) < 0) {
                upcoming++;
            } else if (today.compareTo(end) > 0) {
                completed++;
            } else {
                ongoing++;
            }
        }

        setTripCount(txtProfileTotalTrips, "Total trips", total);
        setTripCount(txtProfileUpcomingTrips, "Upcoming trips", upcoming);
        setTripCount(txtProfileOngoingTrips, "Ongoing trips", ongoing);
        setTripCount(txtProfileCompletedTrips, "Completed trips", completed);
    }

    private void setTripCount(@NonNull TextView view, String label, int count) {
        String value = String.valueOf(count);
        if (!TextUtils.equals(view.getText(), value)) {
            view.setText(value);
        }
        view.setContentDescription(label + ": " + value);
    }

    private void clearTripCounts() {
        setUnavailableCount(txtProfileTotalTrips, "Total trips");
        setUnavailableCount(txtProfileUpcomingTrips, "Upcoming trips");
        setUnavailableCount(txtProfileOngoingTrips, "Ongoing trips");
        setUnavailableCount(txtProfileCompletedTrips, "Completed trips");
    }

    private void setUnavailableCount(@Nullable TextView view, String label) {
        if (view != null) {
            view.setText("—");
            view.setContentDescription(label + ": unavailable");
        }
    }

    private void setSummaryStatus(@NonNull String message, int colorRes) {
        if (txtProfileTripsSyncStatus == null || !isAdded()) {
            return;
        }
        txtProfileTripsSyncStatus.setText(message);
        txtProfileTripsSyncStatus.setTextColor(
                ContextCompat.getColor(requireContext(), colorRes));
    }

    private void showSummaryError(@NonNull String message) {
        latestTrips = null;
        clearTripCounts();
        setSummaryStatus(message + " Open My Journey to retry.",
                R.color.dashboard_error);
    }

    private void detachTripListener() {
        summaryGeneration++;
        summaryUid = null;
        latestTrips = null;
        if (tripRegistration != null) {
            tripRegistration.remove();
            tripRegistration = null;
        }
    }

    private void hideTripSummary() {
        clearTripCounts();
        if (cardProfileTravelSummary != null) {
            cardProfileTravelSummary.setVisibility(View.GONE);
        }
        if (btnProfileMyJourney != null) {
            btnProfileMyJourney.setEnabled(false);
        }
        if (txtProfileTripsSyncStatus != null) {
            txtProfileTripsSyncStatus.setText("");
        }
    }

    private void stopSummaryObservation() {
        summaryActive = false;
        summaryHandler.removeCallbacks(summaryClock);
        if (firebaseAuth != null && authStateListener != null) {
            firebaseAuth.removeAuthStateListener(authStateListener);
            authStateListener = null;
        }
        detachTripListener();
        hideTripSummary();
    }

    private void openMyJourney() {
        if (!isViewAvailable() || !summaryActive) {
            return;
        }
        if (!isCurrentUid(summaryUid)) {
            reconcileTripSummary();
            return;
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToTab(R.id.nav_trips);
        }
    }

    private void showEditProfileDialog() {

        if (!isViewAvailable()
                || isDialogShowing()
                || isUpdatingProfile) {

            return;
        }

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {

            openAuthentication(false);

            return;
        }

        LinearLayout container =
                new LinearLayout(requireContext());

        container.setOrientation(
                LinearLayout.VERTICAL
        );

        int padding = dpToPx(24);

        container.setPadding(
                padding,
                dpToPx(12),
                padding,
                dpToPx(8)
        );

        TextInputLayout inputLayout =
                new TextInputLayout(requireContext());

        inputLayout.setHint("Full name");

        inputLayout.setBoxBackgroundMode(
                TextInputLayout.BOX_BACKGROUND_OUTLINE
        );

        TextInputEditText editName =
                new TextInputEditText(inputLayout.getContext());

        editName.setSingleLine(true);

        editName.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        editName.setText(user.getDisplayName());

        inputLayout.addView(
                editName,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        container.addView(inputLayout);

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle("Edit Profile")
                        .setIcon(R.drawable.ic_profile)
                        .setView(container)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Save", null)
                        .create();

        displayDialog(dialog);

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(view -> {

            if (isUpdatingProfile) {
                return;
            }

            String name =
                    editName.getText() == null
                            ? ""
                            : editName.getText()
                            .toString().trim();

            if (name.isEmpty()) {

                inputLayout.setError(
                        "Please enter your full name."
                );

                return;
            }

            if (name.length() > 100) {

                inputLayout.setError(
                        "Name must not exceed 100 characters."
                );

                return;
            }

            inputLayout.setError(null);

            updateDisplayName(
                    user,
                    name,
                    dialog,
                    editName
            );
        });
    }

    private void updateDisplayName(
            FirebaseUser user,
            String name,
            AlertDialog dialog,
            TextInputEditText editName
    ) {

        if (!isCurrentUid(user.getUid()) || activeDialog != dialog) {
            return;
        }

        isUpdatingProfile = true;

        dialog.setCancelable(false);

        editName.setEnabled(false);

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setEnabled(false);

        dialog.getButton(
                AlertDialog.BUTTON_NEGATIVE
        ).setEnabled(false);

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setText("Saving...");

        UserProfileChangeRequest request =
                new UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build();

        user.updateProfile(request)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        finishProfileUpdate(dialog, editName, false,
                                "Unable to update profile. Please try again.");
                        return;
                    }

                    FirebaseUser current = firebaseAuth.getCurrentUser();
                    if (current == null || !user.getUid().equals(current.getUid())) {
                        finishProfileUpdate(dialog, editName, false,
                                "Session changed. Please sign in again.");
                        return;
                    }

                    FirestoreRepository.getInstance()
                            .syncCurrentUserProfile()
                            .addOnCompleteListener(syncTask -> {
                                if (syncTask.isSuccessful()) {
                                    android.util.Log.i("TravelMateFirestore",
                                            "Profile update synchronized successfully.");
                                    finishProfileUpdate(dialog, editName, true,
                                            "Profile updated and synchronized successfully.");
                                } else {
                                    android.util.Log.w("TravelMateFirestore",
                                            "Profile update synchronization failed.",
                                            syncTask.getException());
                                    finishProfileUpdate(dialog, editName, false,
                                            "Name saved to your account, but database sync failed. Please tap Save to retry.");
                                }
                            });
                });
    }

    private void finishProfileUpdate(AlertDialog dialog,
                                     TextInputEditText editName,
                                     boolean success,
                                     String message) {
        if (!isViewAvailable() || activeDialog != dialog) {
            return;
        }
        if (!isCurrentUid(dialogUid)) {
            discardStaleDialog();
            return;
        }
        isUpdatingProfile = false;
        refreshUserProfile();
        if (activeDialog == dialog && dialog.isShowing()) {
            if (success) {
                dialog.dismiss();
            } else {
                dialog.setCancelable(true);
                editName.setEnabled(true);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText("Save");
            }
        }
        showToast(message);
    }

    private void showAccountSettingsDialog() {

        if (!isViewAvailable()
                || isDialogShowing()) {

            return;
        }

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {

            openAuthentication(false);

            return;
        }

        String email = user.getEmail();

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle("Account Settings")
                        .setIcon(R.drawable.ic_tools)
                        .setMessage(
                                "Email address:\n"
                                        + (email == null
                                        ? "Unavailable"
                                        : email)
                                        + "\n\n"
                                        + "Account provider: Firebase Authentication"
                                        + "\n\n"
                                        + "Email verified: "
                                        + (user.isEmailVerified()
                                        ? "Yes"
                                        : "No")
                                        + "\n\n"
                                        + "You can request a password reset link "
                                        + "to change your password."
                        )
                        .setNegativeButton("Close", null)
                        .setPositiveButton(
                                "Reset Password",
                                (d, which) ->
                                        sendPasswordReset(email)
                        )
                        .create();

        displayDialog(dialog);
    }

    private void sendPasswordReset(
            @Nullable String email
    ) {

        if (!isViewAvailable()) {
            return;
        }

        if (TextUtils.isEmpty(email)) {

            showToast("Email address is unavailable.");

            return;
        }

        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null || !email.equals(user.getEmail())) {
            return;
        }
        String uid = user.getUid();
        View originalView = getView();
        rowAccountSettings.setEnabled(false);

        showToast("Sending password reset email...");

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (!isViewAvailable() || getView() != originalView) {
                        return;
                    }

                    rowAccountSettings.setEnabled(true);
                    if (!isCurrentUid(uid)) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        showToast(
                                "Password reset email sent. "
                                        + "Check your inbox and spam folder."
                        );

                    } else {

                        showToast(
                                "Unable to send reset email. "
                                        + "Please check your connection."
                        );
                    }
                });
    }

    private void showLogoutConfirmation() {

        if (!isViewAvailable()
                || isDialogShowing()) {

            return;
        }

        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            openAuthentication(false);
            return;
        }
        String uid = user.getUid();

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle("Log Out")
                        .setIcon(R.drawable.ic_profile)
                        .setMessage(
                                "Are you sure you want to log out "
                                        + "of your TravelMate account?"
                        )
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton(
                                "Log Out",
                                (d, which) -> {
                                    if (isCurrentUid(uid)) {
                                        logoutUser();
                                    }
                                }
                        )
                        .create();

        displayDialog(dialog);

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_error
                )
        );
    }

    private void logoutUser() {

        if (!isViewAvailable()) {
            return;
        }

        stopSummaryObservation();
        firebaseAuth.signOut();

        showToast("Logged out successfully.");

        openAuthentication(false);
    }

    private void openAuthentication(
            boolean registerMode
    ) {

        if (!isViewAvailable()) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                AuthActivity.class
        );

        intent.putExtra(
                AuthActivity.EXTRA_REGISTER_MODE,
                registerMode
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        requireActivity().finish();
    }

    private void discardStaleDialog() {
        if (activeDialog != null && !isCurrentUid(dialogUid)) {
            activeDialog.dismiss();
            isUpdatingProfile = false;
        }
    }

    private void displayDialog(
            @NonNull AlertDialog dialog
    ) {

        activeDialog = dialog;
        FirebaseUser user = firebaseAuth.getCurrentUser();
        dialogUid = user == null ? null : user.getUid();

        dialog.setOnDismissListener(d -> {

            if (activeDialog == dialog) {

                activeDialog = null;
                dialogUid = null;
            }
        });

        dialog.show();

        if (dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ) != null) {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setTextColor(
                    ContextCompat.getColor(
                            requireContext(),
                            R.color.dashboard_gold
                    )
            );
        }
    }

    private boolean isDialogShowing() {

        return activeDialog != null
                && activeDialog.isShowing();
    }

    private boolean isViewAvailable() {

        return isAdded()
                && getView() != null
                && txtProfileName != null;
    }

    private int dpToPx(int dp) {

        return Math.round(
                dp * getResources()
                        .getDisplayMetrics().density
        );
    }

    private void showToast(String message) {

        if (isAdded()) {

            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    public void onDestroyView() {
        stopSummaryObservation();

        if (btnProfileMyJourney != null) {
            btnProfileMyJourney.setOnClickListener(null);
        }

        if (activeDialog != null) {

            activeDialog.setOnDismissListener(null);

            activeDialog.dismiss();

            activeDialog = null;
        }

        txtProfileName = null;
        txtProfileStatus = null;
        txtProfileEmail = null;
        txtProfileDescription = null;

        profileGuestActions = null;
        profileAuthenticatedActions = null;

        btnProfileLogin = null;
        btnProfileRegister = null;
        btnProfileLogout = null;

        rowEditProfile = null;
        rowAccountSettings = null;

        cardProfileTravelSummary = null;
        txtProfileTotalTrips = null;
        txtProfileUpcomingTrips = null;
        txtProfileOngoingTrips = null;
        txtProfileCompletedTrips = null;
        txtProfileTripsSyncStatus = null;
        btnProfileMyJourney = null;
        tripRepository = null;
        dialogUid = null;
        isUpdatingProfile = false;

        super.onDestroyView();
    }
}
