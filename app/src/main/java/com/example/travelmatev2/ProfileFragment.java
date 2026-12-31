package com.example.travelmatev2;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * TravelMate - Profile Fragment
 * ICT602 Group Project
 * JAVON GROUP
 *
 * STEP 2G.12
 * User Profile Interaction Controller
 *
 * Responsibilities:
 * 1. Display the user profile interface.
 * 2. Manage guest and authenticated UI states.
 * 3. Handle account-related click events.
 * 4. Display Material information dialogs.
 * 5. Support accessibility compatibility.
 * 6. Manage Fragment lifecycle safely.
 * 7. Prepare for Firebase Authentication.
 *
 * Actual authentication and database operations
 * will be implemented in future development phases.
 */
public class ProfileFragment extends Fragment {

    // ==========================================
    // AUTHENTICATION UI STATE
    // ==========================================

    private boolean isAuthenticated = false;


    // ==========================================
    // VIEW REFERENCES
    // ==========================================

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


    // ==========================================
    // FRAGMENT CONSTRUCTOR
    // ==========================================

    public ProfileFragment() {
        super(R.layout.fragment_profile);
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

        initialiseAuthenticationState();

        configureClickListeners();
    }


    // ==========================================
    // INITIALISE VIEW REFERENCES
    // ==========================================

    private void initialiseViews(
            @NonNull View rootView
    ) {

        txtProfileName =
                rootView.findViewById(
                        R.id.txtProfileName
                );

        txtProfileStatus =
                rootView.findViewById(
                        R.id.txtProfileStatus
                );

        txtProfileEmail =
                rootView.findViewById(
                        R.id.txtProfileEmail
                );

        txtProfileDescription =
                rootView.findViewById(
                        R.id.txtProfileDescription
                );

        profileGuestActions =
                rootView.findViewById(
                        R.id.profileGuestActions
                );

        profileAuthenticatedActions =
                rootView.findViewById(
                        R.id.profileAuthenticatedActions
                );

        btnProfileLogin =
                rootView.findViewById(
                        R.id.btnProfileLogin
                );

        btnProfileRegister =
                rootView.findViewById(
                        R.id.btnProfileRegister
                );

        btnProfileLogout =
                rootView.findViewById(
                        R.id.btnProfileLogout
                );

        rowEditProfile =
                rootView.findViewById(
                        R.id.rowEditProfile
                );

        rowAccountSettings =
                rootView.findViewById(
                        R.id.rowAccountSettings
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
                        R.id.txtProfileTitle
                ),
                true
        );

        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(
                        R.id.txtAccountSettingsTitle
                ),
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

