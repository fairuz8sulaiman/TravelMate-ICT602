package com.example.travelmatev2;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraTranslatorActivity extends AppCompatActivity {

    private static final String STATE_IMAGE_URI = "image_uri";
    private static final String STATE_CAPTURE_URI = "capture_uri";
    private static final String STATE_CAPTURE_FILE = "capture_file";
    private static final String STATE_IMAGE_FILE = "image_file";
    private static final String STATE_SOURCE_LANGUAGE = "source_language";
    private static final String STATE_TARGET_LANGUAGE = "target_language";
    private static final String STATE_EXTRACTED_TEXT = "extracted_text";
    private static final String STATE_TRANSLATED_TEXT = "translated_text";
    private static final int MAX_TEXT_LENGTH = 10000;

    private final List<LanguageOption> sourceLanguages = new ArrayList<>();
    private final List<LanguageOption> targetLanguages = new ArrayList<>();

    private final ExecutorService imageExecutor =
            Executors.newSingleThreadExecutor();

    private ImageButton btnBack;
    private ImageView imgPreview;

    private View layoutPlaceholder;
    private View layoutProcessing;

    private MaterialButton btnCaptureImage;
    private MaterialButton btnImportImage;
    private MaterialButton btnClearImage;
    private MaterialButton btnSwapLanguages;
    private MaterialButton btnScanImage;
    private MaterialButton btnCopyExtractedText;
    private MaterialButton btnClearExtractedText;
    private MaterialButton btnTranslateText;
    private MaterialButton btnCopyTranslation;
    private MaterialButton btnSpeakTranslation;
    private MaterialButton btnShareTranslation;
    private MaterialButton btnResetTranslator;

    private MaterialAutoCompleteTextView dropdownSourceLanguage;
    private MaterialAutoCompleteTextView dropdownTargetLanguage;

    private TextInputEditText edtExtractedText;

    private TextView txtImageStatus;
    private TextView txtProcessingTitle;
    private TextView txtProcessingDescription;
    private TextView txtError;
    private TextView txtCharacterCount;
    private TextView txtTranslationLanguage;
    private TextView txtTranslatedResult;
    private TextView txtTranslationStatus;

    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<PickVisualMediaRequest> photoPickerLauncher;

    private Uri selectedImageUri;
    private Uri pendingCaptureUri;

    private File pendingCaptureFile;
    private File selectedImageFile;

    private LanguageOption selectedSourceLanguage;
    private LanguageOption selectedTargetLanguage;

    private TextRecognizer activeRecognizer;
    private Translator activeTranslator;
    private TextToSpeech textToSpeech;

    private String translatedText = "";

    private boolean isProcessing = false;
    private boolean isTextToSpeechReady = false;
    private boolean isRestoringState = false;
    private boolean externalRequestPending = false;
    private boolean isDestroyedActivity = false;

    private int operationId = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        setContentView(R.layout.activity_camera_translator);

        initialiseViews();
        applyWindowInsets();
        registerActivityLaunchers();
        initialiseLanguages();
        configureLanguageSelectors();
        configureClickListeners();
        configureTextWatcher();
        configureAccessibility();
        initialiseTextToSpeech();

        if (savedInstanceState != null) {
            restoreTranslatorState(savedInstanceState);
        } else {
            resetTranslator();
        }

        updateButtonStates();
    }

    private void initialiseViews() {
        btnBack = findViewById(R.id.btnCameraTranslatorBack);
        imgPreview = findViewById(R.id.imgCameraPreview);

        layoutPlaceholder = findViewById(R.id.layoutCameraPlaceholder);
        layoutProcessing = findViewById(R.id.layoutCameraProcessing);

        btnCaptureImage = findViewById(R.id.btnCaptureImage);
        btnImportImage = findViewById(R.id.btnImportImage);
        btnClearImage = findViewById(R.id.btnClearImage);
        btnSwapLanguages = findViewById(R.id.btnSwapCameraLanguages);
        btnScanImage = findViewById(R.id.btnScanImage);

        btnCopyExtractedText = findViewById(R.id.btnCopyExtractedText);
        btnClearExtractedText = findViewById(R.id.btnClearExtractedText);
        btnTranslateText = findViewById(R.id.btnTranslateCameraText);

        btnCopyTranslation = findViewById(R.id.btnCopyCameraTranslation);
        btnSpeakTranslation = findViewById(R.id.btnSpeakCameraTranslation);
        btnShareTranslation = findViewById(R.id.btnShareCameraTranslation);
        btnResetTranslator = findViewById(R.id.btnResetCameraTranslator);

        dropdownSourceLanguage =
                findViewById(R.id.dropdownCameraSourceLanguage);

        dropdownTargetLanguage =
                findViewById(R.id.dropdownCameraTargetLanguage);

        edtExtractedText = findViewById(R.id.edtExtractedText);

        txtImageStatus = findViewById(R.id.txtCameraImageStatus);
        txtProcessingTitle = findViewById(R.id.txtCameraProcessingTitle);
        txtProcessingDescription =
                findViewById(R.id.txtCameraProcessingDescription);

        txtError = findViewById(R.id.txtCameraError);
        txtCharacterCount = findViewById(R.id.txtExtractedCharacterCount);
        txtTranslationLanguage =
                findViewById(R.id.txtCameraTranslationLanguage);

        txtTranslatedResult =
                findViewById(R.id.txtCameraTranslatedResult);

        txtTranslationStatus =
                findViewById(R.id.txtCameraTranslationStatus);
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.cameraTranslatorRoot);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets systemInsets = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );

            view.setPadding(
                    systemInsets.left,
                    systemInsets.top,
                    systemInsets.right,
                    systemInsets.bottom
            );

            return WindowInsetsCompat.CONSUMED;
        });

        ViewCompat.requestApplyInsets(root);
    }

    private void configureAccessibility() {
        int[] headingIds = {
                R.id.txtCameraTranslatorTitle,
                R.id.txtImageScannerHeading,
                R.id.txtTranslationSettingsHeading,
                R.id.txtExtractedTextHeading,
                R.id.txtTranslatedTextHeading,
                R.id.txtCameraTipsHeading
        };

        for (int id : headingIds) {
            ViewCompat.setAccessibilityHeading(findViewById(id), true);
        }
    }

    private void registerActivityLaunchers() {
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    externalRequestPending = false;
                    updateButtonStates();

                    if (granted) {
                        launchCamera();
                    } else {
                        showError(
                                "Camera permission was denied. "
                                        + "Enable camera access in Settings "
                                        + "or import an image from Gallery."
                        );
                    }
                }
        );

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    externalRequestPending = false;

                    if (success
                            && pendingCaptureUri != null
                            && pendingCaptureFile != null
                            && pendingCaptureFile.length() > 0) {

                        Uri capturedUri = pendingCaptureUri;
                        File capturedFile = pendingCaptureFile;

                        pendingCaptureUri = null;
                        pendingCaptureFile = null;

                        selectImage(capturedUri, capturedFile);

                    } else {
                        deleteFile(pendingCaptureFile);

                        pendingCaptureUri = null;
                        pendingCaptureFile = null;

                        showToast("Camera capture cancelled.");
                    }

                    updateButtonStates();
                }
        );

        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    externalRequestPending = false;

                    if (uri != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            );
                        } catch (SecurityException ignored) {
                        }

                        selectImage(uri, null);
                    }

                    updateButtonStates();
                }
        );
    }

    private void initialiseLanguages() {
        sourceLanguages.clear();
        targetLanguages.clear();

        addLanguage("English", "en", true);
        addLanguage("Malay", "ms", true);
        addLanguage("Japanese", "ja", true);
        addLanguage("Chinese", "zh", true);
        addLanguage("Indonesian", "id", true);
        addLanguage("French", "fr", true);
        addLanguage("German", "de", true);
        addLanguage("Spanish", "es", true);
        addLanguage("Italian", "it", true);
        addLanguage("Portuguese", "pt", true);
        addLanguage("Dutch", "nl", true);
        addLanguage("Turkish", "tr", true);
        addLanguage("Vietnamese", "vi", true);
        addLanguage("Tagalog", "tl", true);
        addLanguage("Swedish", "sv", true);
        addLanguage("Norwegian", "no", true);
        addLanguage("Danish", "da", true);
        addLanguage("Finnish", "fi", true);
        addLanguage("Polish", "pl", true);
        addLanguage("Romanian", "ro", true);
        addLanguage("Czech", "cs", true);
        addLanguage("Swahili", "sw", true);

        addLanguage("Arabic", "ar", false);
        addLanguage("Korean", "ko", false);
        addLanguage("Thai", "th", false);
        addLanguage("Hindi", "hi", false);
        addLanguage("Tamil", "ta", false);
        addLanguage("Bengali", "bn", false);
        addLanguage("Urdu", "ur", false);
        addLanguage("Persian", "fa", false);
        addLanguage("Russian", "ru", false);
        addLanguage("Greek", "el", false);
        addLanguage("Hebrew", "he", false);
        addLanguage("Ukrainian", "uk", false);
    }

    private void addLanguage(
            @NonNull String name,
            @NonNull String code,
            boolean supportsOcr
    ) {
        String translationCode = TranslateLanguage.fromLanguageTag(code);

        if (translationCode == null) {
            return;
        }

        LanguageOption language =
                new LanguageOption(name, translationCode);

        targetLanguages.add(language);

        if (supportsOcr) {
            sourceLanguages.add(language);
        }
    }

    private void configureLanguageSelectors() {
        ArrayAdapter<LanguageOption> sourceAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        sourceLanguages
                );

        ArrayAdapter<LanguageOption> targetAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        targetLanguages
                );

        dropdownSourceLanguage.setAdapter(sourceAdapter);
        dropdownTargetLanguage.setAdapter(targetAdapter);

        dropdownSourceLanguage.setKeyListener(null);
        dropdownTargetLanguage.setKeyListener(null);

        dropdownSourceLanguage.setOnItemClickListener(
                (parent, view, position, id) -> {
                    LanguageOption language =
                            (LanguageOption) parent.getItemAtPosition(position);

                    if (language != null) {
                        selectedSourceLanguage = language;
                        clearTranslationResult();
                        clearError();
                        updateButtonStates();

                        if (selectedImageUri != null) {
                            txtImageStatus.setText(
                                    "Source language updated. "
                                            + "Scan the image again if needed."
                            );
                        }
                    }
                }
        );

        dropdownTargetLanguage.setOnItemClickListener(
                (parent, view, position, id) -> {
                    LanguageOption language =
                            (LanguageOption) parent.getItemAtPosition(position);

                    if (language != null) {
                        selectedTargetLanguage = language;
                        clearTranslationResult();
                        clearError();
                        updateButtonStates();
                    }
                }
        );

        setDefaultLanguages();
    }

    private void setDefaultLanguages() {
        selectedSourceLanguage = findLanguage(sourceLanguages, "ja");
        selectedTargetLanguage = findLanguage(targetLanguages, "ms");

        if (selectedSourceLanguage == null && !sourceLanguages.isEmpty()) {
            selectedSourceLanguage = sourceLanguages.get(0);
        }

        if (selectedTargetLanguage == null) {
            selectedTargetLanguage = findLanguage(targetLanguages, "en");
        }

        if (selectedTargetLanguage == null && !targetLanguages.isEmpty()) {
            selectedTargetLanguage = targetLanguages.get(0);
        }

        updateLanguageDropdowns();
    }

    @Nullable
    private LanguageOption findLanguage(
            @NonNull List<LanguageOption> languages,
            @Nullable String code
    ) {
        if (code == null) {
            return null;
        }

        for (LanguageOption language : languages) {
            if (language.code.equals(code)) {
                return language;
            }
        }

        return null;
    }

    private void updateLanguageDropdowns() {
        if (selectedSourceLanguage != null) {
            dropdownSourceLanguage.setText(
                    selectedSourceLanguage.name,
                    false
            );
        }

        if (selectedTargetLanguage != null) {
            dropdownTargetLanguage.setText(
                    selectedTargetLanguage.name,
                    false
            );
        }
    }

    private void swapLanguages() {
        if (isProcessing
                || selectedSourceLanguage == null
                || selectedTargetLanguage == null) {
            return;
        }

        LanguageOption newSource = findLanguage(
                sourceLanguages,
                selectedTargetLanguage.code
        );

        LanguageOption newTarget = findLanguage(
                targetLanguages,
                selectedSourceLanguage.code
        );

        if (newSource == null || newTarget == null) {
            showError(
                    "This language cannot be used as an OCR source. "
                            + "Choose a Latin, Chinese or Japanese language."
            );
            return;
        }

        selectedSourceLanguage = newSource;
        selectedTargetLanguage = newTarget;

        updateLanguageDropdowns();

        edtExtractedText.setText("");
        clearTranslationResult();
        clearError();

        if (selectedImageUri != null) {
            txtImageStatus.setText(
                    "Languages swapped. Scan the image again."
            );
        }

        updateButtonStates();
    }

    private void configureClickListeners() {
        btnBack.setOnClickListener(view -> finish());

        btnCaptureImage.setOnClickListener(
                view -> requestCameraAccess()
        );

        btnImportImage.setOnClickListener(
                view -> launchPhotoPicker()
        );

        btnClearImage.setOnClickListener(
                view -> clearSelectedImage()
        );

        btnSwapLanguages.setOnClickListener(
                view -> swapLanguages()
        );

        btnScanImage.setOnClickListener(
                view -> scanSelectedImage()
        );

        btnCopyExtractedText.setOnClickListener(
                view -> copyText("Extracted text", getExtractedText())
        );

        btnClearExtractedText.setOnClickListener(view -> {
            edtExtractedText.setText("");
            clearTranslationResult();
            clearError();
        });

        btnTranslateText.setOnClickListener(
                view -> translateExtractedText()
        );

        btnCopyTranslation.setOnClickListener(
                view -> copyText("Translated text", translatedText)
        );

        btnSpeakTranslation.setOnClickListener(
                view -> speakTranslation()
        );

        btnShareTranslation.setOnClickListener(
                view -> shareTranslation()
        );

        btnResetTranslator.setOnClickListener(
                view -> confirmReset()
        );
    }

    private void configureTextWatcher() {
        edtExtractedText.setFilters(
                new android.text.InputFilter[]{
                        new android.text.InputFilter.LengthFilter(
                                MAX_TEXT_LENGTH
                        )
                }
        );

        edtExtractedText.addTextChangedListener(new TextWatcher() {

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
                updateCharacterCount();

                if (!isRestoringState) {
                    clearTranslationResult();
                }

                updateButtonStates();
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
    }

    private void requestCameraAccess() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        clearError();

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            launchCamera();

        } else {
            externalRequestPending = true;
            updateButtonStates();

            cameraPermissionLauncher.launch(
                    Manifest.permission.CAMERA
            );
        }
    }

    private void launchCamera() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        Intent cameraIntent = new Intent(
                android.provider.MediaStore.ACTION_IMAGE_CAPTURE
        );

        if (cameraIntent.resolveActivity(getPackageManager()) == null) {
            showError(
                    "No compatible camera application is available. "
                            + "Please import an image from Gallery."
            );
            return;
        }

        try {
            File imageDirectory = new File(
                    getCacheDir(),
                    "camera_images"
            );

            if (!imageDirectory.exists()
                    && !imageDirectory.mkdirs()) {
                throw new IOException(
                        "Unable to create image directory."
                );
            }

            deleteFile(pendingCaptureFile);

            pendingCaptureFile = File.createTempFile(
                    "travelmate_",
                    ".jpg",
                    imageDirectory
            );

            pendingCaptureUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pendingCaptureFile
            );

            externalRequestPending = true;
            updateButtonStates();

            cameraLauncher.launch(pendingCaptureUri);

        } catch (Exception exception) {
            externalRequestPending = false;

            deleteFile(pendingCaptureFile);

            pendingCaptureFile = null;
            pendingCaptureUri = null;

            showError(
                    "Unable to open the camera. "
                            + "Please try again or import an image."
            );

            updateButtonStates();
        }
    }

    private void launchPhotoPicker() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        clearError();

        try {
            externalRequestPending = true;
            updateButtonStates();

            photoPickerLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts
                                            .PickVisualMedia
                                            .ImageOnly.INSTANCE
                            )
                            .build()
            );

        } catch (Exception exception) {
            externalRequestPending = false;

            showError(
                    "Unable to open the image picker. Please try again."
            );

            updateButtonStates();
        }
    }

    private void selectImage(
            @NonNull Uri uri,
            @Nullable File imageFile
    ) {
        releaseSelectedImage();

        selectedImageUri = uri;
        selectedImageFile = imageFile;

        clearError();
        edtExtractedText.setText("");
        clearTranslationResult();

        displaySelectedImage();

        txtImageStatus.setText(
                "Image ready. Select the source language and scan."
        );

        updateButtonStates();
    }

    private void displaySelectedImage() {
        if (selectedImageUri == null) {
            imgPreview.setImageDrawable(null);
            imgPreview.setVisibility(View.GONE);
            layoutPlaceholder.setVisibility(View.VISIBLE);
            btnClearImage.setVisibility(View.GONE);
            return;
        }

        try {
            imgPreview.setImageURI(null);
            imgPreview.setImageURI(selectedImageUri);

            if (imgPreview.getDrawable() == null) {
                throw new IOException("Unable to display image.");
            }

            imgPreview.setVisibility(View.VISIBLE);
            layoutPlaceholder.setVisibility(View.GONE);
            btnClearImage.setVisibility(View.VISIBLE);

        } catch (Exception exception) {
            releaseSelectedImage();

            imgPreview.setImageDrawable(null);
            imgPreview.setVisibility(View.GONE);
            layoutPlaceholder.setVisibility(View.VISIBLE);
            btnClearImage.setVisibility(View.GONE);

            showError(
                    "Unable to display the selected image. "
                            + "Please select another image."
            );
        }
    }

    private void clearSelectedImage() {
        if (isProcessing) {
            return;
        }

        releaseSelectedImage();

        imgPreview.setImageDrawable(null);
        imgPreview.setVisibility(View.GONE);
        layoutPlaceholder.setVisibility(View.VISIBLE);
        btnClearImage.setVisibility(View.GONE);

        edtExtractedText.setText("");

        txtImageStatus.setText(
                "Ready to capture or import an image."
        );

        clearTranslationResult();
        clearError();
        updateButtonStates();
    }

    private void releaseSelectedImage() {
        if (selectedImageUri != null && selectedImageFile == null) {
            try {
                getContentResolver().releasePersistableUriPermission(
                        selectedImageUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (SecurityException ignored) {
            }
        }

        deleteFile(selectedImageFile);

        selectedImageFile = null;
        selectedImageUri = null;
    }

    private void scanSelectedImage() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        if (selectedImageUri == null) {
            showError("Capture or import an image first.");
            return;
        }

        if (selectedSourceLanguage == null) {
            showError("Select the source language first.");
            return;
        }

        hideKeyboard();
        clearError();
        clearTranslationResult();

        edtExtractedText.setText("");

        final Uri imageUri = selectedImageUri;
        final String languageCode = selectedSourceLanguage.code;
        final int currentOperation = ++operationId;

        setProcessing(
                true,
                "Scanning image...",
                "Recognizing text using the selected language."
        );

        imageExecutor.execute(() -> {
            try {
                InputImage inputImage = InputImage.fromFilePath(
                        getApplicationContext(),
                        imageUri
                );

                runOnUiThread(() -> {
                    if (isOperationValid(currentOperation)) {
                        recogniseImageText(
                                inputImage,
                                languageCode,
                                currentOperation
                        );
                    }
                });

            } catch (Exception exception) {
                runOnUiThread(() -> {
                    if (isOperationValid(currentOperation)) {
                        finishProcessingWithError(
                                "Unable to read the image. "
                                        + "Try capturing or selecting "
                                        + "another image."
                        );
                    }
                });
            }
        });
    }

    private void recogniseImageText(
            @NonNull InputImage inputImage,
            @NonNull String languageCode,
            int currentOperation
    ) {
        closeActiveRecognizer();

        try {
            activeRecognizer = createTextRecognizer(languageCode);

            activeRecognizer.process(inputImage)
                    .addOnSuccessListener(result -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        closeActiveRecognizer();

                        String recognizedText = result.getText().trim();

                        if (recognizedText.isEmpty()) {
                            finishProcessingWithError(
                                    "No readable text was detected. "
                                            + "Improve lighting, focus or "
                                            + "select the correct language."
                            );
                            return;
                        }

                        boolean truncated =
                                recognizedText.length() > MAX_TEXT_LENGTH;

                        if (truncated) {
                            recognizedText = recognizedText.substring(
                                    0,
                                    MAX_TEXT_LENGTH
                            );
                        }

                        edtExtractedText.setText(recognizedText);

                        txtImageStatus.setText(
                                truncated
                                        ? "Text extracted. Result limited "
                                        + "to 10,000 characters."
                                        : "Text extracted successfully."
                        );

                        txtImageStatus.setTextColor(
                                ContextCompat.getColor(
                                        this,
                                        R.color.dashboard_success
                                )
                        );

                        txtTranslationStatus.setText(
                                "Review the extracted text before translating."
                        );

                        setProcessing(false, "", "");

                        showToast("Text extracted successfully.");
                    })
                    .addOnFailureListener(exception -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        closeActiveRecognizer();

                        finishProcessingWithError(
                                "Text recognition failed. "
                                        + "Please try a clearer image."
                        );
                    });

        } catch (Exception exception) {
            closeActiveRecognizer();

            finishProcessingWithError(
                    "Unable to start text recognition. Please try again."
            );
        }
    }

    @NonNull
    private TextRecognizer createTextRecognizer(
            @NonNull String languageCode
    ) {
        switch (languageCode) {
            case "ja":
                return TextRecognition.getClient(
                        new JapaneseTextRecognizerOptions.Builder()
                                .build()
                );

            case "zh":
                return TextRecognition.getClient(
                        new ChineseTextRecognizerOptions.Builder()
                                .build()
                );

            default:
                return TextRecognition.getClient(
                        TextRecognizerOptions.DEFAULT_OPTIONS
                );
        }
    }

    private void translateExtractedText() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        String sourceText = getExtractedText();

        if (sourceText.isEmpty()) {
            showError("Scan an image or enter text to translate.");
            return;
        }

        if (selectedSourceLanguage == null
                || selectedTargetLanguage == null) {

            showError("Select both source and target languages.");
            return;
        }

        hideKeyboard();
        clearError();
        clearTranslationResult();

        final String sourceCode = selectedSourceLanguage.code;
        final String targetCode = selectedTargetLanguage.code;
        final int currentOperation = ++operationId;

        if (sourceCode.equals(targetCode)) {
            displayTranslation(sourceText);
            return;
        }

        closeActiveTranslator();

        setProcessing(
                true,
                "Preparing translation...",
                "Downloading language models if required. "
                        + "An internet connection may be needed."
        );

        try {
            TranslatorOptions options =
                    new TranslatorOptions.Builder()
                            .setSourceLanguage(sourceCode)
                            .setTargetLanguage(targetCode)
                            .build();

            activeTranslator = Translation.getClient(options);

            final Translator translator = activeTranslator;

            DownloadConditions conditions =
                    new DownloadConditions.Builder().build();

            translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener(unused -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        setProcessing(
                                true,
                                "Translating text...",
                                "Processing the translation on your device."
                        );

                        performTranslation(
                                translator,
                                sourceText,
                                currentOperation
                        );
                    })
                    .addOnFailureListener(exception -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        closeActiveTranslator();

                        finishProcessingWithError(
                                "Unable to prepare the language model. "
                                        + "Check your internet connection "
                                        + "and available storage, then retry."
                        );
                    });

        } catch (Exception exception) {
            closeActiveTranslator();

            finishProcessingWithError(
                    "Unable to initialise the translation engine."
            );
        }
    }

    private void performTranslation(
            @NonNull Translator translator,
            @NonNull String sourceText,
            int currentOperation
    ) {
        try {
            translator.translate(sourceText)
                    .addOnSuccessListener(result -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        closeActiveTranslator();

                        if (result == null || result.trim().isEmpty()) {
                            finishProcessingWithError(
                                    "No translation result was returned."
                            );
                            return;
                        }

                        displayTranslation(result.trim());
                    })
                    .addOnFailureListener(exception -> {
                        if (!isOperationValid(currentOperation)) {
                            return;
                        }

                        closeActiveTranslator();

                        finishProcessingWithError(
                                "Translation failed. Please try again."
                        );
                    });

        } catch (Exception exception) {
            closeActiveTranslator();

            finishProcessingWithError(
                    "Unable to process the translation."
            );
        }
    }

    private void displayTranslation(@NonNull String result) {
        translatedText = result;

        txtTranslatedResult.setText(translatedText);

        txtTranslatedResult.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_primary
                )
        );

        if (selectedSourceLanguage != null
                && selectedTargetLanguage != null) {

            txtTranslationLanguage.setText(
                    selectedSourceLanguage.name
                            + " → "
                            + selectedTargetLanguage.name
            );
        }

        txtTranslationStatus.setText(
                "Translation completed successfully."
        );

        txtTranslationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_success
                )
        );

        setProcessing(false, "", "");
        clearError();
        updateButtonStates();
    }

    private void initialiseTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (isDestroyedActivity) {
                return;
            }

            isTextToSpeechReady =
                    status == TextToSpeech.SUCCESS;

            updateButtonStates();
        });
    }

    private void speakTranslation() {
        if (translatedText.trim().isEmpty()) {
            showToast("No translation available.");
            return;
        }

        if (!isTextToSpeechReady || textToSpeech == null) {
            showError("Text-to-Speech is not available on this device.");
            return;
        }

        if (selectedTargetLanguage == null) {
            showError("Select a target language first.");
            return;
        }

        Locale locale = Locale.forLanguageTag(
                selectedTargetLanguage.code
        );

        int languageStatus = textToSpeech.setLanguage(locale);

        if (languageStatus == TextToSpeech.LANG_MISSING_DATA
                || languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {

            showError(
                    "Speech is not available for this language. "
                            + "Install the required voice data "
                            + "in your device settings."
            );

            return;
        }

        textToSpeech.setSpeechRate(0.9f);
        textToSpeech.setPitch(1.0f);

        int maxLength = TextToSpeech.getMaxSpeechInputLength();

        String speechText = translatedText;

        if (speechText.length() > maxLength) {
            speechText = speechText.substring(0, maxLength);

            showToast(
                    "Reading the first " + maxLength + " characters."
            );
        }

        int result = textToSpeech.speak(
                speechText,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "travelmate_camera_translation"
        );

        if (result == TextToSpeech.ERROR) {
            showError("Unable to play the translated text.");
        }
    }

    private void copyText(
            @NonNull String label,
            @NonNull String text
    ) {
        if (text.trim().isEmpty()) {
            showToast("No text available to copy.");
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
                ClipData.newPlainText(label, text)
        );

        showToast("Text copied to clipboard.");
    }

    private void shareTranslation() {
        if (translatedText.trim().isEmpty()) {
            showToast("No translation available to share.");
            return;
        }

        StringBuilder shareContent = new StringBuilder();

        if (selectedSourceLanguage != null
                && selectedTargetLanguage != null) {

            shareContent.append(selectedSourceLanguage.name)
                    .append(" → ")
                    .append(selectedTargetLanguage.name)
                    .append("\n\n");
        }

        shareContent.append(translatedText)
                .append("\n\nTranslated with TravelMate.");

        Intent shareIntent = new Intent(Intent.ACTION_SEND);

        shareIntent.setType("text/plain");

        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                shareContent.toString()
        );

        try {
            startActivity(
                    Intent.createChooser(
                            shareIntent,
                            "Share Translation"
                    )
            );

        } catch (Exception exception) {
            showError("Unable to share the translation.");
        }
    }

    private void confirmReset() {
        if (isProcessing || externalRequestPending) {
            return;
        }

        boolean hasContent = selectedImageUri != null
                || !getExtractedText().isEmpty()
                || !translatedText.isEmpty();

        if (!hasContent) {
            resetTranslator();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Start New Scan")
                .setMessage(
                        "The current image and translation will be cleared. "
                                + "Do you want to continue?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Start New",
                        (dialog, which) -> resetTranslator()
                )
                .show();
    }

    private void resetTranslator() {
        operationId++;

        closeActiveRecognizer();
        closeActiveTranslator();

        if (textToSpeech != null) {
            textToSpeech.stop();
        }

        releaseSelectedImage();

        deleteFile(pendingCaptureFile);

        pendingCaptureFile = null;
        pendingCaptureUri = null;

        externalRequestPending = false;

        imgPreview.setImageDrawable(null);
        imgPreview.setVisibility(View.GONE);

        layoutPlaceholder.setVisibility(View.VISIBLE);
        btnClearImage.setVisibility(View.GONE);

        edtExtractedText.setText("");

        setDefaultLanguages();
        clearTranslationResult();
        clearError();

        txtImageStatus.setText(
                "Ready to capture or import an image."
        );

        txtImageStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_muted
                )
        );

        setProcessing(false, "", "");

        updateCharacterCount();
        updateButtonStates();

        hideKeyboard();

        View root = findViewById(R.id.cameraTranslatorRoot);

        if (root instanceof android.widget.ScrollView) {
            ((android.widget.ScrollView) root).smoothScrollTo(0, 0);
        }
    }

    private void clearTranslationResult() {
        translatedText = "";

        if (textToSpeech != null) {
            textToSpeech.stop();
        }

        txtTranslatedResult.setText(
                "Translation will appear here..."
        );

        txtTranslatedResult.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_muted
                )
        );

        txtTranslationLanguage.setText(
                "Your translation result"
        );

        txtTranslationStatus.setText(
                "Waiting for text to translate."
        );

        txtTranslationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_muted
                )
        );

        updateButtonStates();
    }

    private void updateCharacterCount() {
        int length = edtExtractedText.getText() == null
                ? 0
                : edtExtractedText.getText().length();

        txtCharacterCount.setText(
                String.format(
                        Locale.getDefault(),
                        "%,d / %,d characters",
                        length,
                        MAX_TEXT_LENGTH
                )
        );
    }

    @NonNull
    private String getExtractedText() {
        Editable editable = edtExtractedText.getText();

        return editable == null
                ? ""
                : editable.toString().trim();
    }

    private void setProcessing(
            boolean processing,
            @NonNull String title,
            @NonNull String description
    ) {
        isProcessing = processing;

        layoutProcessing.setVisibility(
                processing ? View.VISIBLE : View.GONE
        );

        if (processing) {
            txtProcessingTitle.setText(title);
            txtProcessingDescription.setText(description);
        }

        updateButtonStates();
    }

    private void updateButtonStates() {
        if (isDestroyedActivity || btnCaptureImage == null) {
            return;
        }

        boolean available =
                !isProcessing && !externalRequestPending;

        boolean hasImage = selectedImageUri != null;
        boolean hasExtractedText = !getExtractedText().isEmpty();
        boolean hasTranslation = !translatedText.trim().isEmpty();

        btnCaptureImage.setEnabled(available);
        btnImportImage.setEnabled(available);
        btnClearImage.setEnabled(available && hasImage);

        dropdownSourceLanguage.setEnabled(available);
        dropdownTargetLanguage.setEnabled(available);

        btnSwapLanguages.setEnabled(
                available
                        && selectedSourceLanguage != null
                        && selectedTargetLanguage != null
        );

        btnScanImage.setEnabled(
                available
                        && hasImage
                        && selectedSourceLanguage != null
        );

        edtExtractedText.setEnabled(available);

        btnCopyExtractedText.setEnabled(
                available && hasExtractedText
        );

        btnClearExtractedText.setEnabled(
                available && hasExtractedText
        );

        btnTranslateText.setEnabled(
                available
                        && hasExtractedText
                        && selectedSourceLanguage != null
                        && selectedTargetLanguage != null
        );

        btnCopyTranslation.setEnabled(
                available && hasTranslation
        );

        btnSpeakTranslation.setEnabled(
                available
                        && hasTranslation
                        && isTextToSpeechReady
        );

        btnShareTranslation.setEnabled(
                available && hasTranslation
        );

        btnResetTranslator.setEnabled(available);
    }

    private boolean isOperationValid(int currentOperation) {
        return !isDestroyedActivity
                && !isFinishing()
                && !isDestroyed()
                && currentOperation == operationId;
    }

    private void finishProcessingWithError(
            @NonNull String message
    ) {
        setProcessing(false, "", "");
        showError(message);
    }

    private void showError(@NonNull String message) {
        if (isDestroyedActivity || isFinishing()) {
            return;
        }

        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);

        txtTranslationStatus.setText(message);

        txtTranslationStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_error
                )
        );
    }

    private void clearError() {
        txtError.setText("");
        txtError.setVisibility(View.GONE);
    }

    private void showToast(@NonNull String message) {
        if (!isDestroyedActivity && !isFinishing()) {
            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void hideKeyboard() {
        View focusedView = getCurrentFocus();

        if (focusedView == null) {
            return;
        }

        InputMethodManager manager =
                (InputMethodManager) getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (manager != null) {
            manager.hideSoftInputFromWindow(
                    focusedView.getWindowToken(),
                    0
            );
        }

        focusedView.clearFocus();
    }

    private void closeActiveRecognizer() {
        if (activeRecognizer != null) {
            activeRecognizer.close();
            activeRecognizer = null;
        }
    }

    private void closeActiveTranslator() {
        if (activeTranslator != null) {
            activeTranslator.close();
            activeTranslator = null;
        }
    }

    private void deleteFile(@Nullable File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState
    ) {
        super.onSaveInstanceState(outState);

        if (selectedImageUri != null) {
            outState.putString(
                    STATE_IMAGE_URI,
                    selectedImageUri.toString()
            );
        }

        if (pendingCaptureUri != null) {
            outState.putString(
                    STATE_CAPTURE_URI,
                    pendingCaptureUri.toString()
            );
        }

        if (pendingCaptureFile != null) {
            outState.putString(
                    STATE_CAPTURE_FILE,
                    pendingCaptureFile.getAbsolutePath()
            );
        }

        if (selectedImageFile != null) {
            outState.putString(
                    STATE_IMAGE_FILE,
                    selectedImageFile.getAbsolutePath()
            );
        }

        if (selectedSourceLanguage != null) {
            outState.putString(
                    STATE_SOURCE_LANGUAGE,
                    selectedSourceLanguage.code
            );
        }

        if (selectedTargetLanguage != null) {
            outState.putString(
                    STATE_TARGET_LANGUAGE,
                    selectedTargetLanguage.code
            );
        }

        outState.putString(
                STATE_EXTRACTED_TEXT,
                getExtractedText()
        );

        outState.putString(
                STATE_TRANSLATED_TEXT,
                translatedText
        );
    }

    private void restoreTranslatorState(
            @NonNull Bundle savedState
    ) {
        isRestoringState = true;

        String imageUri =
                savedState.getString(STATE_IMAGE_URI);

        String captureUri =
                savedState.getString(STATE_CAPTURE_URI);

        String captureFile =
                savedState.getString(STATE_CAPTURE_FILE);

        String imageFile =
                savedState.getString(STATE_IMAGE_FILE);

        if (imageUri != null) {
            selectedImageUri = Uri.parse(imageUri);
        }

        if (captureUri != null) {
            pendingCaptureUri = Uri.parse(captureUri);
        }

        if (captureFile != null) {
            pendingCaptureFile = new File(captureFile);
        }

        if (imageFile != null) {
            selectedImageFile = new File(imageFile);
        }

        externalRequestPending = pendingCaptureUri != null;

        LanguageOption source = findLanguage(
                sourceLanguages,
                savedState.getString(STATE_SOURCE_LANGUAGE)
        );

        LanguageOption target = findLanguage(
                targetLanguages,
                savedState.getString(STATE_TARGET_LANGUAGE)
        );

        if (source != null) {
            selectedSourceLanguage = source;
        }

        if (target != null) {
            selectedTargetLanguage = target;
        }

        updateLanguageDropdowns();
        displaySelectedImage();

        edtExtractedText.setText(
                savedState.getString(
                        STATE_EXTRACTED_TEXT,
                        ""
                )
        );

        String savedTranslation = savedState.getString(
                STATE_TRANSLATED_TEXT,
                ""
        );

        if (!savedTranslation.isEmpty()) {
            displayTranslation(savedTranslation);
        } else {
            clearTranslationResult();
        }

        if (selectedImageUri != null) {
            txtImageStatus.setText(
                    "Image restored. Ready to scan."
            );
        }

        isRestoringState = false;

        updateCharacterCount();
        updateButtonStates();
    }

    @Override
    protected void onRestoreInstanceState(
            @NonNull Bundle savedInstanceState
    ) {
        isRestoringState = true;

        super.onRestoreInstanceState(savedInstanceState);

        isRestoringState = false;

        updateLanguageDropdowns();
        updateCharacterCount();
        updateButtonStates();
    }

    @Override
    protected void onPause() {
        if (textToSpeech != null) {
            textToSpeech.stop();
        }

        super.onPause();
    }

    @Override
    protected void onDestroy() {
        isDestroyedActivity = true;
        operationId++;

        closeActiveRecognizer();
        closeActiveTranslator();

        imageExecutor.shutdownNow();

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }

        if (isFinishing()) {
            releaseSelectedImage();
            deleteFile(pendingCaptureFile);
        }

        super.onDestroy();
    }

    private static final class LanguageOption {

        private final String name;
        private final String code;

        private LanguageOption(
                @NonNull String name,
                @NonNull String code
        ) {
            this.name = name;
            this.code = code;
        }

        @NonNull
        @Override
        public String toString() {
            return name;
        }
    }
}
