package com.example.travelmatev2;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * TravelMate - About Fragment
 * ICT602 Group Project
 * JAVON GROUP
 *
 * STEP 2G.14
 * About Page Interaction Controller
 *
 * Responsibilities:
 * 1. Manage expandable information sections.
 * 2. Animate chevron indicators.
 * 3. Open the public GitHub repository.
 * 4. Handle external browser errors.
 * 5. Preserve section states during recreation.
 * 6. Support accessibility compatibility.
 * 7. Perform Fragment lifecycle cleanup.
 *
 * All existing resources are retained and reused.
 */
public class AboutFragment extends Fragment {

    // ==========================================
    // SAVED INSTANCE STATE KEYS
    // ==========================================

    private static final String STATE_DEVELOPERS =
            "state_developers_expanded";

    private static final String STATE_USER_GUIDE =
            "state_user_guide_expanded";

    private static final String STATE_FEATURES =
            "state_features_expanded";


    // ==========================================
    // ANIMATION CONFIGURATION
    // ==========================================

    private static final long CHEVRON_DURATION = 200L;

    private static final float ROTATION_EXPANDED = -90f;

    private static final float ROTATION_COLLAPSED = 90f;


    // ==========================================
    // DEFAULT SECTION STATES
    // ==========================================

    private boolean developersExpanded = true;

    private boolean userGuideExpanded = false;

    private boolean featuresExpanded = false;


    // ==========================================
    // VIEW REFERENCES
    // ==========================================

    private View rowAboutDevelopers;

    private View rowAboutUserGuide;

    private View rowAboutFeatures;

    private View aboutDevelopersContent;

    private View aboutUserGuideContent;

    private View aboutFeaturesContent;

    private ImageView imgDevelopersChevron;

    private ImageView imgUserGuideChevron;

    private ImageView imgFeaturesChevron;

    private View cardAboutGithub;

    private AlertDialog activeDialog;


    // ==========================================
    // FRAGMENT CONSTRUCTOR
    // ==========================================

    public AboutFragment() {
        super(R.layout.fragment_about);
    }


    // ==========================================
    // RESTORE SAVED INSTANCE STATE
    // ==========================================

    @Override
    public void onCreate(
            @Nullable Bundle savedInstanceState
    ) {

        super.onCreate(savedInstanceState);

        if (savedInstanceState != null) {

            developersExpanded =
                    savedInstanceState.getBoolean(
                            STATE_DEVELOPERS,
                            true
                    );

            userGuideExpanded =
                    savedInstanceState.getBoolean(
                            STATE_USER_GUIDE,
                            false
                    );

            featuresExpanded =
                    savedInstanceState.getBoolean(
                            STATE_FEATURES,
                            false
                    );
        }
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

        applyInitialSectionStates();

        configureClickListeners();
    }


    // ==========================================
    // INITIALISE VIEW REFERENCES
    // ==========================================

    private void initialiseViews(
            @NonNull View rootView
    ) {

        rowAboutDevelopers =
                rootView.findViewById(
                        R.id.rowAboutDevelopers
                );

        rowAboutUserGuide =
                rootView.findViewById(
                        R.id.rowAboutUserGuide
                );

        rowAboutFeatures =
                rootView.findViewById(
                        R.id.rowAboutFeatures
                );

        aboutDevelopersContent =
                rootView.findViewById(
                        R.id.aboutDevelopersContent
                );

        aboutUserGuideContent =
                rootView.findViewById(
                        R.id.aboutUserGuideContent
                );

        aboutFeaturesContent =
                rootView.findViewById(
                        R.id.aboutFeaturesContent
                );

        imgDevelopersChevron =
                rootView.findViewById(
                        R.id.imgDevelopersChevron
                );

        imgUserGuideChevron =
                rootView.findViewById(
                        R.id.imgUserGuideChevron
                );

        imgFeaturesChevron =
                rootView.findViewById(
                        R.id.imgFeaturesChevron
                );

        cardAboutGithub =
                rootView.findViewById(
                        R.id.cardAboutGithub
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
                        R.id.txtAboutTitle
                ),
                true
        );

        ViewCompat.setAccessibilityHeading(
                rowAboutDevelopers,
                true
        );

        ViewCompat.setAccessibilityHeading(
                rowAboutUserGuide,
                true
        );

        ViewCompat.setAccessibilityHeading(
                rowAboutFeatures,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rowAboutDevelopers,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rowAboutUserGuide,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                rowAboutFeatures,
                true
        );

        ViewCompat.setScreenReaderFocusable(
                cardAboutGithub,
                true
        );