        ViewCompat.setAccessibilityLiveRegion(
                txtProfileStatus,
                ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE
        );
    }


    // ==========================================
    // INITIAL AUTHENTICATION STATE
    // ==========================================

    private void initialiseAuthenticationState() {

        /*
         * Firebase Authentication is not yet connected.
         *
         * The default state must remain Guest User.
         *
         * In a future phase, this method will obtain
         * the verified current user from Firebase.
         */

        updateAuthenticationState(
                false,
                null,
                null
        );
    }


    // ==========================================
    // UPDATE AUTHENTICATION UI STATE
    // ==========================================

    private void updateAuthenticationState(
            boolean authenticated,
            @Nullable String displayName,
            @Nullable String email
    ) {

        if (txtProfileName == null
                || txtProfileStatus == null
                || txtProfileEmail == null
                || txtProfileDescription == null
                || profileGuestActions == null
                || profileAuthenticatedActions == null) {
            return;
        }

        isAuthenticated = authenticated;

        if (authenticated) {

            displayAuthenticatedProfile(
                    displayName,
                    email
            );

        } else {

            displayGuestProfile();
        }
    }


    // ==========================================
    // DISPLAY GUEST PROFILE
    // ==========================================

    private void displayGuestProfile() {

        txtProfileName.setText(
                R.string.profile_guest
        );

        txtProfileStatus.setText(
                "Not signed in"
        );

        txtProfileStatus.setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_gold
                )
        );

        txtProfileEmail.setText("");

        txtProfileEmail.setVisibility(
                View.GONE
        );

        txtProfileDescription.setText(
                "Sign in to save your trips and "
                        + "personalise your travel experience."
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


    // ==========================================
    // DISPLAY AUTHENTICATED PROFILE
    // ==========================================

    private void displayAuthenticatedProfile(
            @Nullable String displayName,
            @Nullable String email
    ) {

        // Use a default name if display name is unavailable.

        String safeDisplayName =
                TextUtils.isEmpty(displayName)
                        ? getString(
                        R.string.profile_default_name
                )
                        : displayName.trim();

        if (TextUtils.isEmpty(safeDisplayName)) {

            safeDisplayName =
                    getString(
                            R.string.profile_default_name
                    );
        }

        txtProfileName.setText(
                safeDisplayName
        );

        txtProfileStatus.setText(
                "Signed in"
        );

        txtProfileStatus.setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        R.color.dashboard_success
                )
        );


        // Display email only when available.

        if (TextUtils.isEmpty(email)
                || email.trim().isEmpty()) {

            txtProfileEmail.setText("");

            txtProfileEmail.setVisibility(
                    View.GONE
            );

        } else {

            txtProfileEmail.setText(
                    email.trim()
            );

            txtProfileEmail.setVisibility(
                    View.VISIBLE
            );
        }


        // Hide guest description and guest actions.

        txtProfileDescription.setVisibility(
                View.GONE
        );

        profileGuestActions.setVisibility(
                View.GONE
        );


        // Display authenticated user actions.

        profileAuthenticatedActions.setVisibility(
                View.VISIBLE
        );
    }


    // ==========================================
    // CONFIGURE CLICK LISTENERS
    // ==========================================

    private void configureClickListeners() {

        // LOGIN

        btnProfileLogin.setOnClickListener(
                view -> showDevelopmentDialog(
                        R.string.profile_login
                )
        );


        // CREATE ACCOUNT

        btnProfileRegister.setOnClickListener(
                view -> showDevelopmentDialog(
                        R.string.profile_register
                )
        );


        // EDIT PROFILE

        rowEditProfile.setOnClickListener(
                view -> handleProtectedAction(
                        R.string.profile_edit
                )
        );


        // ACCOUNT SETTINGS

        rowAccountSettings.setOnClickListener(
                view -> handleProtectedAction(
                        R.string.profile_account_settings
                )
        );


        // LOGOUT - FUTURE FIREBASE INTEGRATION

        btnProfileLogout.setOnClickListener(
                view -> showDevelopmentDialog(
                        R.string.profile_logout
                )
        );
    }


    // ==========================================
    // HANDLE PROTECTED ACCOUNT ACTIONS
    // ==========================================

    private void handleProtectedAction(
            @StringRes int titleRes
    ) {

        if (!isAuthenticated) {

            showInformationDialog(
                    titleRes,
                    "Please sign in to access this feature. "
                            + "Authentication is currently "
                            + "under development."
            );

            return;
        }

        // Actual account management will be added later.

        showDevelopmentDialog(titleRes);
    }


    // ==========================================
    // FEATURE DEVELOPMENT DIALOG
    // ==========================================

    private void showDevelopmentDialog(
            @StringRes int titleRes
    ) {

        if (!isAdded() || getView() == null) {
            return;
        }

        String developmentMessage =
                getString(
                        R.string.message_feature_development,
                        getString(titleRes)
                );

        showInformationDialog(
                titleRes,
                developmentMessage
        );
    }


    // ==========================================
    // REUSABLE MATERIAL INFORMATION DIALOG
    // ==========================================

    private void showInformationDialog(
            @StringRes int titleRes,
            @NonNull String message
    ) {

        // Ensure Fragment is attached.

        if (!isAdded() || getView() == null) {
            return;
        }


        // Prevent duplicate dialogs.

        if (activeDialog != null
                && activeDialog.isShowing()) {
            return;
        }


        // Create Material 3 dialog.

        activeDialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle(titleRes)
                        .setIcon(R.drawable.ic_profile)
                        .setMessage(message)
                        .setPositiveButton(
                                R.string.button_ok,
                                (dialog, which) ->
                                        dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();


        // Release dialog reference when dismissed.

        activeDialog.setOnDismissListener(
                dialog -> activeDialog = null
        );


        // Display dialog.

        activeDialog.show();


        // Apply TravelMate premium gold button colour.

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
