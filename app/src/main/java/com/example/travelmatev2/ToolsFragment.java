package com.example.travelmatev2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

public class ToolsFragment extends Fragment {

    private View cardToolsNavigation;
    private View cardToolsCamera;
    private View cardToolsVoice;
    private View cardToolsQiblah;

    public ToolsFragment() {
        super(R.layout.fragment_tools);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        initialiseViews(view);
        configureAccessibility(view);
        configureClickListeners();
    }

    private void initialiseViews(@NonNull View view) {
        cardToolsNavigation =
                view.findViewById(R.id.cardToolsNavigation);

        cardToolsCamera =
                view.findViewById(R.id.cardToolsCamera);

        cardToolsVoice =
                view.findViewById(R.id.cardToolsVoice);

        cardToolsQiblah =
                view.findViewById(R.id.cardToolsQiblah);
    }

    private void configureAccessibility(
            @NonNull View view
    ) {
        int[] headingIds = {
                R.id.txtToolsTitle,
                R.id.txtToolsCoreFeaturesTitle
        };

        for (int headingId : headingIds) {
            ViewCompat.setAccessibilityHeading(
                    view.findViewById(headingId),
                    true
            );
        }

        View[] featureCards = {
                cardToolsNavigation,
                cardToolsCamera,
                cardToolsVoice,
                cardToolsQiblah
        };

        for (View card : featureCards) {
            ViewCompat.setScreenReaderFocusable(
                    card,
                    true
            );
        }
    }

    private void configureClickListeners() {
        cardToolsNavigation.setOnClickListener(
                view -> openSmartNavigation()
        );

        cardToolsCamera.setOnClickListener(
                view -> openCameraTranslator()
        );

        cardToolsVoice.setOnClickListener(
                view -> openVoiceTranslator()
        );

        cardToolsQiblah.setOnClickListener(
                view -> openQiblahFinder()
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

    private boolean canInteract() {
        return isAdded()
                && getView() != null
                && getActivity() != null
                && !getActivity().isFinishing()
                && !getActivity().isDestroyed();
    }

    private void clearClickListeners() {
        View[] featureCards = {
                cardToolsNavigation,
                cardToolsCamera,
                cardToolsVoice,
                cardToolsQiblah
        };

        for (View card : featureCards) {
            if (card != null) {
                card.setOnClickListener(null);
            }
        }
    }

    @Override
    public void onDestroyView() {
        clearClickListeners();

        cardToolsNavigation = null;
        cardToolsCamera = null;
        cardToolsVoice = null;
        cardToolsQiblah = null;

        super.onDestroyView();
    }
}