        cardAboutGithub.setContentDescription(
                getString(R.string.desc_github_icon)
        );
    }


    // ==========================================
    // APPLY INITIAL SECTION STATES
    // ==========================================

    private void applyInitialSectionStates() {

        updateSection(
                rowAboutDevelopers,
                aboutDevelopersContent,
                imgDevelopersChevron,
                developersExpanded,
                false
        );

        updateSection(
                rowAboutUserGuide,
                aboutUserGuideContent,
                imgUserGuideChevron,
                userGuideExpanded,
                false
        );

        updateSection(
                rowAboutFeatures,
                aboutFeaturesContent,
                imgFeaturesChevron,
                featuresExpanded,
                false
        );
    }


    // ==========================================
    // CONFIGURE CLICK LISTENERS
    // ==========================================

    private void configureClickListeners() {

        // DEVELOPER INFORMATION

        rowAboutDevelopers.setOnClickListener(
                view -> {

                    developersExpanded =
                            !developersExpanded;

                    updateSection(
                            rowAboutDevelopers,
                            aboutDevelopersContent,
                            imgDevelopersChevron,
                            developersExpanded,
                            true
                    );
                }
        );


        // USER GUIDE

        rowAboutUserGuide.setOnClickListener(
                view -> {

                    userGuideExpanded =
                            !userGuideExpanded;

                    updateSection(
                            rowAboutUserGuide,
                            aboutUserGuideContent,
                            imgUserGuideChevron,
                            userGuideExpanded,
                            true
                    );
                }
        );


        // APPLICATION FEATURES

        rowAboutFeatures.setOnClickListener(
                view -> {

                    featuresExpanded =
                            !featuresExpanded;

                    updateSection(
                            rowAboutFeatures,
                            aboutFeaturesContent,
                            imgFeaturesChevron,
                            featuresExpanded,
                            true
                    );
                }
        );


        // GITHUB REPOSITORY

        cardAboutGithub.setOnClickListener(
                view -> openGithubRepository()
        );
    }


    // ==========================================
    // REUSABLE EXPAND / COLLAPSE METHOD
    // ==========================================

    private void updateSection(
            @NonNull View header,
            @NonNull View content,
            @NonNull ImageView chevron,
            boolean expanded,
            boolean animate
    ) {

        // Update content visibility.

        content.setVisibility(
                expanded
                        ? View.VISIBLE
                        : View.GONE
        );


        // Determine chevron rotation.

        float targetRotation =
                expanded
                        ? ROTATION_EXPANDED
                        : ROTATION_COLLAPSED;


        // Cancel previous animation to support
        // rapid repeated user taps.

        chevron.animate().cancel();


        // Animate only during user interaction.

        if (animate) {

            chevron.animate()
                    .rotation(targetRotation)
                    .setDuration(CHEVRON_DURATION)
                    .setInterpolator(
                            new DecelerateInterpolator()
                    )
                    .start();

        } else {

            chevron.setRotation(targetRotation);
        }


        // Provide section state to accessibility services.

        ViewCompat.setStateDescription(
                header,
                expanded
                        ? "Expanded"
                        : "Collapsed"
        );
    }


    // ==========================================
    // OPEN PUBLIC GITHUB REPOSITORY
    // ==========================================

    private void openGithubRepository() {

        if (!isAdded() || getView() == null) {
            return;
        }

        try {

            // Reuse existing repository URL resource.

            String repositoryUrl =
                    getString(
                            R.string.about_github_url
                    ).trim();


            // Validate repository URL.

            Uri repositoryUri =
                    Uri.parse(repositoryUrl);

            if (!"https".equalsIgnoreCase(
                    repositoryUri.getScheme()
            ) || !"github.com".equalsIgnoreCase(
                    repositoryUri.getHost()
            )) {

                showErrorDialog();

                return;
            }


            // Open repository using an external
            // browser or compatible application.

            Intent browserIntent =
                    new Intent(
                            Intent.ACTION_VIEW,
                            repositoryUri
                    );

            browserIntent.addCategory(
                    Intent.CATEGORY_BROWSABLE
            );

            startActivity(browserIntent);

        } catch (ActivityNotFoundException
                 | SecurityException
                 | IllegalArgumentException exception) {

            showErrorDialog();
        }
    }


    // ==========================================
    // MATERIAL ERROR DIALOG
    // ==========================================

    private void showErrorDialog() {

        if (!isAdded() || getView() == null) {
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
                        .setTitle(
                                R.string.about_github
                        )
                        .setIcon(
                                R.drawable.ic_about
                        )
                        .setMessage(
                                "Unable to open the GitHub "
                                        + "repository. Please check "
                                        + "that a compatible browser "
                                        + "is available and try again."
                        )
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
    // SAVE EXPANDABLE SECTION STATES
    // ==========================================

    @Override
    public void onSaveInstanceState(
            @NonNull Bundle outState
    ) {

        super.onSaveInstanceState(outState);

        outState.putBoolean(
                STATE_DEVELOPERS,
                developersExpanded
        );

        outState.putBoolean(
                STATE_USER_GUIDE,
                userGuideExpanded
        );

        outState.putBoolean(
                STATE_FEATURES,
                featuresExpanded
        );
    }


    // ==========================================
    // FRAGMENT VIEW LIFECYCLE CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        // Cancel active chevron animations.

        if (imgDevelopersChevron != null) {
            imgDevelopersChevron.animate().cancel();
        }

        if (imgUserGuideChevron != null) {
            imgUserGuideChevron.animate().cancel();
        }

        if (imgFeaturesChevron != null) {
            imgFeaturesChevron.animate().cancel();
        }


        // Safely dismiss active dialog.

        if (activeDialog != null) {

            activeDialog.setOnDismissListener(null);

            activeDialog.dismiss();

            activeDialog = null;
        }


        // Release view references.

        rowAboutDevelopers = null;

        rowAboutUserGuide = null;

        rowAboutFeatures = null;

        aboutDevelopersContent = null;

        aboutUserGuideContent = null;

        aboutFeaturesContent = null;

        imgDevelopersChevron = null;

        imgUserGuideChevron = null;

        imgFeaturesChevron = null;

        cardAboutGithub = null;

        super.onDestroyView();
    }
}
