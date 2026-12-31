package com.example.travelmatev2;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class AboutFragment extends Fragment {

    private static final String STATE_DEVELOPERS = "state_developers_expanded";
    private static final String STATE_USER_GUIDE = "state_user_guide_expanded";
    private static final String STATE_FEATURES = "state_features_expanded";

    private static final long CHEVRON_DURATION = 200L;
    private static final float ROTATION_EXPANDED = -90f;
    private static final float ROTATION_COLLAPSED = 90f;

    private final Section developers = new Section(
            STATE_DEVELOPERS,
            R.id.rowAboutDevelopers,
            R.id.aboutDevelopersContent,
            R.id.imgDevelopersChevron,
            true);

    private final Section userGuide = new Section(
            STATE_USER_GUIDE,
            R.id.rowAboutUserGuide,
            R.id.aboutUserGuideContent,
            R.id.imgUserGuideChevron,
            false);

    private final Section features = new Section(
            STATE_FEATURES,
            R.id.rowAboutFeatures,
            R.id.aboutFeaturesContent,
            R.id.imgFeaturesChevron,
            false);

    private final Section[] sections = {developers, userGuide, features};

    private View cardAboutGithub;
    private AlertDialog activeDialog;

    public AboutFragment() {
        super(R.layout.fragment_about);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState != null) {
            for (Section section : sections) {
                section.expanded = savedInstanceState.getBoolean(
                        section.stateKey, section.expanded);
            }
        }
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewCompat.setAccessibilityHeading(
                view.findViewById(R.id.txtAboutTitle), true);

        for (Section section : sections) {
            section.bind(view);

            ViewCompat.setAccessibilityHeading(section.header, true);
            ViewCompat.setScreenReaderFocusable(section.header, true);

            section.header.setOnClickListener(clickedView -> {
                if (!isViewAvailable()) {
                    return;
                }

                section.expanded = !section.expanded;
                updateSection(section, true);
            });

            updateSection(section, false);
        }

        cardAboutGithub = view.findViewById(R.id.cardAboutGithub);
        ViewCompat.setScreenReaderFocusable(cardAboutGithub, true);
        cardAboutGithub.setContentDescription(
                getString(R.string.desc_github_icon));
        cardAboutGithub.setOnClickListener(clickedView -> openGithubRepository());
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);

        for (Section section : sections) {
            updateSection(section, false);
        }
    }

    private void updateSection(@NonNull Section section, boolean animate) {
        if (section.header == null
                || section.content == null
                || section.chevron == null) {
            return;
        }

        section.content.setVisibility(
                section.expanded ? View.VISIBLE : View.GONE);

        float rotation = section.expanded
                ? ROTATION_EXPANDED : ROTATION_COLLAPSED;

        section.chevron.animate().cancel();

        if (animate && ViewCompat.isLaidOut(section.chevron)) {
            section.chevron.animate()
                    .rotation(rotation)
                    .setDuration(CHEVRON_DURATION)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            section.chevron.setRotation(rotation);
        }

        ViewCompat.setStateDescription(
                section.header,
                getString(section.expanded
                        ? R.string.accessibility_state_expanded
                        : R.string.accessibility_state_collapsed));
    }

    private void openGithubRepository() {
        if (!isViewAvailable()) {
            return;
        }

        try {
            String repositoryUrl = getString(R.string.about_github_url).trim();
            Uri repositoryUri = Uri.parse(repositoryUrl);

            if (!"https".equalsIgnoreCase(repositoryUri.getScheme())
                    || !"github.com".equalsIgnoreCase(repositoryUri.getHost())) {
                showErrorDialog();
                return;
            }

            Intent browserIntent = new Intent(Intent.ACTION_VIEW, repositoryUri);
            browserIntent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(browserIntent);

        } catch (ActivityNotFoundException
                 | SecurityException
                 | IllegalArgumentException exception) {
            showErrorDialog();
        }
    }

    private boolean isViewAvailable() {
        return isAdded() && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

    private void showErrorDialog() {
        if (!isViewAvailable()
                || (activeDialog != null && activeDialog.isShowing())) {
            return;
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.about_github)
                .setIcon(R.drawable.ic_about)
                .setMessage(R.string.about_github_open_error)
                .setPositiveButton(R.string.button_ok, null)
                .setCancelable(true)
                .create();

        activeDialog = dialog;

        dialog.setOnDismissListener(dismissedDialog -> {
            if (activeDialog == dialog) {
                activeDialog = null;
            }
        });

        dialog.show();

        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.dashboard_gold));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        for (Section section : sections) {
            outState.putBoolean(section.stateKey, section.expanded);
        }
    }

    @Override
    public void onDestroyView() {
        for (Section section : sections) {
            section.releaseViews();
        }

        if (cardAboutGithub != null) {
            cardAboutGithub.setOnClickListener(null);
            cardAboutGithub = null;
        }

        if (activeDialog != null) {
            activeDialog.setOnDismissListener(null);
            activeDialog.dismiss();
            activeDialog = null;
        }

        super.onDestroyView();
    }

    private static final class Section {

        private final String stateKey;
        private final int headerId;
        private final int contentId;
        private final int chevronId;

        private boolean expanded;
        private View header;
        private View content;
        private ImageView chevron;

        private Section(String stateKey,
                        @IdRes int headerId,
                        @IdRes int contentId,
                        @IdRes int chevronId,
                        boolean expanded) {
            this.stateKey = stateKey;
            this.headerId = headerId;
            this.contentId = contentId;
            this.chevronId = chevronId;
            this.expanded = expanded;
        }

        private void bind(@NonNull View rootView) {
            header = rootView.findViewById(headerId);
            content = rootView.findViewById(contentId);
            chevron = rootView.findViewById(chevronId);
        }

        private void releaseViews() {
            if (header != null) {
                header.setOnClickListener(null);
            }

            if (chevron != null) {
                chevron.animate().cancel();
            }

            header = null;
            content = null;
            chevron = null;
        }
    }
}
