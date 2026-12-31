package com.example.travelmatev2;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DateFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CurrencyConverterActivity extends AppCompatActivity {

    private static final BigDecimal MAX_AMOUNT =
            new BigDecimal("999999999999999");

    private static final MathContext RATE_DISPLAY_CONTEXT =
            new MathContext(8, RoundingMode.HALF_UP);

    private CurrencyRepository repository;
    private CurrencyRepository.RateSnapshot rateSnapshot;

    private String sourceCode = "MYR";
    private String targetCode = "JPY";

    private BigDecimal currentAmount;
    private BigDecimal currentResult;
    private BigDecimal currentRate;

    private boolean loadingRates;
    private boolean updatingFields;
    private boolean destroyed;
    private boolean displayingCachedRates;

    private int requestGeneration;

    private AlertDialog activeDialog;

    private ScrollView root;

    private ImageButton btnCurrencyBack;
    private ImageButton btnRefreshCurrencyRates;

    private View viewCurrencyStatusIndicator;

    private TextView txtCurrencyApiStatus;
    private TextView txtCurrencyLastUpdated;
    private TextView txtCurrencyNextUpdate;
    private TextView txtCurrencyAvailableCount;

    private LinearLayout layoutCurrencyOffline;
    private TextView txtCurrencyOfflineTitle;
    private TextView txtCurrencyOfflineDescription;

    private LinearLayout layoutCurrencyLoading;
    private TextView txtCurrencyLoadingTitle;
    private TextView txtCurrencyLoadingDescription;

    private LinearLayout layoutCurrencyError;
    private TextView txtCurrencyError;
    private MaterialButton btnRetryCurrencyRates;

    private TextInputLayout inputSourceCurrency;
    private TextInputLayout inputTargetCurrency;
    private TextInputLayout inputCurrencyAmount;

    private MaterialAutoCompleteTextView dropdownSourceCurrency;
    private MaterialAutoCompleteTextView dropdownTargetCurrency;

    private TextInputEditText edtCurrencyAmount;

    private TextView txtSourceCurrencyName;
    private TextView txtTargetCurrencyName;
    private TextView txtConvertedAmount;
    private TextView txtCurrencyExchangeRate;
    private TextView txtCurrencyInverseRate;
    private TextView txtCurrencyConversionStatus;

    private MaterialButton btnSwapCurrencies;
    private MaterialButton btnSaveCurrencyConversion;
    private MaterialButton btnCopyCurrencyResult;
    private MaterialButton btnShareCurrencyResult;
    private MaterialButton btnToggleCurrencyFavourite;

    private TextView txtCurrencyFavouritesCount;
    private LinearLayout layoutCurrencyFavouritesEmpty;
    private LinearLayout layoutCurrencyFavouriteItems;
    private MaterialButton btnClearCurrencyFavourites;

    private TextView txtCurrencyHistoryCount;
    private LinearLayout layoutCurrencyHistoryEmpty;
    private LinearLayout layoutCurrencyHistoryItems;
    private MaterialButton btnShareCurrencyHistory;
    private MaterialButton btnClearCurrencyHistory;

    private TextView txtCurrencyApiAttribution;

    private List<CurrencyRepository.CurrencyItem> availableCurrencies;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_currency_converter);

        repository = CurrencyRepository.getInstance(this);

        initialiseViews();
        configureWindow();
        configureAccessibility();
        restoreInitialState(savedInstanceState);
        configureListeners();

        rateSnapshot = repository.getCachedRates();

        if (rateSnapshot != null) {
            applyRateSnapshot(rateSnapshot, true, null);
        } else {
            updateCurrencyLabels();
            clearConversionResult("Waiting for exchange rates.");
            updateControls();
        }

        renderFavourites();
        renderHistory();

        loadExchangeRates(false);
    }

    private void initialiseViews() {
        root = findViewById(R.id.currencyConverterRoot);

        btnCurrencyBack = findViewById(R.id.btnCurrencyBack);
        btnRefreshCurrencyRates =
                findViewById(R.id.btnRefreshCurrencyRates);

        viewCurrencyStatusIndicator =
                findViewById(R.id.viewCurrencyStatusIndicator);

        txtCurrencyApiStatus =
                findViewById(R.id.txtCurrencyApiStatus);

        txtCurrencyLastUpdated =
                findViewById(R.id.txtCurrencyLastUpdated);

        txtCurrencyNextUpdate =
                findViewById(R.id.txtCurrencyNextUpdate);

        txtCurrencyAvailableCount =
                findViewById(R.id.txtCurrencyAvailableCount);

        layoutCurrencyOffline =
                findViewById(R.id.layoutCurrencyOffline);

        txtCurrencyOfflineTitle =
                findViewById(R.id.txtCurrencyOfflineTitle);

        txtCurrencyOfflineDescription =
                findViewById(R.id.txtCurrencyOfflineDescription);

        layoutCurrencyLoading =
                findViewById(R.id.layoutCurrencyLoading);

        txtCurrencyLoadingTitle =
                findViewById(R.id.txtCurrencyLoadingTitle);

        txtCurrencyLoadingDescription =
                findViewById(R.id.txtCurrencyLoadingDescription);

        layoutCurrencyError =
                findViewById(R.id.layoutCurrencyError);

        txtCurrencyError =
                findViewById(R.id.txtCurrencyError);

        btnRetryCurrencyRates =
                findViewById(R.id.btnRetryCurrencyRates);

        inputSourceCurrency =
                findViewById(R.id.inputSourceCurrency);

        inputTargetCurrency =
                findViewById(R.id.inputTargetCurrency);

        inputCurrencyAmount =
                findViewById(R.id.inputCurrencyAmount);

        dropdownSourceCurrency =
                findViewById(R.id.dropdownSourceCurrency);

        dropdownTargetCurrency =
                findViewById(R.id.dropdownTargetCurrency);

        edtCurrencyAmount =
                findViewById(R.id.edtCurrencyAmount);

        txtSourceCurrencyName =
                findViewById(R.id.txtSourceCurrencyName);

        txtTargetCurrencyName =
                findViewById(R.id.txtTargetCurrencyName);

        txtConvertedAmount =
                findViewById(R.id.txtConvertedAmount);

        txtCurrencyExchangeRate =
                findViewById(R.id.txtCurrencyExchangeRate);

        txtCurrencyInverseRate =
                findViewById(R.id.txtCurrencyInverseRate);

        txtCurrencyConversionStatus =
                findViewById(R.id.txtCurrencyConversionStatus);

        btnSwapCurrencies =
                findViewById(R.id.btnSwapCurrencies);

        btnSaveCurrencyConversion =
                findViewById(R.id.btnSaveCurrencyConversion);

        btnCopyCurrencyResult =
                findViewById(R.id.btnCopyCurrencyResult);

        btnShareCurrencyResult =
                findViewById(R.id.btnShareCurrencyResult);

        btnToggleCurrencyFavourite =
                findViewById(R.id.btnToggleCurrencyFavourite);

        txtCurrencyFavouritesCount =
                findViewById(R.id.txtCurrencyFavouritesCount);

        layoutCurrencyFavouritesEmpty =
                findViewById(R.id.layoutCurrencyFavouritesEmpty);

        layoutCurrencyFavouriteItems =
                findViewById(R.id.layoutCurrencyFavouriteItems);

        btnClearCurrencyFavourites =
                findViewById(R.id.btnClearCurrencyFavourites);

        txtCurrencyHistoryCount =
                findViewById(R.id.txtCurrencyHistoryCount);

        layoutCurrencyHistoryEmpty =
                findViewById(R.id.layoutCurrencyHistoryEmpty);

        layoutCurrencyHistoryItems =
                findViewById(R.id.layoutCurrencyHistoryItems);

        btnShareCurrencyHistory =
                findViewById(R.id.btnShareCurrencyHistory);

        btnClearCurrencyHistory =
                findViewById(R.id.btnClearCurrencyHistory);

        txtCurrencyApiAttribution =
                findViewById(R.id.txtCurrencyApiAttribution);
    }

    private void configureWindow() {
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(
                        getWindow(),
                        getWindow().getDecorView()
                );

        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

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
                R.id.txtCurrencyTitle,
                R.id.txtCurrencyConverterHeading,
                R.id.txtCurrencyFavouritesHeading,
                R.id.txtCurrencyHistoryHeading,
                R.id.txtCurrencyInformationHeading
        };

        for (int id : headingIds) {
            ViewCompat.setAccessibilityHeading(
                    findViewById(id),
                    true
            );
        }

        txtCurrencyApiStatus.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtCurrencyConversionStatus.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtCurrencyError.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtCurrencyFavouritesCount.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtCurrencyHistoryCount.setAccessibilityLiveRegion(
                View.ACCESSIBILITY_LIVE_REGION_POLITE
        );

        txtCurrencyApiAttribution.setPaintFlags(
                txtCurrencyApiAttribution.getPaintFlags()
                        | Paint.UNDERLINE_TEXT_FLAG
        );

        txtCurrencyApiAttribution.setContentDescription(
                "Rates By Exchange Rate API. Open provider website."
        );
    }

    private void restoreInitialState(@Nullable Bundle state) {
        CurrencyRepository.CurrencyPair savedPair =
                repository.getSelectedCurrencies();

        sourceCode = validCode(
                savedPair.sourceCode,
                "MYR"
        );

        targetCode = validCode(
                savedPair.targetCode,
                "JPY"
        );

        updatingFields = true;

        if (state != null) {
            sourceCode = validCode(
                    state.getString("source_code"),
                    sourceCode
            );

            targetCode = validCode(
                    state.getString("target_code"),
                    targetCode
            );

            edtCurrencyAmount.setText(
                    state.getString("amount", "100")
            );

        } else {
            edtCurrencyAmount.setText("100");
        }

        updateDropdownText();

        updatingFields = false;
    }

    @NonNull
    private String validCode(
            @Nullable String code,
            @NonNull String fallback
    ) {
        if (code == null) {
            return fallback;
        }

        String normalized =
                code.trim().toUpperCase(Locale.ROOT);

        return normalized.matches("[A-Z]{3}")
                ? normalized
                : fallback;
    }

    private void configureListeners() {
        btnCurrencyBack.setOnClickListener(
                view -> finish()
        );

        btnRefreshCurrencyRates.setOnClickListener(
                view -> loadExchangeRates(true)
        );

        btnRetryCurrencyRates.setOnClickListener(
                view -> loadExchangeRates(true)
        );

        btnSwapCurrencies.setOnClickListener(
                view -> swapCurrencies()
        );

        btnSaveCurrencyConversion.setOnClickListener(
                view -> saveConversion()
        );

        btnCopyCurrencyResult.setOnClickListener(
                view -> copyConversion()
        );

        btnShareCurrencyResult.setOnClickListener(
                view -> shareConversion()
        );

        btnToggleCurrencyFavourite.setOnClickListener(
                view -> toggleFavourite()
        );

        btnClearCurrencyFavourites.setOnClickListener(
                view -> confirmClearFavourites()
        );

        btnClearCurrencyHistory.setOnClickListener(
                view -> confirmClearHistory()
        );

        btnShareCurrencyHistory.setOnClickListener(
                view -> shareHistory()
        );

        txtCurrencyApiAttribution.setOnClickListener(
                view -> openProviderWebsite()
        );

        edtCurrencyAmount.addTextChangedListener(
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
                        if (!updatingFields) {
                            calculateConversion();
                        }
                    }

                    @Override
                    public void afterTextChanged(Editable editable) {
                    }
                }
        );

        configureDropdown(
                dropdownSourceCurrency,
                inputSourceCurrency,
                true
        );

        configureDropdown(
                dropdownTargetCurrency,
                inputTargetCurrency,
                false
        );
    }

    private void configureDropdown(
            @NonNull MaterialAutoCompleteTextView dropdown,
            @NonNull TextInputLayout inputLayout,
            boolean source
    ) {
        dropdown.setThreshold(1);

        dropdown.setOnClickListener(view -> {
            if (rateSnapshot != null) {
                dropdown.selectAll();
                dropdown.showDropDown();
            }
        });

        dropdown.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Object selected =
                            parent.getItemAtPosition(position);

                    if (selected instanceof
                            CurrencyRepository.CurrencyItem) {

                        CurrencyRepository.CurrencyItem currency =
                                (CurrencyRepository.CurrencyItem) selected;

                        applyCurrencySelection(
                                currency.code,
                                source
                        );
                    }
                }
        );

        dropdown.addTextChangedListener(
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
                        if (!updatingFields) {
                            inputLayout.setError(null);
                            calculateConversion();
                        }
                    }

                    @Override
                    public void afterTextChanged(Editable editable) {
                    }
                }
        );

        dropdown.setOnFocusChangeListener(
                (view, hasFocus) -> {
                    if (updatingFields || rateSnapshot == null) {
                        return;
                    }

                    if (hasFocus) {
                        dropdown.selectAll();

                    } else {
                        validateDropdownSelection(
                                dropdown,
                                source
                        );
                    }
                }
        );
    }

    private void validateDropdownSelection(
            @NonNull MaterialAutoCompleteTextView dropdown,
            boolean source
    ) {
        String entered =
                dropdown.getText().toString().trim();

        CurrencyRepository.CurrencyItem match =
                findCurrencyMatch(entered);

        if (match != null) {
            applyCurrencySelection(match.code, source);

        } else {
            updatingFields = true;

            dropdown.setText(
                    currencyDisplayName(
                            source ? sourceCode : targetCode
                    ),
                    false
            );

            updatingFields = false;

            if (!entered.isEmpty()) {
                showToast(
                        "Select a currency from the available list."
                );
            }

            calculateConversion();
        }
    }

    @Nullable
    private CurrencyRepository.CurrencyItem findCurrencyMatch(
            @NonNull String value
    ) {
        if (availableCurrencies == null) {
            return null;
        }

        for (CurrencyRepository.CurrencyItem item
                : availableCurrencies) {

            if (item.code.equalsIgnoreCase(value)
                    || item.name.equalsIgnoreCase(value)
                    || item.toString().equalsIgnoreCase(value)) {

                return item;
            }
        }

        return null;
    }

    private void applyCurrencySelection(
            @NonNull String code,
            boolean source
    ) {
        if (rateSnapshot == null
                || !rateSnapshot.hasCurrency(code)) {
            return;
        }

        if (source) {
            sourceCode = code;
        } else {
            targetCode = code;
        }

        persistSelectedCurrencies();
        updateDropdownText();
        updateCurrencyLabels();
        calculateConversion();
    }

    private void loadExchangeRates(boolean forceRefresh) {
        if (loadingRates || !canInteract()) {
            return;
        }

        hideError();

        loadingRates = true;

        int generation = ++requestGeneration;

        layoutCurrencyLoading.setVisibility(View.VISIBLE);

        txtCurrencyLoadingTitle.setText(
                forceRefresh
                        ? "Checking exchange rates"
                        : "Loading exchange rates"
        );

        txtCurrencyLoadingDescription.setText(
                rateSnapshot == null
                        ? "Retrieving currency data from the provider."
                        : "Saved rates remain available while checking."
        );

        if (rateSnapshot == null) {
            setApiStatus(
                    "Connecting to rate service",
                    R.color.dashboard_warning
            );
        }

        updateControls();

        repository.loadRates(
                forceRefresh,
                new CurrencyRepository.RatesCallback() {

                    @Override
                    public void onSuccess(
                            @NonNull CurrencyRepository.RateSnapshot snapshot,
                            boolean fromCache,
                            @Nullable String notice
                    ) {
                        if (!isCurrentRequest(generation)) {
                            return;
                        }

                        finishLoading();

                        applyRateSnapshot(
                                snapshot,
                                fromCache,
                                notice
                        );

                        renderFavourites();
                        renderHistory();

                        if (forceRefresh) {
                            showToast(
                                    notice != null
                                            ? notice
                                            : fromCache
                                            ? "Saved exchange rates are current."
                                            : "Exchange rates updated."
                            );
                        }
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        if (!isCurrentRequest(generation)) {
                            return;
                        }

                        finishLoading();

                        if (rateSnapshot != null) {
                            applyRateSnapshot(
                                    rateSnapshot,
                                    true,
                                    message
                            );

                        } else {
                            setApiStatus(
                                    "Exchange rates unavailable",
                                    R.color.dashboard_error
                            );

                            clearConversionResult(
                                    "Connect to the internet and try again."
                            );

                            showError(message);
                        }

                        updateControls();
                    }
                }
        );
    }

    private boolean isCurrentRequest(int generation) {
        return canInteract()
                && generation == requestGeneration;
    }

    private void finishLoading() {
        loadingRates = false;
        layoutCurrencyLoading.setVisibility(View.GONE);
    }

    private void applyRateSnapshot(
            @NonNull CurrencyRepository.RateSnapshot snapshot,
            boolean fromCache,
            @Nullable String notice
    ) {
        rateSnapshot = snapshot;
        displayingCachedRates = fromCache;

        availableCurrencies =
                repository.getAvailableCurrencies(snapshot);

        validateSelectedCurrencies();
        configureCurrencyAdapters();

        updateDropdownText();
        updateCurrencyLabels();

        txtCurrencyLastUpdated.setText(
                "Last updated: "
                        + formatDate(snapshot.lastUpdatedAt)
        );

        txtCurrencyNextUpdate.setText(
                "Next update: "
                        + formatDate(snapshot.nextUpdateAt)
        );

        txtCurrencyAvailableCount.setText(
                snapshot.getCurrencyCount()
                        + " currencies available"
        );

        updateRateStatus(notice);
        persistSelectedCurrencies();
        calculateConversion();
    }

    private void validateSelectedCurrencies() {
        if (rateSnapshot == null) {
            return;
        }

        if (!rateSnapshot.hasCurrency(sourceCode)) {
            sourceCode = rateSnapshot.hasCurrency("MYR")
                    ? "MYR"
                    : rateSnapshot.baseCode;
        }

        if (!rateSnapshot.hasCurrency(targetCode)) {
            targetCode = rateSnapshot.hasCurrency("JPY")
                    ? "JPY"
                    : rateSnapshot.baseCode;
        }
    }

    private void configureCurrencyAdapters() {
        if (availableCurrencies == null) {
            return;
        }

        ArrayAdapter<CurrencyRepository.CurrencyItem> sourceAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        availableCurrencies
                );

        ArrayAdapter<CurrencyRepository.CurrencyItem> targetAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        availableCurrencies
                );

        dropdownSourceCurrency.setAdapter(sourceAdapter);
        dropdownTargetCurrency.setAdapter(targetAdapter);
    }

    private void updateRateStatus(@Nullable String notice) {
        if (rateSnapshot == null) {
            return;
        }

        boolean stale = rateSnapshot.isStale();
        boolean connected = hasInternetConnection();

        if (stale) {
            setApiStatus(
                    "Saved rates — update required",
                    R.color.dashboard_warning
            );

        } else if (!connected) {
            setApiStatus(
                    "Offline — using saved rates",
                    R.color.dashboard_warning
            );

        } else if (displayingCachedRates) {
            setApiStatus(
                    "Saved exchange rates",
                    R.color.dashboard_success
            );

        } else {
            setApiStatus(
                    "Exchange rates updated",
                    R.color.dashboard_success
            );
        }

        boolean showCache =
                displayingCachedRates
                        || stale
                        || !connected
                        || notice != null;

        layoutCurrencyOffline.setVisibility(
                showCache ? View.VISIBLE : View.GONE
        );

        if (showCache) {
            txtCurrencyOfflineTitle.setText(
                    stale
                            ? "Exchange rates may be outdated"
                            : !connected
                            ? "Offline mode"
                            : "Saved exchange rates"
            );

            String description;

            if (stale) {
                description =
                        "These rates are older than the provider's "
                                + "scheduled update. Refresh before "
                                + "making a transaction.";

            } else if (!connected) {
                description =
                        "Previously downloaded rates are available "
                                + "without an internet connection.";

            } else {
                description =
                        "Previously downloaded rates are being used. "
                                + "Check the last updated timestamp.";
            }

            if (notice != null && !notice.trim().isEmpty()) {
                description += "\n\n" + notice;
            }

            txtCurrencyOfflineDescription.setText(description);
        }
    }

    private boolean hasInternetConnection() {
        ConnectivityManager manager =
                (ConnectivityManager) getSystemService(
                        Context.CONNECTIVITY_SERVICE
                );

        if (manager == null) {
            return false;
        }

        try {
            Network network = manager.getActiveNetwork();

            if (network == null) {
                return false;
            }

            NetworkCapabilities capabilities =
                    manager.getNetworkCapabilities(network);

            return capabilities != null
                    && capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET
            )
                    && capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_VALIDATED
            );

        } catch (SecurityException exception) {
            return false;
        }
    }

    private void setApiStatus(
            @NonNull String message,
            int colorResource
    ) {
        int color = ContextCompat.getColor(
                this,
                colorResource
        );

        txtCurrencyApiStatus.setText(message);
        txtCurrencyApiStatus.setTextColor(color);

        viewCurrencyStatusIndicator.setBackgroundTintList(
                ColorStateList.valueOf(color)
        );
    }

    private void showError(@NonNull String message) {
        txtCurrencyError.setText(message);
        layoutCurrencyError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        layoutCurrencyError.setVisibility(View.GONE);
    }

    private void updateDropdownText() {
        boolean previousState = updatingFields;

        updatingFields = true;

        dropdownSourceCurrency.setText(
                currencyDisplayName(sourceCode),
                false
        );

        dropdownTargetCurrency.setText(
                currencyDisplayName(targetCode),
                false
        );

        inputSourceCurrency.setError(null);
        inputTargetCurrency.setError(null);

        updatingFields = previousState;
    }

    @NonNull
    private String currencyDisplayName(
            @NonNull String code
    ) {
        return code + " — "
                + repository.getCurrencyName(code);
    }

    private void updateCurrencyLabels() {
        txtSourceCurrencyName.setText(
                repository.getCurrencyName(sourceCode)
                        + " (" + sourceCode + ")"
        );

        txtTargetCurrencyName.setText(
                repository.getCurrencyName(targetCode)
                        + " (" + targetCode + ")"
        );

        inputCurrencyAmount.setPrefixText(
                repository.getCurrencySymbol(sourceCode)
                        + " "
        );
    }

    private void persistSelectedCurrencies() {
        repository.saveSelectedCurrencies(
                sourceCode,
                targetCode
        );
    }

    private boolean hasConfirmedCurrencySelection() {
        String sourceText =
                dropdownSourceCurrency.getText()
                        .toString().trim();

        String targetText =
                dropdownTargetCurrency.getText()
                        .toString().trim();

        return sourceText.equalsIgnoreCase(
                currencyDisplayName(sourceCode)
        ) && targetText.equalsIgnoreCase(
                currencyDisplayName(targetCode)
        );
    }

    @Nullable
    private BigDecimal readAmount() {
        Editable editable = edtCurrencyAmount.getText();

        if (editable == null) {
            return null;
        }

        String raw = editable.toString().trim();

        if (raw.isEmpty()) {
            inputCurrencyAmount.setError(null);
            return null;
        }

        char decimalSeparator =
                DecimalFormatSymbols.getInstance()
                        .getDecimalSeparator();

        StringBuilder normalized = new StringBuilder();

        for (int index = 0; index < raw.length(); index++) {
            char character = raw.charAt(index);

            int digit = Character.digit(character, 10);

            if (digit >= 0) {
                normalized.append(digit);

            } else if (character == '.'
                    || character == decimalSeparator) {

                normalized.append('.');

            } else {
                inputCurrencyAmount.setError(
                        "Enter a valid decimal amount."
                );

                return null;
            }
        }

        String value = normalized.toString();

        if (!value.matches(
                "(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)"
        )) {
            inputCurrencyAmount.setError(
                    "Enter a valid amount."
            );

            return null;
        }

        try {
            BigDecimal amount = new BigDecimal(value);

            if (amount.signum() < 0
                    || amount.compareTo(MAX_AMOUNT) > 0) {

                inputCurrencyAmount.setError(
                        "Amount exceeds the supported limit."
                );

                return null;
            }

            inputCurrencyAmount.setError(null);

            return amount;

        } catch (NumberFormatException exception) {
            inputCurrencyAmount.setError(
                    "Enter a valid amount."
            );

            return null;
        }
    }

    private void calculateConversion() {
        if (updatingFields || destroyed) {
            return;
        }

        currentAmount = null;
        currentResult = null;
        currentRate = null;

        if (rateSnapshot == null) {
            clearConversionResult(
                    "Waiting for exchange rates."
            );

            return;
        }

        if (!hasConfirmedCurrencySelection()) {
            clearConversionResult(
                    "Select a currency from the available list."
            );

            return;
        }

        try {
            BigDecimal rate =
                    repository.getExchangeRate(
                            rateSnapshot,
                            sourceCode,
                            targetCode
                    );

            BigDecimal inverseRate =
                    repository.getExchangeRate(
                            rateSnapshot,
                            targetCode,
                            sourceCode
                    );

            txtCurrencyExchangeRate.setText(
                    "1 " + sourceCode
                            + " = " + formatRate(rate)
                            + " " + targetCode
            );

            txtCurrencyInverseRate.setText(
                    "1 " + targetCode
                            + " = " + formatRate(inverseRate)
                            + " " + sourceCode
            );

            BigDecimal amount = readAmount();

            if (amount == null) {
                txtConvertedAmount.setText("—");

                txtCurrencyConversionStatus.setText(
                        "Enter an amount to convert."
                );

                updateControls();
                return;
            }

            BigDecimal result = repository.convert(
                    amount,
                    sourceCode,
                    targetCode,
                    rateSnapshot
            );

            currentAmount = amount;
            currentRate = rate;
            currentResult = result;

            txtConvertedAmount.setText(
                    formatMoney(result, targetCode)
            );

            txtConvertedAmount.setContentDescription(
                    formatMoney(result, targetCode)
                            + " "
                            + repository.getCurrencyName(targetCode)
            );

            if (rateSnapshot.isStale()) {
                txtCurrencyConversionStatus.setText(
                        "Estimated conversion using older saved rates."
                );

                txtCurrencyConversionStatus.setTextColor(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_warning
                        )
                );

            } else {
                txtCurrencyConversionStatus.setText(
                        "Conversion calculated automatically."
                );

                txtCurrencyConversionStatus.setTextColor(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_text_secondary
                        )
                );
            }

        } catch (IllegalArgumentException | ArithmeticException exception) {
            clearConversionResult(
                    "Conversion is unavailable for this currency pair."
            );

            return;
        }

        updateControls();
    }

    private void clearConversionResult(
            @NonNull String message
    ) {
        currentAmount = null;
        currentResult = null;
        currentRate = null;

        txtConvertedAmount.setText("—");

        txtConvertedAmount.setContentDescription(
                "Conversion result unavailable"
        );

        txtCurrencyExchangeRate.setText(
                "Rate not available"
        );

        txtCurrencyInverseRate.setText(
                "Inverse rate not available"
        );

        txtCurrencyConversionStatus.setText(message);

        txtCurrencyConversionStatus.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_text_secondary
                )
        );

        updateControls();
    }

    private void updateControls() {
        boolean ratesAvailable = rateSnapshot != null;

        boolean confirmedPair =
                ratesAvailable
                        && hasConfirmedCurrencySelection();

        boolean resultAvailable =
                confirmedPair
                        && currentAmount != null
                        && currentResult != null
                        && currentRate != null;

        dropdownSourceCurrency.setEnabled(ratesAvailable);
        dropdownTargetCurrency.setEnabled(ratesAvailable);

        btnSwapCurrencies.setEnabled(confirmedPair);

        btnRefreshCurrencyRates.setEnabled(!loadingRates);
        btnRetryCurrencyRates.setEnabled(!loadingRates);

        btnSaveCurrencyConversion.setEnabled(
                resultAvailable
                        && currentAmount.signum() > 0
        );

        btnCopyCurrencyResult.setEnabled(resultAvailable);
        btnShareCurrencyResult.setEnabled(resultAvailable);

        btnToggleCurrencyFavourite.setEnabled(
                confirmedPair
                        && !sourceCode.equals(targetCode)
        );

        updateFavouriteButton();
    }

    private void swapCurrencies() {
        if (rateSnapshot == null
                || !hasConfirmedCurrencySelection()) {
            return;
        }

        String previousSource = sourceCode;

        sourceCode = targetCode;
        targetCode = previousSource;

        hideKeyboard();

        dropdownSourceCurrency.dismissDropDown();
        dropdownTargetCurrency.dismissDropDown();

        persistSelectedCurrencies();
        updateDropdownText();
        updateCurrencyLabels();
        calculateConversion();
    }

    @NonNull
    private String formatMoney(
            @NonNull BigDecimal amount,
            @NonNull String currencyCode
    ) {
        BigDecimal rounded =
                repository.roundCurrencyAmount(
                        amount,
                        currencyCode
                );

        NumberFormat formatter =
                NumberFormat.getNumberInstance(
                        Locale.getDefault()
                );

        formatter.setGroupingUsed(true);
        formatter.setMinimumFractionDigits(rounded.scale());
        formatter.setMaximumFractionDigits(rounded.scale());

        return formatter.format(rounded);
    }

    @NonNull
    private String formatRate(@NonNull BigDecimal rate) {
        return rate.round(RATE_DISPLAY_CONTEXT)
                .stripTrailingZeros()
                .toPlainString();
    }

    @NonNull
    private String formatDate(long timestamp) {
        if (timestamp <= 0) {
            return "Not available";
        }

        DateFormat formatter =
                DateFormat.getDateTimeInstance(
                        DateFormat.MEDIUM,
                        DateFormat.SHORT,
                        Locale.getDefault()
                );

        return formatter.format(new Date(timestamp));
    }

    private boolean hasValidConversion() {
        return rateSnapshot != null
                && currentAmount != null
                && currentResult != null
                && currentRate != null
                && hasConfirmedCurrencySelection();
    }

    private void saveConversion() {
        if (!hasValidConversion()
                || currentAmount.signum() <= 0) {
            return;
        }

        boolean saved = repository.saveConversion(
                currentAmount,
                currentResult,
                currentRate,
                sourceCode,
                targetCode,
                rateSnapshot.lastUpdatedAt
        );

        if (saved) {
            renderHistory();
            showToast("Conversion saved.");

        } else {
            showToast("Unable to save conversion.");
        }
    }

    @NonNull
    private String buildConversionText() {
        if (!hasValidConversion()) {
            return "";
        }

        StringBuilder text = new StringBuilder();

        text.append("TravelMate Currency Converter")
                .append("\n\n")
                .append(formatMoney(currentAmount, sourceCode))
                .append(" ")
                .append(sourceCode)
                .append(" = ")
                .append(formatMoney(currentResult, targetCode))
                .append(" ")
                .append(targetCode)
                .append("\n\n")
                .append("Exchange rate: 1 ")
                .append(sourceCode)
                .append(" = ")
                .append(formatRate(currentRate))
                .append(" ")
                .append(targetCode)
                .append("\n")
                .append("Rate updated: ")
                .append(formatDate(rateSnapshot.lastUpdatedAt));

        if (rateSnapshot.isStale()) {
            text.append("\nWarning: Rates may be outdated.");
        }

        text.append("\n\n")
                .append("Estimated conversion. Actual rates may vary.")
                .append("\n")
                .append("Rates By Exchange Rate API")
                .append("\n")
                .append(CurrencyRepository.PROVIDER_URL);

        return text.toString();
    }

    private void copyConversion() {
        if (!hasValidConversion()) {
            return;
        }

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        if (clipboard == null) {
            showToast("Clipboard is unavailable.");
            return;
        }

        ClipData clip = ClipData.newPlainText(
                "TravelMate Conversion",
                buildConversionText()
        );

        clipboard.setPrimaryClip(clip);

        showToast("Conversion copied.");
    }

    private void shareConversion() {
        if (!hasValidConversion()) {
            return;
        }

        shareText(
                "Share conversion",
                buildConversionText()
        );
    }

    private void shareText(
            @NonNull String title,
            @NonNull String content
    ) {
        if (!canInteract() || content.trim().isEmpty()) {
            return;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);

        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, content);

        try {
            startActivity(
                    Intent.createChooser(intent, title)
            );

        } catch (ActivityNotFoundException exception) {
            showToast("No compatible sharing app is available.");
        }
    }

    private void toggleFavourite() {
        if (rateSnapshot == null
                || !hasConfirmedCurrencySelection()
                || sourceCode.equals(targetCode)) {
            return;
        }

        CurrencyRepository.FavouriteResult result =
                repository.toggleFavourite(
                        sourceCode,
                        targetCode
                );

        switch (result) {
            case ADDED:
                showToast("Currency pair added to favourites.");
                break;

            case REMOVED:
                showToast("Currency pair removed.");
                break;

            case LIMIT_REACHED:
                showToast("Maximum of 20 favourite pairs reached.");
                break;

            case INVALID_PAIR:
                showToast("Select two different currencies.");
                break;

            default:
                showToast("Unable to update favourites.");
                break;
        }

        renderFavourites();
        updateFavouriteButton();
    }

    private void updateFavouriteButton() {
        boolean favourite =
                repository.isFavourite(
                        sourceCode,
                        targetCode
                );

        btnToggleCurrencyFavourite.setText(
                favourite
                        ? "Remove from Favourites"
                        : "Add to Favourites"
        );

        btnToggleCurrencyFavourite.setContentDescription(
                favourite
                        ? "Remove selected currency pair from favourites"
                        : "Add selected currency pair to favourites"
        );
    }

    private void renderFavourites() {
        List<CurrencyRepository.CurrencyPair> favourites =
                repository.getFavourites();

        layoutCurrencyFavouriteItems.removeAllViews();

        boolean empty = favourites.isEmpty();

        txtCurrencyFavouritesCount.setText(
                favourites.size()
                        + (favourites.size() == 1
                        ? " saved pair"
                        : " saved pairs")
        );

        layoutCurrencyFavouritesEmpty.setVisibility(
                empty ? View.VISIBLE : View.GONE
        );

        layoutCurrencyFavouriteItems.setVisibility(
                empty ? View.GONE : View.VISIBLE
        );

        btnClearCurrencyFavourites.setEnabled(!empty);

        for (CurrencyRepository.CurrencyPair pair : favourites) {
            LinearLayout card = createRecordCard();

            TextView title = createRecordText(
                    pair.sourceCode + " → " + pair.targetCode,
                    17,
                    R.color.dashboard_gold,
                    true
            );

            TextView description = createRecordText(
                    repository.getCurrencyName(pair.sourceCode)
                            + " to "
                            + repository.getCurrencyName(pair.targetCode),
                    12,
                    R.color.dashboard_text_secondary,
                    false
            );

            card.addView(title);
            card.addView(description);

            MaterialButton useButton =
                    createRecordButton("Use Currency Pair");

            useButton.setOnClickListener(
                    view -> applySavedPair(
                            pair.sourceCode,
                            pair.targetCode,
                            null
                    )
            );

            MaterialButton removeButton =
                    createRecordButton("Remove");

            removeButton.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.dashboard_error
                    )
            );

            removeButton.setOnClickListener(view -> {
                if (repository.isFavourite(
                        pair.sourceCode,
                        pair.targetCode
                )) {
                    repository.toggleFavourite(
                            pair.sourceCode,
                            pair.targetCode
                    );
                }

                renderFavourites();
                updateFavouriteButton();
            });

            card.addView(useButton);
            card.addView(removeButton);

            layoutCurrencyFavouriteItems.addView(card);
        }
    }

    private void renderHistory() {
        List<CurrencyRepository.ConversionRecord> history =
                repository.getConversionHistory();

        layoutCurrencyHistoryItems.removeAllViews();

        boolean empty = history.isEmpty();

        txtCurrencyHistoryCount.setText(
                history.size()
                        + (history.size() == 1
                        ? " saved conversion"
                        : " saved conversions")
        );

        layoutCurrencyHistoryEmpty.setVisibility(
                empty ? View.VISIBLE : View.GONE
        );

        layoutCurrencyHistoryItems.setVisibility(
                empty ? View.GONE : View.VISIBLE
        );

        btnClearCurrencyHistory.setEnabled(!empty);
        btnShareCurrencyHistory.setEnabled(!empty);

        for (CurrencyRepository.ConversionRecord record : history) {
            LinearLayout card = createRecordCard();

            TextView pair = createRecordText(
                    record.sourceCode
                            + " → "
                            + record.targetCode,
                    12,
                    R.color.dashboard_text_secondary,
                    true
            );

            TextView original = createRecordText(
                    formatMoney(
                            record.amount,
                            record.sourceCode
                    ) + " " + record.sourceCode,
                    16,
                    R.color.dashboard_text_primary,
                    false
            );

            TextView result = createRecordText(
                    formatMoney(
                            record.convertedAmount,
                            record.targetCode
                    ) + " " + record.targetCode,
                    21,
                    R.color.dashboard_gold,
                    true
            );

            TextView rate = createRecordText(
                    "1 " + record.sourceCode
                            + " = "
                            + formatRate(record.exchangeRate)
                            + " " + record.targetCode,
                    12,
                    R.color.dashboard_text_secondary,
                    false
            );

            TextView savedDate = createRecordText(
                    "Saved: " + formatDate(record.createdAt),
                    11,
                    R.color.dashboard_text_muted,
                    false
            );

            TextView rateDate = createRecordText(
                    "Rate updated: "
                            + formatDate(record.rateUpdatedAt),
                    11,
                    R.color.dashboard_text_muted,
                    false
            );

            card.addView(pair);
            card.addView(original);
            card.addView(result);
            card.addView(rate);
            card.addView(savedDate);
            card.addView(rateDate);

            MaterialButton reuseButton =
                    createRecordButton("Convert Again");

            reuseButton.setOnClickListener(
                    view -> applySavedPair(
                            record.sourceCode,
                            record.targetCode,
                            record.amount
                    )
            );

            card.addView(reuseButton);

            layoutCurrencyHistoryItems.addView(card);
        }
    }

    @NonNull
    private LinearLayout createRecordCard() {
        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setBackgroundResource(
                R.drawable.bg_location_card
        );

        int padding = dp(14);

        card.setPadding(
                padding,
                padding,
                padding,
                padding
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(10);

        card.setLayoutParams(params);

        return card;
    }

    @NonNull
    private TextView createRecordText(
            @NonNull String text,
            int size,
            int colorResource,
            boolean bold
    ) {
        TextView view = new TextView(this);

        view.setText(text);
        view.setTextSize(size);

        view.setTextColor(
                ContextCompat.getColor(
                        this,
                        colorResource
                )
        );

        if (bold) {
            view.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = dp(5);

        view.setLayoutParams(params);

        return view;
    }

    @NonNull
    private MaterialButton createRecordButton(
            @NonNull String label
    ) {
        MaterialButton button =
                new MaterialButton(this);

        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setCornerRadius(dp(10));

        button.setTextColor(
                ContextCompat.getColor(
                        this,
                        R.color.dashboard_gold
                )
        );

        button.setBackgroundTintList(
                ColorStateList.valueOf(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_surface
                        )
                )
        );

        button.setStrokeColor(
                ColorStateList.valueOf(
                        ContextCompat.getColor(
                                this,
                                R.color.dashboard_card_border
                        )
                )
        );

        button.setStrokeWidth(dp(1));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(4);

        button.setLayoutParams(params);

        return button;
    }

    private void applySavedPair(
            @NonNull String source,
            @NonNull String target,
            @Nullable BigDecimal amount
    ) {
        if (rateSnapshot == null) {
            showToast("Exchange rates are not available.");
            return;
        }

        if (!rateSnapshot.hasCurrency(source)
                || !rateSnapshot.hasCurrency(target)) {

            showToast(
                    "This currency pair is no longer available."
            );

            return;
        }

        hideKeyboard();

        updatingFields = true;

        sourceCode = source;
        targetCode = target;

        updateDropdownText();

        if (amount != null) {
            String value =
                    amount.stripTrailingZeros()
                            .toPlainString();

            edtCurrencyAmount.setText(value);
        }

        updatingFields = false;

        persistSelectedCurrencies();
        updateCurrencyLabels();
        calculateConversion();

        root.post(() -> {
            if (canInteract()) {
                root.smoothScrollTo(0, 0);
            }
        });

        if (amount != null) {
            showToast(
                    "Conversion recalculated using available rates."
            );
        }
    }

    private void shareHistory() {
        List<CurrencyRepository.ConversionRecord> history =
                repository.getConversionHistory();

        if (history.isEmpty()) {
            showToast("No conversion history to share.");
            return;
        }

        StringBuilder text = new StringBuilder(
                "TravelMate Conversion History\n\n"
        );

        for (CurrencyRepository.ConversionRecord record : history) {
            text.append(
                            formatMoney(
                                    record.amount,
                                    record.sourceCode
                            )
                    )
                    .append(" ")
                    .append(record.sourceCode)
                    .append(" = ")
                    .append(
                            formatMoney(
                                    record.convertedAmount,
                                    record.targetCode
                            )
                    )
                    .append(" ")
                    .append(record.targetCode)
                    .append("\n")
                    .append("Exchange rate: 1 ")
                    .append(record.sourceCode)
                    .append(" = ")
                    .append(formatRate(record.exchangeRate))
                    .append(" ")
                    .append(record.targetCode)
                    .append("\n")
                    .append("Saved: ")
                    .append(formatDate(record.createdAt))
                    .append("\n")
                    .append("Rate updated: ")
                    .append(formatDate(record.rateUpdatedAt))
                    .append("\n\n");
        }

        text.append("Historical conversions are estimates.")
                .append("\n")
                .append("Rates By Exchange Rate API")
                .append("\n")
                .append(CurrencyRepository.PROVIDER_URL);

        shareText(
                "Share conversion history",
                text.toString()
        );
    }

    private void confirmClearHistory() {
        if (repository.getConversionHistory().isEmpty()) {
            return;
        }

        showConfirmation(
                "Clear Conversion History?",
                "All saved conversions on this device "
                        + "will be removed.",
                () -> {
                    repository.clearConversionHistory();
                    renderHistory();
                    showToast("Conversion history cleared.");
                }
        );
    }

    private void confirmClearFavourites() {
        if (repository.getFavourites().isEmpty()) {
            return;
        }

        showConfirmation(
                "Clear Favourites?",
                "All saved favourite currency pairs "
                        + "on this device will be removed.",
                () -> {
                    repository.clearFavourites();
                    renderFavourites();
                    updateFavouriteButton();
                    showToast("Favourites cleared.");
                }
        );
    }

    private void showConfirmation(
            @NonNull String title,
            @NonNull String message,
            @NonNull Runnable action
    ) {
        if (!canInteract()) {
            return;
        }

        if (activeDialog != null
                && activeDialog.isShowing()) {
            return;
        }

        activeDialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(title)
                        .setMessage(message)
                        .setNegativeButton(
                                "Cancel",
                                (dialog, which) -> dialog.dismiss()
                        )
                        .setPositiveButton(
                                "Clear",
                                (dialog, which) -> {
                                    if (canInteract()) {
                                        action.run();
                                    }
                                }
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
                        this,
                        R.color.dashboard_error
                )
        );
    }

    private void openProviderWebsite() {
        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(CurrencyRepository.PROVIDER_URL)
        );

        try {
            startActivity(intent);

        } catch (ActivityNotFoundException exception) {
            showToast("No compatible browser is available.");
        }
    }

    private void hideKeyboard() {
        View focused = getCurrentFocus();

        if (focused == null) {
            return;
        }

        InputMethodManager manager =
                (InputMethodManager) getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (manager != null) {
            manager.hideSoftInputFromWindow(
                    focused.getWindowToken(),
                    0
            );
        }

        focused.clearFocus();
    }

    private int dp(int value) {
        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    private boolean canInteract() {
        return !destroyed
                && !isFinishing()
                && !isDestroyed();
    }

    private void showToast(@NonNull String message) {
        if (canInteract()) {
            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (repository == null || destroyed) {
            return;
        }

        renderFavourites();
        renderHistory();

        if (rateSnapshot != null) {
            updateRateStatus(null);
            calculateConversion();

            if (rateSnapshot.isStale() && !loadingRates) {
                loadExchangeRates(false);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState
    ) {
        outState.putString(
                "source_code",
                sourceCode
        );

        outState.putString(
                "target_code",
                targetCode
        );

        Editable amount = edtCurrencyAmount.getText();

        outState.putString(
                "amount",
                amount == null
                        ? ""
                        : amount.toString()
        );

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onRestoreInstanceState(
            @NonNull Bundle savedInstanceState
    ) {
        updatingFields = true;

        super.onRestoreInstanceState(savedInstanceState);

        sourceCode = validCode(
                savedInstanceState.getString("source_code"),
                sourceCode
        );

        targetCode = validCode(
                savedInstanceState.getString("target_code"),
                targetCode
        );

        edtCurrencyAmount.setText(
                savedInstanceState.getString("amount", "100")
        );

        validateSelectedCurrencies();
        updateDropdownText();
        updateCurrencyLabels();

        updatingFields = false;

        calculateConversion();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        requestGeneration++;

        if (activeDialog != null) {
            activeDialog.setOnDismissListener(null);
            activeDialog.dismiss();
            activeDialog = null;
        }

        if (dropdownSourceCurrency != null) {
            dropdownSourceCurrency.dismissDropDown();
        }

        if (dropdownTargetCurrency != null) {
            dropdownTargetCurrency.dismissDropDown();
        }

        super.onDestroy();
    }
}
