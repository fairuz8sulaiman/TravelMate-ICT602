package com.example.travelmatev2;

import android.content.Intent;
import android.os.Bundle;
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

/**
 * TravelMate - Firebase User Profile
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-03E - Firestore profile synchronization
 *
 * Features:
 * - Firebase user profile
 * - Authentication status
 * - Edit display name
 * - Password reset
 * - Secure logout navigation
 */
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

    private AlertDialog activeDialog;

    private boolean isUpdatingProfile = false;

    public ProfileFragment() {

        super(R.layout.fragment_profile);
    }

    // ==========================================
    // FRAGMENT INITIALIZATION
    // ==========================================

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {

        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        initialiseViews(view);

        configureAccessibility(view);

        configureClickListeners();

        refreshUserProfile();
    }

    @Override
    public void onResume() {

        super.onResume();

        if (firebaseAuth != null && getView() != null) {

            refreshUserProfile();
        }
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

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
    }

    // ==========================================
    // ACCESSIBILITY
    // ==========================================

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
    }

    // ==========================================
    // FIREBASE USER PROFILE
    // ==========================================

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

    // ==========================================
    // CLICK LISTENERS
    // ==========================================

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
    }

    // ==========================================
    // EDIT PROFILE
    // ==========================================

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

                    // Synchronize Auth identity to Firestore, creating the
                    // document if necessary and preserving createdAt.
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
        isUpdatingProfile = false;
        if (!isViewAvailable()) {
            return;
        }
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

    // ==========================================
    // ACCOUNT SETTINGS
    // ==========================================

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

        rowAccountSettings.setEnabled(false);

        showToast("Sending password reset email...");

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (!isViewAvailable()) {
                        return;
                    }

                    rowAccountSettings.setEnabled(true);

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

    // ==========================================
    // LOGOUT CONFIRMATION
    // ==========================================

    private void showLogoutConfirmation() {

        if (!isViewAvailable()
                || isDialogShowing()) {

            return;
        }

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
                                (d, which) -> logoutUser()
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

        firebaseAuth.signOut();

        showToast("Logged out successfully.");

        openAuthentication(false);
    }

    // ==========================================
    // AUTHENTICATION NAVIGATION
    // ==========================================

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

    // ==========================================
    // DIALOG MANAGEMENT
    // ==========================================

    private void displayDialog(
            @NonNull AlertDialog dialog
    ) {

        activeDialog = dialog;

        dialog.setOnDismissListener(d -> {

            if (activeDialog == dialog) {

                activeDialog = null;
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

    // ==========================================
    // UTILITY METHODS
    // ==========================================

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

    // ==========================================
    // FRAGMENT CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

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

        super.onDestroyView();
    }
}
