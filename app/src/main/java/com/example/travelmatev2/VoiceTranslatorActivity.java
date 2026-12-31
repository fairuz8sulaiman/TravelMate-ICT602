package com.example.travelmatev2;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceTranslatorActivity extends AppCompatActivity {

    private static final int TRAVELLER = 0;
    private static final int LOCAL = 1;

    private static final int MAX_INPUT_LENGTH = 5000;
    private static final int MAX_HISTORY_SIZE = 20;
    private static final int MAX_SAVED_HISTORY_LENGTH = 40000;

    private static final long RECOGNITION_TIMEOUT = 30000L;
    private static final long TRANSLATION_TIMEOUT = 120000L;
    private static final long AUDIO_TIMEOUT = 120000L;

    private static final String EMPTY_RESULT =
            "Translation will appear here...";

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final ArrayList<Language> languages =
            new ArrayList<>();

    private final ArrayList<ConversationMessage> history =
            new ArrayList<>();

    private final ConversationPanel[] panels =
            new ConversationPanel[2];

    private MaterialAutoCompleteTextView dropdownTravellerLanguage;
    private MaterialAutoCompleteTextView dropdownLocalLanguage;

    private MaterialButton btnSwapVoiceLanguages;
    private MaterialButton btnShareVoiceConversation;
    private MaterialButton btnClearVoiceConversation;

    private MaterialSwitch switchVoiceAutoPlay;

    private TextView txtVoiceServiceStatus;
    private TextView txtVoiceProcessingTitle;
    private TextView txtVoiceProcessingDescription;
    private TextView txtVoiceError;
    private TextView txtVoiceHistoryCount;

    private LinearLayout layoutVoiceProcessing;
    private LinearLayout layoutVoiceHistoryEmpty;
    private LinearLayout layoutVoiceHistoryMessages;

    private Language travellerLanguage;
    private Language localLanguage;

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech textToSpeech;
    private Translator activeTranslator;

    private boolean speechAvailable;
    private boolean ttsReady;
    private boolean listening;
    private boolean translating;
    private boolean speaking;
    private boolean requestingPermission;
    private boolean restoringState;
    private boolean activityResumed;
    private boolean destroyed;

    private int listeningSide = -1;
    private int pendingPermissionSide = -1;

    private long recognitionGeneration;
    private long translationGeneration;
    private long audioGeneration;

    private String activeUtteranceId;

    private Runnable recognitionTimeout;
    private Runnable translationTimeout;
    private Runnable audioTimeout;

    private final ActivityResultLauncher<String>
            microphonePermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        requestingPermission = false;

                        int side = pendingPermissionSide;
                        pendingPermissionSide = -1;

                        updateControls();

                        if (!isActivityValid()) {
                            return;
                        }

                        if (granted && isValidSide(side)) {
                            if (activityResumed) {
                                startListening(side);
                            } else {
                                setServiceStatus(
                                        "Microphone permission granted. "
                                                + "Tap Speak to continue.",
                                        R.color.dashboard_success
                                );
                            }
                        } else {
                            showError(
                                    "Microphone permission was denied. "
                                            + "You can still type and translate messages. "
                                            + "Enable microphone access in app settings "
                                            + "to use voice input."
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(
            @Nullable Bundle savedInstanceState
    ) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        setContentView(R.layout.activity_voice_translator);

        initialiseViews();
        applyWindowInsets();
        initialiseLanguages();
        configureLanguageDropdowns();
        configureAccessibility();
        configureListeners();

        restoringState = true;

        if (savedInstanceState != null) {
            restoreConversationState(savedInstanceState);
        }

        updateLanguageInterface();
        renderHistory();

        restoringState = false;

        initialiseSpeechRecognition();
        initialiseTextToSpeech();
        updateControls();
    }

    private void initialiseViews() {
        dropdownTravellerLanguage =
                findViewById(R.id.dropdownTravellerLanguage);

        dropdownLocalLanguage =
                findViewById(R.id.dropdownLocalLanguage);

        btnSwapVoiceLanguages =
                findViewById(R.id.btnSwapVoiceLanguages);

        switchVoiceAutoPlay =
                findViewById(R.id.switchVoiceAutoPlay);

        txtVoiceServiceStatus =
                findViewById(R.id.txtVoiceServiceStatus);

        layoutVoiceProcessing =
                findViewById(R.id.layoutVoiceProcessing);

        txtVoiceProcessingTitle =
                findViewById(R.id.txtVoiceProcessingTitle);

        txtVoiceProcessingDescription =
                findViewById(R.id.txtVoiceProcessingDescription);

        txtVoiceError =
                findViewById(R.id.txtVoiceError);

        txtVoiceHistoryCount =
                findViewById(R.id.txtVoiceHistoryCount);

        layoutVoiceHistoryEmpty =
                findViewById(R.id.layoutVoiceHistoryEmpty);

        layoutVoiceHistoryMessages =
                findViewById(R.id.layoutVoiceHistoryMessages);

        btnShareVoiceConversation =
                findViewById(R.id.btnShareVoiceConversation);

        btnClearVoiceConversation =
                findViewById(R.id.btnClearVoiceConversation);

        panels[TRAVELLER] = new ConversationPanel(
                R.id.txtTravellerLanguageLabel,
                R.id.edtTravellerText,
                R.id.txtTravellerCharacterCount,
                R.id.btnSpeakTraveller,
                R.id.txtTravellerListeningStatus,
                R.id.btnTranslateTraveller,
                R.id.btnClearTravellerText,
                R.id.txtTravellerResultLanguage,
                R.id.txtTravellerTranslatedResult,
                R.id.btnCopyTravellerTranslation,
                R.id.btnListenTravellerTranslation,
                R.id.btnShareTravellerTranslation,
                R.id.txtTravellerTranslationStatus
        );

        panels[LOCAL] = new ConversationPanel(
                R.id.txtLocalLanguageLabel,
                R.id.edtLocalText,
                R.id.txtLocalCharacterCount,
                R.id.btnSpeakLocal,
                R.id.txtLocalListeningStatus,
                R.id.btnTranslateLocal,
                R.id.btnClearLocalText,
                R.id.txtLocalResultLanguage,
                R.id.txtLocalTranslatedResult,
                R.id.btnCopyLocalTranslation,
                R.id.btnListenLocalTranslation,
                R.id.btnShareLocalTranslation,
                R.id.txtLocalTranslationStatus
        );
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.voiceTranslatorRoot);

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (view, windowInsets) -> {
                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                                    | WindowInsetsCompat.Type.ime()
                    );

                    view.setPadding(
                            insets.left,
                            insets.top,
                            insets.right,
                            insets.bottom
                    );

                    return WindowInsetsCompat.CONSUMED;
                }
        );

        ViewCompat.requestApplyInsets(root);
    }

    private void configureAccessibility() {
        int[] headingIds = {
                R.id.txtVoiceTranslatorTitle,
                R.id.txtVoiceLanguagesHeading,
                R.id.txtTravellerHeading,
                R.id.txtLocalHeading,
                R.id.txtVoiceHistoryHeading,
                R.id.txtVoiceTipsHeading
        };

        for (int headingId : headingIds) {
            ViewCompat.setAccessibilityHeading(
                    findViewById(headingId),
                    true
            );
        }
    }

    private void initialiseLanguages() {
        addLanguage("Malay", "ms", "ms-MY");
        addLanguage("English", "en", "en-US");
        addLanguage("Japanese", "ja", "ja-JP");
        addLanguage("Chinese (Mandarin)", "zh", "zh-CN");
        addLanguage("Arabic", "ar", "ar-SA");
        addLanguage("Korean", "ko", "ko-KR");
        addLanguage("Indonesian", "id", "id-ID");
        addLanguage("Thai", "th", "th-TH");
        addLanguage("Vietnamese", "vi", "vi-VN");
        addLanguage("Hindi", "hi", "hi-IN");
        addLanguage("Tamil", "ta", "ta-IN");
        addLanguage("Urdu", "ur", "ur-PK");
        addLanguage("Turkish", "tr", "tr-TR");
        addLanguage("French", "fr", "fr-FR");
        addLanguage("German", "de", "de-DE");
        addLanguage("Spanish", "es", "es-ES");
        addLanguage("Italian", "it", "it-IT");
        addLanguage("Portuguese", "pt", "pt-PT");
        addLanguage("Russian", "ru", "ru-RU");
        addLanguage("Dutch", "nl", "nl-NL");
        addLanguage("Greek", "el", "el-GR");
        addLanguage("Polish", "pl", "pl-PL");
        addLanguage("Swedish", "sv", "sv-SE");
        addLanguage("Bengali", "bn", "bn-BD");
        addLanguage("Persian", "fa", "fa-IR");
        addLanguage("Hebrew", "he", "he-IL");
        addLanguage("Ukrainian", "uk", "uk-UA");
        addLanguage("Romanian", "ro", "ro-RO");
        addLanguage("Czech", "cs", "cs-CZ");
        addLanguage("Filipino", "tl", "fil-PH");

        travellerLanguage = findLanguage("ms");
        localLanguage = findLanguage("ja");

        if (travellerLanguage == null) {
            travellerLanguage = findLanguage("en");
        }

        if (localLanguage == null) {
            localLanguage = findLanguage("en");
        }
    }

    private void addLanguage(
            @NonNull String name,
            @NonNull String code,
            @NonNull String speechTag
    ) {
        String supportedCode =
                TranslateLanguage.fromLanguageTag(code);

        if (supportedCode != null) {
            languages.add(
                    new Language(
                            name,
                            supportedCode,
                            speechTag
                    )
            );
        }
    }

    @Nullable
    private Language findLanguage(
            @Nullable String code
    ) {
        if (code == null) {
            return null;
        }

        for (Language language : languages) {
            if (language.code.equals(code)) {
                return language;
            }
        }

        return null;
    }

    private void configureLanguageDropdowns() {
        ArrayAdapter<Language> travellerAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        languages
                );

        ArrayAdapter<Language> localAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        languages
                );

        dropdownTravellerLanguage.setAdapter(
                travellerAdapter
        );

        dropdownLocalLanguage.setAdapter(
                localAdapter
        );

        dropdownTravellerLanguage.setOnItemClickListener(
                (parent, view, position, id) -> {
                    Language selected =
                            (Language) parent.getItemAtPosition(position);

                    changeLanguage(TRAVELLER, selected);
                }
        );

        dropdownLocalLanguage.setOnItemClickListener(
                (parent, view, position, id) -> {
                    Language selected =
                            (Language) parent.getItemAtPosition(position);

                    changeLanguage(LOCAL, selected);
                }
        );
    }

    private void configureListeners() {
        findViewById(R.id.btnVoiceTranslatorBack)
                .setOnClickListener(view -> finish());

        btnSwapVoiceLanguages.setOnClickListener(
                view -> swapLanguages()
        );

        btnClearVoiceConversation.setOnClickListener(
                view -> confirmClearConversation()
        );

        btnShareVoiceConversation.setOnClickListener(
                view -> shareConversation()
        );

        switchVoiceAutoPlay.setOnCheckedChangeListener(
                (button, checked) -> {
                    if (!checked) {
                        stopSpeaking();
                    }

                    updateControls();
                }
        );

        configurePanelListeners(TRAVELLER);
        configurePanelListeners(LOCAL);
    }

    private void configurePanelListeners(int side) {
        ConversationPanel panel = panels[side];

        panel.speakButton.setOnClickListener(
                view -> requestVoiceInput(side)
        );

        panel.translateButton.setOnClickListener(
                view -> translateMessage(side)
        );

        panel.clearButton.setOnClickListener(
                view -> clearPanel(side)
        );

        panel.copyButton.setOnClickListener(
                view -> copyText(panel.translation)
        );

        panel.listenButton.setOnClickListener(
                view -> {
                    if (speaking) {
                        stopSpeaking();
                    } else {
                        speakTranslation(
                                panel.translation,
                                getTargetLanguage(side)
                        );
                    }
                }
        );

        panel.shareButton.setOnClickListener(
                view -> shareText(
                        "TravelMate Translation",
                        panel.translation
                )
        );

        panel.input.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence text,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence text,
                            int start,
                            int before,
                            int count
                    ) {
                        updateCharacterCount(side);

                        if (!restoringState) {
                            clearPanelResult(side);
                            clearError();
                            updateControls();
                        }
                    }

                    @Override
                    public void afterTextChanged(
                            Editable editable
                    ) {
                    }
                }
        );
    }

    private void changeLanguage(
            int side,
            @NonNull Language selected
    ) {
        if (isBusy()) {
            updateLanguageInterface();
            return;
        }

        Language current = getSourceLanguage(side);

        if (current.code.equals(selected.code)) {
            return;
        }

        stopSpeaking();

        if (side == TRAVELLER) {
            travellerLanguage = selected;
        } else {
            localLanguage = selected;
        }

        resetPanelInputs();
        updateLanguageInterface();
        clearError();

        setServiceStatus(
                "Conversation languages updated.",
                R.color.dashboard_success
        );

        updateControls();
    }

    private void swapLanguages() {
        if (isBusy()) {
            return;
        }

        stopSpeaking();

        Language previousTraveller = travellerLanguage;

        travellerLanguage = localLanguage;
        localLanguage = previousTraveller;

        resetPanelInputs();
        updateLanguageInterface();
        clearError();

        setServiceStatus(
                "Conversation languages swapped.",
                R.color.dashboard_success
        );

        updateControls();
    }

    private void updateLanguageInterface() {
        dropdownTravellerLanguage.setText(
                travellerLanguage.name,
                false
        );

        dropdownLocalLanguage.setText(
                localLanguage.name,
                false
        );

        for (int side = 0; side < panels.length; side++) {
            ConversationPanel panel = panels[side];

            Language source = getSourceLanguage(side);
            Language target = getTargetLanguage(side);

            panel.languageLabel.setText(source.name);

            panel.resultLanguage.setText(
                    target.name.toUpperCase(Locale.ROOT)
                            + " TRANSLATION"
            );

            panel.speakButton.setText(
                    "Speak " + source.name
            );

            panel.speakButton.setContentDescription(
                    "Speak " + source.name
                            + " as " + getRoleName(side)
            );

            updateCharacterCount(side);
        }
    }

    private Language getSourceLanguage(int side) {
        return side == TRAVELLER
                ? travellerLanguage
                : localLanguage;
    }

    private Language getTargetLanguage(int side) {
        return side == TRAVELLER
                ? localLanguage
                : travellerLanguage;
    }

    private String getRoleName(int side) {
        return side == TRAVELLER
                ? "Traveller"
                : "Local";
    }

    private boolean isValidSide(int side) {
        return side == TRAVELLER || side == LOCAL;
    }

    private void initialiseSpeechRecognition() {
        try {
            speechAvailable =
                    SpeechRecognizer.isRecognitionAvailable(this);
        } catch (RuntimeException exception) {
            speechAvailable = false;
        }

        if (speechAvailable) {
            setServiceStatus(
                    "Ready. Speak or type a message "
                            + "in either conversation panel.",
                    R.color.dashboard_text_secondary
            );
        } else {
            setServiceStatus(
                    "Speech recognition is unavailable "
                            + "on this device. Manual typing is available.",
                    R.color.dashboard_warning
            );
        }
    }

    private void requestVoiceInput(int side) {
        if (!isActivityValid()
                || !activityResumed
                || !isValidSide(side)) {
            return;
        }

        if (listening && listeningSide == side) {
            cancelRecognition();

            panels[side].listeningStatus.setText(
                    "Listening cancelled. Tap Speak to try again."
            );

            setServiceStatus(
                    "Voice input cancelled.",
                    R.color.dashboard_text_secondary
            );

            updateControls();
            return;
        }

        if (isBusy()) {
            return;
        }

        clearError();
        initialiseSpeechRecognition();

        if (!speechAvailable) {
            showError(
                    "Speech recognition is unavailable. "
                            + "Use manual typing instead."
            );

            updateControls();
            return;
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            stopSpeaking();

            pendingPermissionSide = side;
            requestingPermission = true;

            updateControls();

            try {
                microphonePermissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                );
            } catch (RuntimeException exception) {
                requestingPermission = false;
                pendingPermissionSide = -1;

                showError(
                        "Unable to request microphone permission."
                );

                updateControls();
            }

            return;
        }

        startListening(side);
    }

    private void startListening(int side) {
        if (!isActivityValid()
                || !activityResumed
                || !isValidSide(side)
                || isBusy()) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        stopSpeaking();
        cancelRecognition();
        clearError();

        long generation = ++recognitionGeneration;

        listening = true;
        listeningSide = side;

        ConversationPanel panel = panels[side];

        panel.listeningStatus.setText(
                "Preparing microphone..."
        );

        panel.speakButton.setText("Cancel Listening");

        showProcessing(
                "Preparing microphone",
                "Speak clearly when the microphone is ready."
        );

        setServiceStatus(
                "Preparing " + getRoleName(side)
                        + " voice input...",
                R.color.feature_voice_accent
        );

        updateControls();

        handler.postDelayed(
                () -> {
                    if (!isRecognitionCurrent(generation)) {
                        return;
                    }

                    if (textToSpeech != null
                            && textToSpeech.isSpeaking()) {

                        handleRecognitionFailure(
                                generation,
                                "Audio playback has not stopped. "
                                        + "Tap Speak to try again."
                        );

                        return;
                    }

                    launchSpeechRecognizer(
                            side,
                            generation
                    );
                },
                250L
        );
    }

    private void launchSpeechRecognizer(
            int side,
            long generation
    ) {
        if (!isRecognitionCurrent(generation)) {
            return;
        }

        try {
            speechRecognizer =
                    SpeechRecognizer.createSpeechRecognizer(this);

            speechRecognizer.setRecognitionListener(
                    createRecognitionListener(
                            side,
                            generation
                    )
            );

            Intent recognitionIntent =
                    new Intent(
                            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                    );

            recognitionIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );

            recognitionIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    getSourceLanguage(side).speechTag
            );

            recognitionIntent.putExtra(
                    RecognizerIntent.EXTRA_MAX_RESULTS,
                    3
            );

            recognitionIntent.putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    true
            );

            speechRecognizer.startListening(
                    recognitionIntent
            );

            recognitionTimeout = () -> {
                if (isRecognitionCurrent(generation)) {
                    handleRecognitionFailure(
                            generation,
                            "Listening timed out. Please try again."
                    );
                }
            };

            handler.postDelayed(
                    recognitionTimeout,
                    RECOGNITION_TIMEOUT
            );

        } catch (RuntimeException exception) {
            handleRecognitionFailure(
                    generation,
                    "Unable to start speech recognition. "
                            + "Check microphone access or use manual typing."
            );
        }
    }

    private RecognitionListener createRecognitionListener(
            int side,
            long generation
    ) {
        return new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                panels[side].listeningStatus.setText(
                        "Listening... Speak now."
                );

                showProcessing(
                        "Listening",
                        "Speak in "
                                + getSourceLanguage(side).name
                                + "."
                );
            }

            @Override
            public void onBeginningOfSpeech() {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                panels[side].listeningStatus.setText(
                        "Voice detected..."
                );
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                panels[side].listeningStatus.setText(
                        "Recognising speech..."
                );

                showProcessing(
                        "Recognising speech",
                        "Converting your voice into text."
                );
            }

            @Override
            public void onError(int error) {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                handleRecognitionFailure(
                        generation,
                        getRecognitionErrorMessage(error)
                );
            }

            @Override
            public void onResults(Bundle results) {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                String recognisedText =
                        extractRecognitionText(results);

                cancelRecognition();

                if (recognisedText.isEmpty()) {
                    panels[side].listeningStatus.setText(
                            "No speech recognised."
                    );

                    showError(
                            "No speech was recognised. "
                                    + "Please try again."
                    );

                    updateControls();
                    return;
                }

                panels[side].input.setText(
                        limitText(
                                recognisedText,
                                MAX_INPUT_LENGTH
                        )
                );

                panels[side].listeningStatus.setText(
                        "Speech recognised successfully."
                );

                setServiceStatus(
                        "Speech recognised. Translating message...",
                        R.color.dashboard_success
                );

                updateControls();

                translateMessage(side);
            }

            @Override
            public void onPartialResults(
                    Bundle partialResults
            ) {
                if (!isRecognitionCurrent(generation)) {
                    return;
                }

                String partial =
                        extractRecognitionText(partialResults);

                if (!partial.isEmpty()) {
                    panels[side].listeningStatus.setText(
                            "Listening: " + limitText(partial, 160)
                    );
                }
            }

            @Override
            public void onEvent(
                    int eventType,
                    Bundle params
            ) {
            }
        };
    }

    private String extractRecognitionText(
            @Nullable Bundle results
    ) {
        if (results == null) {
            return "";
        }

        ArrayList<String> matches =
                results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                );

        if (matches == null || matches.isEmpty()) {
            return "";
        }

        for (String match : matches) {
            if (match != null
                    && !match.trim().isEmpty()) {
                return match.trim();
            }
        }

        return "";
    }

    private boolean isRecognitionCurrent(
            long generation
    ) {
        return isActivityValid()
                && activityResumed
                && listening
                && generation == recognitionGeneration;
    }

    private void handleRecognitionFailure(
            long generation,
            @NonNull String message
    ) {
        if (!isRecognitionCurrent(generation)) {
            return;
        }

        int side = listeningSide;

        cancelRecognition();

        if (isValidSide(side)) {
            panels[side].listeningStatus.setText(
                    "Voice input unsuccessful. Try again."
            );
        }

        showError(message);

        setServiceStatus(
                "Manual text input is still available.",
                R.color.dashboard_warning
        );

        updateControls();
    }

    private String getRecognitionErrorMessage(
            int error
    ) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "Microphone audio could not be captured.";

            case SpeechRecognizer.ERROR_CLIENT:
                return "Speech recognition was interrupted. "
                        + "Please try again.";

            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Microphone permission is required.";

            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Speech recognition network error. "
                        + "Check your internet connection.";

            case SpeechRecognizer.ERROR_NO_MATCH:
                return "No matching speech was recognised. "
                        + "Speak clearly and try again.";

            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Speech recognition is busy. "
                        + "Please try again.";

            case SpeechRecognizer.ERROR_SERVER:
                return "Speech recognition service is unavailable.";

            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "No speech was detected.";

            case 12:
            case 13:
                return "The selected speech language is unavailable "
                        + "on this device. Use manual typing instead.";

            default:
                return "Speech recognition failed. "
                        + "Please try again or type your message.";
        }
    }

    private void cancelRecognition() {
        recognitionGeneration++;

        if (recognitionTimeout != null) {
            handler.removeCallbacks(recognitionTimeout);
            recognitionTimeout = null;
        }

        int previousSide = listeningSide;

        listening = false;
        listeningSide = -1;

        if (speechRecognizer != null) {
            try {
                speechRecognizer.cancel();
            } catch (RuntimeException ignored) {
            }

            try {
                speechRecognizer.destroy();
            } catch (RuntimeException ignored) {
            }

            speechRecognizer = null;
        }

        if (isValidSide(previousSide)) {
            panels[previousSide].speakButton.setText(
                    "Speak "
                            + getSourceLanguage(previousSide).name
            );
        }

        if (!translating) {
            hideProcessing();
        }
    }

    private void translateMessage(int side) {
        if (!isActivityValid()
                || !activityResumed
                || !isValidSide(side)
                || isBusy()) {
            return;
        }

        ConversationPanel panel = panels[side];

        String sourceText = getInputText(side);

        if (sourceText.isEmpty()) {
            showError(
                    "Speak or type a message before translating."
            );

            return;
        }

        stopSpeaking();
        clearError();
        clearPanelResult(side);

        Language source = getSourceLanguage(side);
        Language target = getTargetLanguage(side);

        if (source.code.equals(target.code)) {
            completeTranslation(
                    side,
                    source,
                    target,
                    sourceText,
                    sourceText
            );

            return;
        }

        translating = true;

        long generation = ++translationGeneration;

        panel.translationStatus.setText(
                "Preparing translation..."
        );

        showProcessing(
                "Preparing translation",
                "Checking language models for "
                        + source.name
                        + " and "
                        + target.name
                        + "."
        );

        setServiceStatus(
                "Preparing translation engine...",
                R.color.dashboard_info
        );

        updateControls();

        try {
            TranslatorOptions options =
                    new TranslatorOptions.Builder()
                            .setSourceLanguage(source.code)
                            .setTargetLanguage(target.code)
                            .build();

            Translator translator =
                    Translation.getClient(options);

            activeTranslator = translator;

            DownloadConditions conditions =
                    new DownloadConditions.Builder()
                            .build();

            translationTimeout = () -> {
                if (isTranslationCurrent(
                        generation,
                        translator
                )) {
                    handleTranslationFailure(
                            side,
                            "Translation timed out. "
                                    + "Check your connection and try again."
                    );
                }
            };

            handler.postDelayed(
                    translationTimeout,
                    TRANSLATION_TIMEOUT
            );

            showProcessing(
                    "Preparing language models",
                    "The first translation may require "
                            + "an internet download."
            );

            translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener(
                            unused -> {
                                if (!isTranslationCurrent(
                                        generation,
                                        translator
                                )) {
                                    return;
                                }

                                showProcessing(
                                        "Translating message",
                                        source.name
                                                + " to "
                                                + target.name
                                );

                                panel.translationStatus.setText(
                                        "Translating..."
                                );

                                try {
                                    translator.translate(sourceText)
                                            .addOnSuccessListener(
                                                    translatedText -> {
                                                        if (!isTranslationCurrent(
                                                                generation,
                                                                translator
                                                        )) {
                                                            return;
                                                        }

                                                        finishTranslationOperation();

                                                        if (translatedText == null
                                                                || translatedText.trim().isEmpty()) {

                                                            handleTranslationFailure(
                                                                    side,
                                                                    "No translation was returned. "
                                                                            + "Please try again."
                                                            );

                                                            return;
                                                        }

                                                        completeTranslation(
                                                                side,
                                                                source,
                                                                target,
                                                                sourceText,
                                                                translatedText
                                                        );
                                                    }
                                            )
                                            .addOnFailureListener(
                                                    exception -> {
                                                        if (isTranslationCurrent(
                                                                generation,
                                                                translator
                                                        )) {
                                                            handleTranslationFailure(
                                                                    side,
                                                                    "Unable to translate the message. "
                                                                            + "Please try again."
                                                            );
                                                        }
                                                    }
                                            );
                                } catch (RuntimeException exception) {
                                    handleTranslationFailure(
                                            side,
                                            "Unable to process the translation."
                                    );
                                }
                            }
                    )
                    .addOnFailureListener(
                            exception -> {
                                if (isTranslationCurrent(
                                        generation,
                                        translator
                                )) {
                                    handleTranslationFailure(
                                            side,
                                            "Unable to prepare language models. "
                                                    + "Check your internet connection "
                                                    + "and available storage."
                                    );
                                }
                            }
                    );

        } catch (RuntimeException exception) {
            handleTranslationFailure(
                    side,
                    "Unable to initialise the translation engine."
            );
        }
    }

    private boolean isTranslationCurrent(
            long generation,
            @NonNull Translator translator
    ) {
        return isActivityValid()
                && translating
                && generation == translationGeneration
                && activeTranslator == translator;
    }

    private void completeTranslation(
            int side,
            @NonNull Language source,
            @NonNull Language target,
            @NonNull String originalText,
            @NonNull String translatedText
    ) {
        if (!isActivityValid()) {
            return;
        }

        ConversationPanel panel = panels[side];

        panel.translation = translatedText;

        panel.result.setText(translatedText);

        panel.result.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_primary
                )
        );

        panel.translationStatus.setText(
                "Translation completed."
        );

        panel.translationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_success
                )
        );

        addConversationMessage(
                side,
                source,
                target,
                originalText,
                translatedText
        );

        setServiceStatus(
                "Translation completed successfully.",
                R.color.dashboard_success
        );

        clearError();
        hideProcessing();
        updateControls();

        if (switchVoiceAutoPlay.isChecked()
                && activityResumed) {
            speakTranslation(
                    translatedText,
                    target
            );
        }
    }

    private void handleTranslationFailure(
            int side,
            @NonNull String message
    ) {
        finishTranslationOperation();

        ConversationPanel panel = panels[side];

        panel.translationStatus.setText(
                "Translation unsuccessful. Tap Translate to retry."
        );

        panel.translationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_error
                )
        );

        showError(message);

        setServiceStatus(
                "Translation could not be completed.",
                R.color.dashboard_warning
        );

        updateControls();
    }

    private void finishTranslationOperation() {
        translationGeneration++;

        translating = false;

        if (translationTimeout != null) {
            handler.removeCallbacks(translationTimeout);
            translationTimeout = null;
        }

        if (activeTranslator != null) {
            try {
                activeTranslator.close();
            } catch (RuntimeException ignored) {
            }

            activeTranslator = null;
        }

        if (!listening) {
            hideProcessing();
        }
    }

    private void initialiseTextToSpeech() {
        try {
            textToSpeech = new TextToSpeech(
                    getApplicationContext(),
                    status -> handler.post(
                            () -> {
                                if (!isActivityValid()
                                        || textToSpeech == null) {
                                    return;
                                }

                                ttsReady =
                                        status == TextToSpeech.SUCCESS;

                                if (ttsReady) {
                                    configureSpeechOutput();
                                } else {
                                    setServiceStatus(
                                            "Audio playback is unavailable. "
                                                    + "Text translation is still available.",
                                            R.color.dashboard_warning
                                    );
                                }

                                updateControls();
                            }
                    )
            );

        } catch (RuntimeException exception) {
            ttsReady = false;
        }
    }

    private void configureSpeechOutput() {
        if (textToSpeech == null) {
            return;
        }

        textToSpeech.setSpeechRate(0.9f);
        textToSpeech.setPitch(1.0f);

        textToSpeech.setOnUtteranceProgressListener(
                new UtteranceProgressListener() {
                    @Override
                    public void onStart(
                            String utteranceId
                    ) {
                        handler.post(
                                () -> {
                                    if (isUtteranceCurrent(
                                            utteranceId
                                    )) {
                                        setServiceStatus(
                                                "Playing translated audio...",
                                                R.color.feature_voice_accent
                                        );
                                    }
                                }
                        );
                    }

                    @Override
                    public void onDone(
                            String utteranceId
                    ) {
                        handler.post(
                                () -> finishAudioPlayback(
                                        utteranceId,
                                        false
                                )
                        );
                    }

                    @Override
                    public void onError(
                            String utteranceId
                    ) {
                        handler.post(
                                () -> finishAudioPlayback(
                                        utteranceId,
                                        true
                                )
                        );
                    }

                    @Override
                    public void onError(
                            String utteranceId,
                            int errorCode
                    ) {
                        handler.post(
                                () -> finishAudioPlayback(
                                        utteranceId,
                                        true
                                )
                        );
                    }

                    @Override
                    public void onStop(
                            String utteranceId,
                            boolean interrupted
                    ) {
                        handler.post(
                                () -> finishAudioPlayback(
                                        utteranceId,
                                        false
                                )
                        );
                    }
                }
        );
    }

    private void speakTranslation(
            @NonNull String text,
            @NonNull Language language
    ) {
        if (!isActivityValid()
                || !activityResumed
                || listening
                || translating
                || requestingPermission
                || text.trim().isEmpty()) {
            return;
        }

        if (!ttsReady || textToSpeech == null) {
            setServiceStatus(
                    "Audio playback is not ready. "
                            + "You can still read the translated text.",
                    R.color.dashboard_warning
            );

            return;
        }

        stopSpeaking();

        try {
            Locale locale =
                    Locale.forLanguageTag(language.speechTag);

            int languageResult =
                    textToSpeech.setLanguage(locale);

            if (languageResult == TextToSpeech.LANG_MISSING_DATA
                    || languageResult
                    == TextToSpeech.LANG_NOT_SUPPORTED) {

                setServiceStatus(
                        "Audio for "
                                + language.name
                                + " is unavailable. "
                                + "Check the device's text-to-speech settings.",
                        R.color.dashboard_warning
                );

                Toast.makeText(
                        this,
                        "Audio language unavailable.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            int maximumLength =
                    TextToSpeech.getMaxSpeechInputLength();

            String speechText =
                    limitText(text, maximumLength);

            if (speechText.length() < text.length()) {
                Toast.makeText(
                        this,
                        "Audio playback is limited to "
                                + maximumLength
                                + " characters.",
                        Toast.LENGTH_LONG
                ).show();
            }

            activeUtteranceId =
                    "travelmate_voice_" + (++audioGeneration);

            speaking = true;

            int result = textToSpeech.speak(
                    speechText,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    activeUtteranceId
            );

            if (result == TextToSpeech.ERROR) {
                stopSpeaking();

                setServiceStatus(
                        "Unable to play translated audio.",
                        R.color.dashboard_warning
                );

                return;
            }

            String utteranceId = activeUtteranceId;

            audioTimeout = () -> {
                if (isUtteranceCurrent(utteranceId)) {
                    stopSpeaking();

                    setServiceStatus(
                            "Audio playback timed out.",
                            R.color.dashboard_warning
                    );
                }
            };

            handler.postDelayed(
                    audioTimeout,
                    AUDIO_TIMEOUT
            );

            updateControls();

        } catch (RuntimeException exception) {
            stopSpeaking();

            setServiceStatus(
                    "Audio playback could not be started.",
                    R.color.dashboard_warning
            );
        }
    }

    private boolean isUtteranceCurrent(
            @Nullable String utteranceId
    ) {
        return isActivityValid()
                && speaking
                && activeUtteranceId != null
                && activeUtteranceId.equals(utteranceId);
    }

    private void finishAudioPlayback(
            @Nullable String utteranceId,
            boolean failed
    ) {
        if (!isUtteranceCurrent(utteranceId)) {
            return;
        }

        speaking = false;
        activeUtteranceId = null;

        if (audioTimeout != null) {
            handler.removeCallbacks(audioTimeout);
            audioTimeout = null;
        }

        if (failed) {
            setServiceStatus(
                    "Audio playback failed. "
                            + "The translated text is still available.",
                    R.color.dashboard_warning
            );
        } else {
            setServiceStatus(
                    "Ready for the next speaker.",
                    R.color.dashboard_success
            );
        }

        updateControls();
    }

    private void stopSpeaking() {
        audioGeneration++;

        speaking = false;
        activeUtteranceId = null;

        if (audioTimeout != null) {
            handler.removeCallbacks(audioTimeout);
            audioTimeout = null;
        }

        if (textToSpeech != null) {
            try {
                textToSpeech.stop();
            } catch (RuntimeException ignored) {
            }
        }

        if (!destroyed && panels[TRAVELLER] != null) {
            updateControls();
        }
    }

    private void addConversationMessage(
            int side,
            @NonNull Language source,
            @NonNull Language target,
            @NonNull String originalText,
            @NonNull String translatedText
    ) {
        history.add(
                new ConversationMessage(
                        getRoleName(side),
                        source.name,
                        target.name,
                        originalText,
                        translatedText
                )
        );

        while (history.size() > MAX_HISTORY_SIZE) {
            history.remove(0);
        }

        while (history.size() > 1
                && getHistoryCharacterCount()
                > MAX_SAVED_HISTORY_LENGTH) {
            history.remove(0);
        }

        renderHistory();
    }

    private int getHistoryCharacterCount() {
        int count = 0;

        for (ConversationMessage message : history) {
            count += message.originalText.length();
            count += message.translatedText.length();
        }

        return count;
    }

    private void renderHistory() {
        layoutVoiceHistoryMessages.removeAllViews();

        int count = history.size();

        txtVoiceHistoryCount.setText(
                count == 1
                        ? "1 message"
                        : count + " messages"
        );

        layoutVoiceHistoryEmpty.setVisibility(
                count == 0
                        ? View.VISIBLE
                        : View.GONE
        );

        layoutVoiceHistoryMessages.setVisibility(
                count == 0
                        ? View.GONE
                        : View.VISIBLE
        );

        for (ConversationMessage message : history) {
            layoutVoiceHistoryMessages.addView(
                    createHistoryMessageView(message)
            );
        }

        btnShareVoiceConversation.setEnabled(
                count > 0 && !isBusy()
        );
    }

    private View createHistoryMessageView(
            @NonNull ConversationMessage message
    ) {
        boolean traveller =
                "Traveller".equals(message.role);

        LinearLayout container =
                new LinearLayout(this);

        container.setOrientation(
                LinearLayout.VERTICAL
        );

        container.setBackgroundResource(
                R.drawable.bg_location_card
        );

        LinearLayout.LayoutParams containerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        containerParams.bottomMargin = dp(10);

        container.setLayoutParams(containerParams);

        container.setPadding(
                dp(14),
                dp(12),
                dp(14),
                dp(12)
        );

        TextView heading = createHistoryText(
                message.role
                        + "  •  "
                        + message.sourceLanguage
                        + " → "
                        + message.targetLanguage,
                12,
                traveller
                        ? R.color.feature_voice_accent
                        : R.color.dashboard_gold
        );

        heading.setTypeface(
                android.graphics.Typeface.create(
                        "sans-serif-medium",
                        android.graphics.Typeface.NORMAL
                )
        );

        container.addView(heading);

        TextView original = createHistoryText(
                message.originalText,
                14,
                R.color.dashboard_text_primary
        );

        LinearLayout.LayoutParams originalParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        originalParams.topMargin = dp(8);

        original.setLayoutParams(originalParams);
        original.setTextIsSelectable(true);

        container.addView(original);

        View divider = new View(this);

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        dividerParams.topMargin = dp(10);
        dividerParams.bottomMargin = dp(10);

        divider.setLayoutParams(dividerParams);

        divider.setBackgroundColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_divider
                )
        );

        container.addView(divider);

        TextView translated = createHistoryText(
                message.translatedText,
                15,
                R.color.dashboard_text_secondary
        );

        translated.setTextIsSelectable(true);

        container.addView(translated);

        return container;
    }

    private TextView createHistoryText(
            @NonNull String text,
            float textSize,
            int colorRes
    ) {
        TextView textView = new TextView(this);

        textView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        textView.setText(text);
        textView.setTextSize(textSize);

        textView.setTextColor(
                ContextCompat.getColor(
                        this,
                        colorRes
                )
        );

        textView.setLineSpacing(dp(3), 1.0f);

        return textView;
    }

    private void shareConversation() {
        if (history.isEmpty() || isBusy()) {
            return;
        }

        StringBuilder builder =
                new StringBuilder(
                        "TravelMate — Conversation History\n\n"
                );

        for (ConversationMessage message : history) {
            builder.append(message.role)
                    .append(" (")
                    .append(message.sourceLanguage)
                    .append(" → ")
                    .append(message.targetLanguage)
                    .append(")\n")
                    .append(message.originalText)
                    .append("\n\nTranslation:\n")
                    .append(message.translatedText)
                    .append("\n\n");
        }

        shareText(
                "TravelMate Conversation",
                builder.toString().trim()
        );
    }

    private void confirmClearConversation() {
        if (!isActivityValid() || isBusy()) {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Clear Conversation?")
                .setMessage(
                        "All current messages, translations "
                                + "and conversation history will be removed."
                )
                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )
                .setPositiveButton(
                        "Clear",
                        (dialog, which) -> clearConversation()
                )
                .show();
    }

    private void clearConversation() {
        stopSpeaking();
        cancelRecognition();
        finishTranslationOperation();

        history.clear();

        resetPanelInputs();
        renderHistory();
        clearError();

        setServiceStatus(
                "Conversation cleared. Ready for a new message.",
                R.color.dashboard_success
        );

        updateControls();
    }

    private void resetPanelInputs() {
        boolean previousRestoring = restoringState;

        restoringState = true;

        for (int side = 0; side < panels.length; side++) {
            panels[side].input.setText("");

            panels[side].listeningStatus.setText(
                    "Tap the microphone to speak."
            );

            clearPanelResult(side);
            updateCharacterCount(side);
        }

        restoringState = previousRestoring;
    }

    private void clearPanel(int side) {
        if (isBusy()) {
            return;
        }

        stopSpeaking();

        panels[side].input.setText("");

        panels[side].listeningStatus.setText(
                "Tap the microphone to speak."
        );

        clearPanelResult(side);
        clearError();

        updateCharacterCount(side);
        updateControls();
    }

    private void clearPanelResult(int side) {
        ConversationPanel panel = panels[side];

        panel.translation = "";

        panel.result.setText(EMPTY_RESULT);

        panel.result.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_muted
                )
        );

        panel.translationStatus.setText(
                "Waiting for a message."
        );

        panel.translationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_muted
                )
        );
    }

    private void copyText(
            @NonNull String text
    ) {
        if (text.trim().isEmpty()) {
            return;
        }

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        if (clipboard == null) {
            showError("Clipboard is unavailable.");
            return;
        }

        clipboard.setPrimaryClip(
                ClipData.newPlainText(
                        "TravelMate Translation",
                        text
                )
        );

        Toast.makeText(
                this,
                "Translation copied.",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void shareText(
            @NonNull String title,
            @NonNull String text
    ) {
        if (text.trim().isEmpty()) {
            return;
        }

        stopSpeaking();

        Intent intent = new Intent(
                Intent.ACTION_SEND
        );

        intent.setType("text/plain");

        intent.putExtra(
                Intent.EXTRA_SUBJECT,
                title
        );

        intent.putExtra(
                Intent.EXTRA_TEXT,
                text
        );

        try {
            startActivity(
                    Intent.createChooser(
                            intent,
                            title
                    )
            );
        } catch (RuntimeException exception) {
            showError(
                    "No compatible sharing application is available."
            );
        }
    }

    private void updateCharacterCount(int side) {
        ConversationPanel panel = panels[side];

        Editable editable = panel.input.getText();

        int count = editable == null
                ? 0
                : editable.length();

        panel.characterCount.setText(
                String.format(
                        Locale.US,
                        "%,d / %,d characters",
                        count,
                        MAX_INPUT_LENGTH
                )
        );
    }

    private String getInputText(int side) {
        Editable editable =
                panels[side].input.getText();

        return editable == null
                ? ""
                : editable.toString().trim();
    }

    private boolean isBusy() {
        return listening
                || translating
                || requestingPermission;
    }

    private void updateControls() {
        if (destroyed
                || panels[TRAVELLER] == null
                || panels[LOCAL] == null) {
            return;
        }

        boolean busy = isBusy();

        dropdownTravellerLanguage.setEnabled(!busy);
        dropdownLocalLanguage.setEnabled(!busy);

        btnSwapVoiceLanguages.setEnabled(!busy);

        switchVoiceAutoPlay.setEnabled(!busy);

        btnClearVoiceConversation.setEnabled(!busy);

        btnShareVoiceConversation.setEnabled(
                !busy && !history.isEmpty()
        );

        for (int side = 0; side < panels.length; side++) {
            ConversationPanel panel = panels[side];

            boolean hasInput =
                    !getInputText(side).isEmpty();

            boolean hasResult =
                    !panel.translation.isEmpty();

            panel.input.setEnabled(!busy);

            panel.speakButton.setEnabled(
                    speechAvailable
                            && (
                            !busy
                                    || (
                                    listening
                                            && listeningSide == side
                            )
                    )
            );

            panel.translateButton.setEnabled(
                    !busy && hasInput
            );

            panel.clearButton.setEnabled(
                    !busy && (hasInput || hasResult)
            );

            panel.copyButton.setEnabled(
                    !busy && hasResult
            );

            panel.listenButton.setEnabled(
                    !busy && hasResult && ttsReady
            );

            panel.listenButton.setText(
                    speaking ? "Stop" : "Listen"
            );

            panel.shareButton.setEnabled(
                    !busy && hasResult
            );
        }
    }

    private void showProcessing(
            @NonNull String title,
            @NonNull String description
    ) {
        txtVoiceProcessingTitle.setText(title);

        txtVoiceProcessingDescription.setText(
                description
        );

        layoutVoiceProcessing.setVisibility(
                View.VISIBLE
        );
    }

    private void hideProcessing() {
        layoutVoiceProcessing.setVisibility(
                View.GONE
        );
    }

    private void showError(
            @NonNull String message
    ) {
        txtVoiceError.setText(message);
        txtVoiceError.setVisibility(View.VISIBLE);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void clearError() {
        txtVoiceError.setText("");
        txtVoiceError.setVisibility(View.GONE);
    }

    private void setServiceStatus(
            @NonNull String message,
            int colorRes
    ) {
        txtVoiceServiceStatus.setText(message);

        txtVoiceServiceStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        colorRes
                )
        );
    }

    private String limitText(
            @NonNull String text,
            int maximumLength
    ) {
        if (text.length() <= maximumLength) {
            return text;
        }

        int end = maximumLength;

        if (end > 0
                && Character.isHighSurrogate(
                text.charAt(end - 1)
        )) {
            end--;
        }

        return text.substring(0, end);
    }

    private int dp(float value) {
        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    private boolean isActivityValid() {
        return !destroyed
                && !isFinishing()
                && !isDestroyed();
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState
    ) {
        super.onSaveInstanceState(outState);

        outState.putString(
                "traveller_language",
                travellerLanguage.code
        );

        outState.putString(
                "local_language",
                localLanguage.code
        );

        outState.putBoolean(
                "auto_play",
                switchVoiceAutoPlay.isChecked()
        );

        outState.putBoolean(
                "requesting_permission",
                requestingPermission
        );

        outState.putInt(
                "pending_permission_side",
                pendingPermissionSide
        );

        for (int side = 0; side < panels.length; side++) {
            outState.putString(
                    "input_" + side,
                    getInputText(side)
            );

            outState.putString(
                    "translation_" + side,
                    panels[side].translation
            );
        }

        ArrayList<Bundle> savedMessages =
                new ArrayList<>();

        for (ConversationMessage message : history) {
            Bundle item = new Bundle();

            item.putString(
                    "role",
                    message.role
            );

            item.putString(
                    "source_language",
                    message.sourceLanguage
            );

            item.putString(
                    "target_language",
                    message.targetLanguage
            );

            item.putString(
                    "original",
                    message.originalText
            );

            item.putString(
                    "translated",
                    message.translatedText
            );

            savedMessages.add(item);
        }

        outState.putParcelableArrayList(
                "conversation_history",
                savedMessages
        );
    }

    @SuppressWarnings("deprecation")
    private void restoreConversationState(
            @NonNull Bundle state
    ) {
        Language savedTraveller = findLanguage(
                state.getString("traveller_language")
        );

        Language savedLocal = findLanguage(
                state.getString("local_language")
        );

        if (savedTraveller != null) {
            travellerLanguage = savedTraveller;
        }

        if (savedLocal != null) {
            localLanguage = savedLocal;
        }

        switchVoiceAutoPlay.setChecked(
                state.getBoolean("auto_play", true)
        );

        requestingPermission = state.getBoolean(
                "requesting_permission",
                false
        );

        pendingPermissionSide = state.getInt(
                "pending_permission_side",
                -1
        );

        for (int side = 0; side < panels.length; side++) {
            ConversationPanel panel = panels[side];

            panel.input.setText(
                    state.getString(
                            "input_" + side,
                            ""
                    )
            );

            panel.translation = state.getString(
                    "translation_" + side,
                    ""
            );

            if (!panel.translation.isEmpty()) {
                panel.result.setText(
                        panel.translation
                );

                panel.result.setTextColor(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_text_primary
                        )
                );

                panel.translationStatus.setText(
                        "Translation completed."
                );

                panel.translationStatus.setTextColor(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_success
                        )
                );
            } else {
                clearPanelResult(side);
            }

            updateCharacterCount(side);
        }

        ArrayList<Bundle> savedMessages =
                state.getParcelableArrayList(
                        "conversation_history"
                );

        history.clear();

        if (savedMessages != null) {
            for (Bundle item : savedMessages) {
                history.add(
                        new ConversationMessage(
                                item.getString(
                                        "role",
                                        "Traveller"
                                ),
                                item.getString(
                                        "source_language",
                                        ""
                                ),
                                item.getString(
                                        "target_language",
                                        ""
                                ),
                                item.getString(
                                        "original",
                                        ""
                                ),
                                item.getString(
                                        "translated",
                                        ""
                                )
                        )
                );
            }
        }

        while (history.size() > MAX_HISTORY_SIZE) {
            history.remove(0);
        }
    }

    @Override
    protected void onRestoreInstanceState(
            @NonNull Bundle savedInstanceState
    ) {
        restoringState = true;

        super.onRestoreInstanceState(
                savedInstanceState
        );

        restoreConversationState(savedInstanceState);

        updateLanguageInterface();
        renderHistory();

        restoringState = false;

        updateControls();
    }

    @Override
    protected void onResume() {
        super.onResume();

        activityResumed = true;

        initialiseSpeechRecognition();

        updateControls();
    }

    @Override
    protected void onPause() {
        activityResumed = false;

        if (listening) {
            int side = listeningSide;

            cancelRecognition();

            if (isValidSide(side)) {
                panels[side].listeningStatus.setText(
                        "Listening stopped. Tap Speak to continue."
                );
            }
        }

        stopSpeaking();

        updateControls();

        super.onPause();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        activityResumed = false;

        cancelRecognition();
        finishTranslationOperation();
        stopSpeaking();

        handler.removeCallbacksAndMessages(null);

        if (textToSpeech != null) {
            try {
                textToSpeech.shutdown();
            } catch (RuntimeException ignored) {
            }

            textToSpeech = null;
        }

        ttsReady = false;

        super.onDestroy();
    }

    private static final class Language {

        final String name;
        final String code;
        final String speechTag;

        Language(
                @NonNull String name,
                @NonNull String code,
                @NonNull String speechTag
        ) {
            this.name = name;
            this.code = code;
            this.speechTag = speechTag;
        }

        @NonNull
        @Override
        public String toString() {
            return name;
        }
    }

    private static final class ConversationMessage {

        final String role;
        final String sourceLanguage;
        final String targetLanguage;
        final String originalText;
        final String translatedText;

        ConversationMessage(
                @NonNull String role,
                @NonNull String sourceLanguage,
                @NonNull String targetLanguage,
                @NonNull String originalText,
                @NonNull String translatedText
        ) {
            this.role = role;
            this.sourceLanguage = sourceLanguage;
            this.targetLanguage = targetLanguage;
            this.originalText = originalText;
            this.translatedText = translatedText;
        }
    }

    private final class ConversationPanel {

        final TextView languageLabel;
        final TextInputEditText input;
        final TextView characterCount;

        final MaterialButton speakButton;
        final TextView listeningStatus;

        final MaterialButton translateButton;
        final MaterialButton clearButton;

        final TextView resultLanguage;
        final TextView result;

        final MaterialButton copyButton;
        final MaterialButton listenButton;
        final MaterialButton shareButton;

        final TextView translationStatus;

        String translation = "";

        ConversationPanel(
                int languageLabelId,
                int inputId,
                int characterCountId,
                int speakButtonId,
                int listeningStatusId,
                int translateButtonId,
                int clearButtonId,
                int resultLanguageId,
                int resultId,
                int copyButtonId,
                int listenButtonId,
                int shareButtonId,
                int translationStatusId
        ) {
            languageLabel =
                    findViewById(languageLabelId);

            input =
                    findViewById(inputId);

            characterCount =
                    findViewById(characterCountId);

            speakButton =
                    findViewById(speakButtonId);

            listeningStatus =
                    findViewById(listeningStatusId);

            translateButton =
                    findViewById(translateButtonId);

            clearButton =
                    findViewById(clearButtonId);

            resultLanguage =
                    findViewById(resultLanguageId);

            result =
                    findViewById(resultId);

            copyButton =
                    findViewById(copyButtonId);

            listenButton =
                    findViewById(listenButtonId);

            shareButton =
                    findViewById(shareButtonId);

            translationStatus =
                    findViewById(translationStatusId);
        }
    }
}
