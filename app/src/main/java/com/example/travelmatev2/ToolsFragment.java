
package com.example.travelmatev2;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * TravelMate - Tools Fragment
 * ICT602 Group Project
 * JAVON GROUP
 * <p>
 * STEP 2G.8
 * Travel Essentials Interaction Controller
 * <p>
 * STEP 2H.4.1D.6C.3D
 * Accessibility Compatibility Refinement
 * <p>
 * Responsibilities:
 * 1. Display the Tools Fragment layout.
 * 2. Initialise four core feature cards.
 * 3. Handle feature card click events.
 * 4. Display Material information dialogs.
 * 5. Improve accessibility compatibility.
 * 6. Manage dialog lifecycle safely.
 * <p>
 * Actual hardware and API implementations
 * will be added in later development phases.
 */
public class ToolsFragment extends Fragment {

    private AlertDialog activeDialog;


    // ==========================================
    // FRAGMENT CONSTRUCTOR
    // ==========================================

    public ToolsFragment() {
        super(R.layout.fragment_tools);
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

        configureAccessibility(view);

        initialiseFeatureCards(view);
    }


    // ==========================================
    // ACCESSIBILITY CONFIGURATION
    // ==========================================

    private void configureAccessibility(
            @NonNull View rootView
    ) {

        // Configure the main page heading.

        TextView pageTitle =
                rootView.findViewById(R.id.txtToolsTitle);

        ViewCompat.setAccessibilityHeading(
                pageTitle,
                true
        );


        // Configure the Core Features section heading.

        TextView coreFeaturesTitle =
                rootView.findViewById(
                        R.id.txtToolsCoreFeaturesTitle
                );

        ViewCompat.setAccessibilityHeading(
                coreFeaturesTitle,
                true
        );


        // Configure screen reader focus for all
        // four core mobile feature cards.

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsNavigation),
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsCamera),
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsVoice),
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsQiblah),
                true
        );
    }


    // ==========================================
    // INITIALISE FOUR CORE FEATURE CARDS
    // ==========================================

    private void initialiseFeatureCards(
            @NonNull View rootView
    ) {

        // FEATURE 1 - SMART NAVIGATION

        configureFeatureCard(
                rootView,
                R.id.cardToolsNavigation,
                R.string.feature_navigation_title,
                R.string.feature_navigation_detail,
                R.string.feature_navigation_hardware,
                R.drawable.ic_navigation
        );


        // FEATURE 2 - CAMERA TRANSLATOR

        configureFeatureCard(
                rootView,
                R.id.cardToolsCamera,
                R.string.feature_camera_title,
                R.string.feature_camera_detail,
                R.string.feature_camera_hardware,
                R.drawable.ic_camera
        );


        // FEATURE 3 - VOICE TRANSLATOR

        configureFeatureCard(
                rootView,
                R.id.cardToolsVoice,
                R.string.feature_voice_title,
                R.string.feature_voice_detail,
                R.string.feature_voice_hardware,
                R.drawable.ic_voice
        );


        // FEATURE 4 - QIBLAH FINDER

        configureFeatureCard(
                rootView,
                R.id.cardToolsQiblah,
                R.string.feature_qiblah_title,
                R.string.feature_qiblah_detail,
                R.string.feature_qiblah_hardware,
                R.drawable.ic_qiblah
        );
    }


    // ==========================================
    // REUSABLE FEATURE CARD CLICK LISTENER
    // ==========================================

    private void configureFeatureCard(
            @NonNull View rootView,
            @IdRes int cardId,
            @StringRes int titleRes,
            @StringRes int descriptionRes,
            @StringRes int hardwareRes,
            @DrawableRes int iconRes
    ) {

        View featureCard =
                rootView.findViewById(cardId);

        featureCard.setOnClickListener(clickedView ->
                showFeatureInformationDialog(
                        titleRes,
                        descriptionRes,
                        hardwareRes,
                        iconRes
                )
        );
    }


    // ==========================================
    // PREMIUM FEATURE INFORMATION DIALOG
    // ==========================================

    private void showFeatureInformationDialog(
            @StringRes int titleRes,
            @StringRes int descriptionRes,
            @StringRes int hardwareRes,
            @DrawableRes int iconRes
    ) {

        // Ensure Fragment is attached and its view exists.

        if (!isAdded() || getView() == null) {
            return;
        }


        // Prevent duplicate dialogs from rapid taps.

        if (activeDialog != null
                && activeDialog.isShowing()) {
            return;
        }


        // Retrieve existing string resources.

        String featureTitle =
                getString(titleRes);

        String featureDescription =
                getString(descriptionRes);

        String hardwareLabel =
                getString(R.string.tools_hardware_label);

        String hardwareDescription =
                getString(hardwareRes);

        String developmentMessage =
                getString(
                        R.string.message_feature_development,
                        featureTitle
                );


        // Prepare complete dialog content.

        String dialogMessage =
                featureDescription
                        + "\n\n"
                        + hardwareLabel
                        + ":\n"
                        + hardwareDescription
                        + "\n\n"
                        + developmentMessage;


        // Create Material 3 information dialog.

        activeDialog =
                new MaterialAlertDialogBuilder(
                        requireContext()
                )
                        .setTitle(featureTitle)
                        .setIcon(iconRes)
                        .setMessage(dialogMessage)
                        .setPositiveButton(
                                R.string.button_ok,
                                (dialog, which) ->
                                        dialog.dismiss()
                        )
                        .setCancelable(true)
                        .create();


        // Release the dialog reference when dismissed.

        activeDialog.setOnDismissListener(dialog ->
                activeDialog = null
        );


        // Display the dialog.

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

        if (activeDialog != null) {

            activeDialog.setOnDismissListener(null);

            activeDialog.dismiss();

            activeDialog = null;
        }

        super.onDestroyView();
    }
}
