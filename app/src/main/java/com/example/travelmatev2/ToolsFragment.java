package com.example.travelmatev2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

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

public class ToolsFragment extends Fragment {

    private AlertDialog activeDialog;

    public ToolsFragment() {
        super(R.layout.fragment_tools);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        configureAccessibility(view);
        initialiseFeatureCards(view);
    }

    private void configureAccessibility(@NonNull View rootView) {
        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(R.id.txtToolsTitle), true);

        ViewCompat.setAccessibilityHeading(
                rootView.findViewById(R.id.txtToolsCoreFeaturesTitle), true);

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsNavigation), true);

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsCamera), true);

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsVoice), true);

        ViewCompat.setScreenReaderFocusable(
                rootView.findViewById(R.id.cardToolsQiblah), true);
    }

    private void initialiseFeatureCards(@NonNull View rootView) {
        View navigationCard =
                rootView.findViewById(R.id.cardToolsNavigation);

        navigationCard.setOnClickListener(
                view -> openSmartNavigation());

        configureFeatureCard(
                rootView,
                R.id.cardToolsCamera,
                R.string.feature_camera_title,
                R.string.feature_camera_detail,
                R.string.feature_camera_hardware,
                R.drawable.ic_camera);

        configureFeatureCard(
                rootView,
                R.id.cardToolsVoice,
                R.string.feature_voice_title,
                R.string.feature_voice_detail,
                R.string.feature_voice_hardware,
                R.drawable.ic_voice);

        View qiblahCard =
                rootView.findViewById(R.id.cardToolsQiblah);

        qiblahCard.setOnClickListener(
                view -> openQiblahFinder());
    }

    private void openSmartNavigation() {
        openFeatureActivity(SmartNavigationActivity.class);
    }

    private void openQiblahFinder() {
        openFeatureActivity(QiblahFinderActivity.class);
    }

    private void openFeatureActivity(@NonNull Class<?> activityClass) {
        if (!isAdded() || getView() == null
                || getActivity() == null
                || getActivity().isFinishing()
                || getActivity().isDestroyed()) {
            return;
        }

        Intent intent = new Intent(
                requireContext(), activityClass);

        startActivity(intent);
    }

    private void configureFeatureCard(
            @NonNull View rootView,
            @IdRes int cardId,
            @StringRes int titleRes,
            @StringRes int descriptionRes,
            @StringRes int hardwareRes,
            @DrawableRes int iconRes) {

        View featureCard = rootView.findViewById(cardId);

        featureCard.setOnClickListener(view ->
                showFeatureInformationDialog(
                        titleRes,
                        descriptionRes,
                        hardwareRes,
                        iconRes));
    }

    private void showFeatureInformationDialog(
            @StringRes int titleRes,
            @StringRes int descriptionRes,
            @StringRes int hardwareRes,
            @DrawableRes int iconRes) {

        if (!isAdded() || getView() == null
                || getActivity() == null
                || getActivity().isFinishing()
                || getActivity().isDestroyed()) {
            return;
        }

        if (activeDialog != null && activeDialog.isShowing()) {
            return;
        }

        String featureTitle = getString(titleRes);
        String featureDescription = getString(descriptionRes);
        String hardwareLabel = getString(R.string.tools_hardware_label);
        String hardwareDescription = getString(hardwareRes);

        String developmentMessage = getString(
                R.string.message_feature_development, featureTitle);

        String dialogMessage = featureDescription
                + "\n\n"
                + hardwareLabel
                + ":\n"
                + hardwareDescription
                + "\n\n"
                + developmentMessage;

        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(featureTitle)
                .setIcon(iconRes)
                .setMessage(dialogMessage)
                .setPositiveButton(
                        R.string.button_ok,
                        (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .create();

        activeDialog.setOnDismissListener(dialog -> activeDialog = null);
        activeDialog.show();

        activeDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(
                        requireContext(), R.color.dashboard_gold));
    }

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
