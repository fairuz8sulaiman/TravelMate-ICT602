package com.example.travelmatev2;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CurrencyRepository {

    public static final String API_URL =
            "https://open.er-api.com/v6/latest/USD";

    public static final String PROVIDER_URL =
            "https://www.exchangerate-api.com";

    public static final String PROVIDER_NAME =
            "ExchangeRate-API";

    private static final String CACHE_PREFERENCES =
            "travelmate_currency_cache";

    private static final String KEY_RATES =
            "exchange_rates";

    private static final String KEY_LAST_ATTEMPT =
            "last_attempt";

    private static final String KEY_RETRY_AFTER =
            "retry_after";

    private static final String KEY_HISTORY =
            "conversion_history";

    private static final String KEY_FAVOURITES =
            "favourite_pairs";

    private static final long REFRESH_INTERVAL =
            60 * 60 * 1000L;

    private static final long RETRY_INTERVAL =
            60 * 1000L;

    private static final long RATE_LIMIT_INTERVAL =
            20 * 60 * 1000L;

    private static final int CONNECTION_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 15000;
    private static final int MAX_RESPONSE_BYTES = 262144;

    private static final int MAX_HISTORY = 30;
    private static final int MAX_FAVOURITES = 20;

    private static final MathContext MATH_CONTEXT =
            MathContext.DECIMAL128;

    private static CurrencyRepository instance;

    private final Context applicationContext;

    private final SharedPreferences cachePreferences;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private CurrencyRepository(@NonNull Context context) {
        applicationContext =
                context.getApplicationContext();

        cachePreferences =
                applicationContext.getSharedPreferences(
                        CACHE_PREFERENCES,
                        Context.MODE_PRIVATE
                );
    }

    public static synchronized CurrencyRepository getInstance(
            @NonNull Context context
    ) {
        if (instance == null) {
            instance = new CurrencyRepository(context);
        }

        return instance;
    }

    public interface RatesCallback {

        void onSuccess(
                @NonNull RateSnapshot snapshot,
                boolean fromCache,
                @Nullable String notice
        );

        void onError(@NonNull String message);
    }

    public void loadRates(
            boolean forceRefresh,
            @NonNull RatesCallback callback
    ) {
        executor.execute(
                () -> loadRatesInternal(
                        forceRefresh,
                        callback
                )
        );
    }

    private void loadRatesInternal(
            boolean forceRefresh,
            @NonNull RatesCallback callback
    ) {
        RateSnapshot cached = getCachedRates();

        long now = System.currentTimeMillis();

        if (!forceRefresh
                && cached != null
                && !cached.isStale()) {

            deliverSuccess(
                    callback,
                    cached,
                    true,
                    null
            );

            return;
        }

        long retryAfter = cachePreferences.getLong(
                KEY_RETRY_AFTER,
                0L
        );

        if (now < retryAfter) {
            deliverFallback(
                    callback,
                    cached,
                    "Please wait before refreshing rates again."
            );

            return;
        }

        long lastAttempt = cachePreferences.getLong(
                KEY_LAST_ATTEMPT,
                0L
        );

        if (cached != null
                && lastAttempt > 0
                && now >= lastAttempt
                && now - lastAttempt < REFRESH_INTERVAL) {

            deliverSuccess(
                    callback,
                    cached,
                    true,
                    "Recently checked rates are being used."
            );

            return;
        }

        cachePreferences.edit()
                .putLong(KEY_LAST_ATTEMPT, now)
                .apply();

        try {
            String response = downloadRates();

            RateSnapshot snapshot =
                    parseRates(response);

            cachePreferences.edit()
                    .putString(KEY_RATES, response)
                    .remove(KEY_RETRY_AFTER)
                    .apply();

            deliverSuccess(
                    callback,
                    snapshot,
                    false,
                    null
            );

        } catch (RateLimitException exception) {
            cachePreferences.edit()
                    .putLong(
                            KEY_RETRY_AFTER,
                            System.currentTimeMillis()
                                    + RATE_LIMIT_INTERVAL
                    )
                    .apply();

            deliverFallback(
                    callback,
                    cached,
                    "Exchange rate service is temporarily limited. "
                            + "Please try again later."
            );

        } catch (IOException exception) {
            saveRetryCooldown();

            deliverFallback(
                    callback,
                    cached,
                    "Unable to connect to the exchange rate service. "
                            + "Check your internet connection."
            );

        } catch (JSONException | IllegalArgumentException exception) {
            saveRetryCooldown();

            deliverFallback(
                    callback,
                    cached,
                    "Invalid exchange rate response. "
                            + "Please try again later."
            );
        }
    }

    private void saveRetryCooldown() {
        cachePreferences.edit()
                .putLong(
                        KEY_RETRY_AFTER,
                        System.currentTimeMillis()
                                + RETRY_INTERVAL
                )
                .apply();
    }

    @NonNull
    private String downloadRates()
            throws IOException {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(API_URL);

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECTION_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            int responseCode =
                    connection.getResponseCode();

            if (responseCode == 429) {
                throw new RateLimitException();
            }

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException(
                        "HTTP " + responseCode
                );
            }

            try (
                    InputStream input =
                            connection.getInputStream();

                    ByteArrayOutputStream output =
                            new ByteArrayOutputStream()
            ) {
                byte[] buffer = new byte[4096];

                int bytesRead;
                int totalBytes = 0;

                while ((bytesRead = input.read(buffer)) != -1) {
                    totalBytes += bytesRead;

                    if (totalBytes > MAX_RESPONSE_BYTES) {
                        throw new IOException(
                                "Response exceeds size limit."
                        );
                    }

                    output.write(
                            buffer,
                            0,
                            bytesRead
                    );
                }

                return new String(
                        output.toByteArray(),
                        StandardCharsets.UTF_8
                );
            }

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    @Nullable
    public RateSnapshot getCachedRates() {
        String cachedJson =
                cachePreferences.getString(
                        KEY_RATES,
                        null
                );

        if (cachedJson == null
                || cachedJson.trim().isEmpty()) {
            return null;
        }

        try {
            return parseRates(cachedJson);

        } catch (JSONException | IllegalArgumentException exception) {
            cachePreferences.edit()
                    .remove(KEY_RATES)
                    .apply();

            return null;
        }
    }

    @NonNull
    private RateSnapshot parseRates(
            @NonNull String response
    ) throws JSONException {

        JSONObject json = new JSONObject(response);

        if (!"success".equals(
                json.optString("result")
        )) {
            throw new JSONException(
                    "Exchange rate request unsuccessful."
            );
        }

        String baseCode =
                normalizeCode(
                        json.getString("base_code")
                );

        if (!"USD".equals(baseCode)) {
            throw new JSONException(
                    "Unexpected base currency."
            );
        }

        long lastUpdate =
                json.getLong("time_last_update_unix");

        long nextUpdate =
                json.getLong("time_next_update_unix");

        if (lastUpdate <= 0
                || nextUpdate <= lastUpdate
                || nextUpdate > Long.MAX_VALUE / 1000L) {

            throw new JSONException(
                    "Invalid exchange rate timestamp."
            );
        }

        JSONObject rawRates =
                json.getJSONObject("rates");

        JSONObject validRates =
                new JSONObject();

        Iterator<String> keys =
                rawRates.keys();

        while (keys.hasNext()) {
            String key = keys.next();

            String code =
                    key.toUpperCase(Locale.ROOT);

            if (!code.matches("[A-Z]{3}")) {
                continue;
            }

            try {
                BigDecimal rate =
                        new BigDecimal(
                                rawRates.getString(key)
                        );

                if (rate.signum() > 0) {
                    validRates.put(
                            code,
                            rate.toPlainString()
                    );
                }

            } catch (NumberFormatException ignored) {
            }
        }

        if (validRates.length() < 2
                || !validRates.has("USD")
                || !validRates.has("MYR")
                || !validRates.has("JPY")) {

            throw new JSONException(
                    "Required currency rates are missing."
            );
        }

        BigDecimal usdRate =
                new BigDecimal(
                        validRates.getString("USD")
                );

        if (usdRate.compareTo(BigDecimal.ONE) != 0) {
            throw new JSONException(
                    "Invalid reference currency rate."
            );
        }

        return new RateSnapshot(
                baseCode,
                lastUpdate * 1000L,
                nextUpdate * 1000L,
                validRates
        );
    }

    private void deliverFallback(
            @NonNull RatesCallback callback,
            @Nullable RateSnapshot cached,
            @NonNull String message
    ) {
        if (cached != null) {
            deliverSuccess(
                    callback,
                    cached,
                    true,
                    message + " Using saved exchange rates."
            );

        } else {
            mainHandler.post(
                    () -> callback.onError(
                            message
                                    + " No saved rates are available."
                    )
            );
        }
    }

    private void deliverSuccess(
            @NonNull RatesCallback callback,
            @NonNull RateSnapshot snapshot,
            boolean fromCache,
            @Nullable String notice
    ) {
        mainHandler.post(
                () -> callback.onSuccess(
                        snapshot,
                        fromCache,
                        notice
                )
        );
    }

    @NonNull
    public BigDecimal getExchangeRate(
            @NonNull RateSnapshot snapshot,
            @NonNull String sourceCode,
            @NonNull String targetCode
    ) {
        BigDecimal sourceRate =
                snapshot.getRate(sourceCode);

        BigDecimal targetRate =
                snapshot.getRate(targetCode);

        if (sourceRate == null
                || targetRate == null
                || sourceRate.signum() <= 0
                || targetRate.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Currency rate is unavailable."
            );
        }

        return targetRate.divide(
                sourceRate,
                MATH_CONTEXT
        );
    }

    @NonNull
    public BigDecimal convert(
            @NonNull BigDecimal amount,
            @NonNull String sourceCode,
            @NonNull String targetCode,
            @NonNull RateSnapshot snapshot
    ) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Amount cannot be negative."
            );
        }

        BigDecimal exchangeRate =
                getExchangeRate(
                        snapshot,
                        sourceCode,
                        targetCode
                );

        return amount.multiply(
                exchangeRate,
                MATH_CONTEXT
        );
    }

    @NonNull
    public BigDecimal roundCurrencyAmount(
            @NonNull BigDecimal amount,
            @NonNull String currencyCode
    ) {
        int fractionDigits = 2;

        try {
            Currency currency =
                    Currency.getInstance(
                            normalizeCode(currencyCode)
                    );

            int digits =
                    currency.getDefaultFractionDigits();

            if (digits >= 0 && digits <= 4) {
                fractionDigits = digits;
            }

        } catch (IllegalArgumentException ignored) {
        }

        return amount.setScale(
                fractionDigits,
                RoundingMode.HALF_UP
        );
    }

    @NonNull
    public List<CurrencyItem> getAvailableCurrencies(
            @NonNull RateSnapshot snapshot
    ) {
        List<CurrencyItem> currencies =
                new ArrayList<>();

        for (String code : snapshot.getCurrencyCodes()) {
            currencies.add(
                    new CurrencyItem(
                            code,
                            getCurrencyName(code)
                    )
            );
        }

        Collections.sort(
                currencies,
                (first, second) ->
                        first.code.compareTo(second.code)
        );

        return currencies;
    }

    @NonNull
    public String getCurrencyName(
            @NonNull String currencyCode
    ) {
        String code = normalizeCode(currencyCode);

        try {
            return Currency.getInstance(code)
                    .getDisplayName(Locale.ENGLISH);

        } catch (IllegalArgumentException exception) {
            return code;
        }
    }

    @NonNull
    public String getCurrencySymbol(
            @NonNull String currencyCode
    ) {
        String code = normalizeCode(currencyCode);

        try {
            return Currency.getInstance(code)
                    .getSymbol(Locale.US);

        } catch (IllegalArgumentException exception) {
            return code;
        }
    }

    @NonNull
    private SharedPreferences getUserPreferences() {
        FirebaseUser user =
                FirebaseAuth.getInstance()
                        .getCurrentUser();

        String userId =
                user == null
                        ? "guest"
                        : user.getUid();

        return applicationContext.getSharedPreferences(
                "travelmate_currency_user_" + userId,
                Context.MODE_PRIVATE
        );
    }

    public synchronized boolean saveConversion(
            @NonNull BigDecimal amount,
            @NonNull BigDecimal convertedAmount,
            @NonNull BigDecimal exchangeRate,
            @NonNull String sourceCode,
            @NonNull String targetCode,
            long rateUpdatedAt
    ) {
        if (amount.signum() <= 0
                || convertedAmount.signum() < 0
                || exchangeRate.signum() <= 0) {

            return false;
        }

        SharedPreferences preferences =
                getUserPreferences();

        JSONArray existing =
                readArray(
                        preferences,
                        KEY_HISTORY
                );

        try {
            JSONObject item = new JSONObject();

            item.put(
                    "source_code",
                    normalizeCode(sourceCode)
            );

            item.put(
                    "target_code",
                    normalizeCode(targetCode)
            );

            item.put(
                    "amount",
                    amount.toPlainString()
            );

            item.put(
                    "converted_amount",
                    convertedAmount.toPlainString()
            );

            item.put(
                    "exchange_rate",
                    exchangeRate.toPlainString()
            );

            item.put(
                    "rate_updated_at",
                    rateUpdatedAt
            );

            item.put(
                    "created_at",
                    System.currentTimeMillis()
            );

            JSONObject latest =
                    existing.optJSONObject(0);

            if (latest != null
                    && isSameConversion(latest, item)) {

                return true;
            }

            JSONArray updated =
                    new JSONArray();

            updated.put(item);

            for (int index = 0;
                 index < existing.length()
                         && updated.length() < MAX_HISTORY;
                 index++) {

                JSONObject previous =
                        existing.optJSONObject(index);

                if (previous != null) {
                    updated.put(previous);
                }
            }

            preferences.edit()
                    .putString(
                            KEY_HISTORY,
                            updated.toString()
                    )
                    .apply();

            return true;

        } catch (JSONException exception) {
            return false;
        }
    }

    private boolean isSameConversion(
            @NonNull JSONObject first,
            @NonNull JSONObject second
    ) {
        try {
            return first.getString("source_code")
                    .equals(
                            second.getString("source_code")
                    )
                    && first.getString("target_code")
                    .equals(
                            second.getString("target_code")
                    )
                    && new BigDecimal(
                    first.getString("amount")
            ).compareTo(
                    new BigDecimal(
                            second.getString("amount")
                    )
            ) == 0
                    && new BigDecimal(
                    first.getString("exchange_rate")
            ).compareTo(
                    new BigDecimal(
                            second.getString("exchange_rate")
                    )
            ) == 0
                    && first.getLong("rate_updated_at")
                    == second.getLong("rate_updated_at");

        } catch (JSONException | NumberFormatException exception) {
            return false;
        }
    }

    @NonNull
    public synchronized List<ConversionRecord>
    getConversionHistory() {

        JSONArray array =
                readArray(
                        getUserPreferences(),
                        KEY_HISTORY
                );

        List<ConversionRecord> history =
                new ArrayList<>();

        for (int index = 0;
             index < array.length()
                     && history.size() < MAX_HISTORY;
             index++) {

            JSONObject item =
                    array.optJSONObject(index);

            if (item == null) {
                continue;
            }

            try {
                history.add(
                        new ConversionRecord(
                                normalizeCode(
                                        item.getString("source_code")
                                ),
                                normalizeCode(
                                        item.getString("target_code")
                                ),
                                new BigDecimal(
                                        item.getString("amount")
                                ),
                                new BigDecimal(
                                        item.getString("converted_amount")
                                ),
                                new BigDecimal(
                                        item.getString("exchange_rate")
                                ),
                                item.getLong("rate_updated_at"),
                                item.getLong("created_at")
                        )
                );

            } catch (JSONException | IllegalArgumentException ignored) {
            }
        }

        return history;
    }

    public synchronized void clearConversionHistory() {
        getUserPreferences().edit()
                .remove(KEY_HISTORY)
                .apply();
    }

    public enum FavouriteResult {
        ADDED,
        REMOVED,
        LIMIT_REACHED,
        INVALID_PAIR,
        FAILED
    }

    public synchronized FavouriteResult toggleFavourite(
            @NonNull String sourceCode,
            @NonNull String targetCode
    ) {
        String source = normalizeCode(sourceCode);
        String target = normalizeCode(targetCode);

        if (source.equals(target)) {
            return FavouriteResult.INVALID_PAIR;
        }

        SharedPreferences preferences =
                getUserPreferences();

        JSONArray existing =
                readArray(
                        preferences,
                        KEY_FAVOURITES
                );

        JSONArray updated =
                new JSONArray();

        boolean removed = false;

        for (int index = 0;
             index < existing.length();
             index++) {

            JSONObject item =
                    existing.optJSONObject(index);

            if (item == null) {
                continue;
            }

            if (source.equals(
                    item.optString("source_code")
            ) && target.equals(
                    item.optString("target_code")
            )) {
                removed = true;

            } else {
                updated.put(item);
            }
        }

        if (!removed) {
            if (updated.length() >= MAX_FAVOURITES) {
                return FavouriteResult.LIMIT_REACHED;
            }

            try {
                JSONObject item =
                        new JSONObject();

                item.put("source_code", source);
                item.put("target_code", target);

                item.put(
                        "created_at",
                        System.currentTimeMillis()
                );

                updated.put(item);

            } catch (JSONException exception) {
                return FavouriteResult.FAILED;
            }
        }

        preferences.edit()
                .putString(
                        KEY_FAVOURITES,
                        updated.toString()
                )
                .apply();

        return removed
                ? FavouriteResult.REMOVED
                : FavouriteResult.ADDED;
    }

    public synchronized boolean isFavourite(
            @NonNull String sourceCode,
            @NonNull String targetCode
    ) {
        String source = normalizeCode(sourceCode);
        String target = normalizeCode(targetCode);

        for (CurrencyPair pair : getFavourites()) {
            if (source.equals(pair.sourceCode)
                    && target.equals(pair.targetCode)) {

                return true;
            }
        }

        return false;
    }

    @NonNull
    public synchronized List<CurrencyPair> getFavourites() {
        JSONArray array =
                readArray(
                        getUserPreferences(),
                        KEY_FAVOURITES
                );

        List<CurrencyPair> favourites =
                new ArrayList<>();

        for (int index = 0;
             index < array.length()
                     && favourites.size() < MAX_FAVOURITES;
             index++) {

            JSONObject item =
                    array.optJSONObject(index);

            if (item == null) {
                continue;
            }

            try {
                favourites.add(
                        new CurrencyPair(
                                normalizeCode(
                                        item.getString("source_code")
                                ),
                                normalizeCode(
                                        item.getString("target_code")
                                ),
                                item.optLong("created_at", 0L)
                        )
                );

            } catch (JSONException | IllegalArgumentException ignored) {
            }
        }

        return favourites;
    }

    public synchronized void clearFavourites() {
        getUserPreferences().edit()
                .remove(KEY_FAVOURITES)
                .apply();
    }

    public synchronized void saveSelectedCurrencies(
            @NonNull String sourceCode,
            @NonNull String targetCode
    ) {
        getUserPreferences().edit()
                .putString(
                        "selected_source",
                        normalizeCode(sourceCode)
                )
                .putString(
                        "selected_target",
                        normalizeCode(targetCode)
                )
                .apply();
    }

    @NonNull
    public synchronized CurrencyPair getSelectedCurrencies() {
        SharedPreferences preferences =
                getUserPreferences();

        return new CurrencyPair(
                preferences.getString(
                        "selected_source",
                        "MYR"
                ),
                preferences.getString(
                        "selected_target",
                        "JPY"
                ),
                0L
        );
    }

    @NonNull
    private JSONArray readArray(
            @NonNull SharedPreferences preferences,
            @NonNull String key
    ) {
        String value =
                preferences.getString(key, "[]");

        try {
            return new JSONArray(value);

        } catch (JSONException exception) {
            preferences.edit()
                    .remove(key)
                    .apply();

            return new JSONArray();
        }
    }

    @NonNull
    private static String normalizeCode(
            @NonNull String code
    ) {
        String normalized =
                code.trim().toUpperCase(Locale.ROOT);

        if (!normalized.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "Invalid currency code."
            );
        }

        return normalized;
    }

    public static final class RateSnapshot {

        public final String baseCode;
        public final long lastUpdatedAt;
        public final long nextUpdateAt;

        private final JSONObject rates;

        private RateSnapshot(
                @NonNull String baseCode,
                long lastUpdatedAt,
                long nextUpdateAt,
                @NonNull JSONObject rates
        ) {
            this.baseCode = baseCode;
            this.lastUpdatedAt = lastUpdatedAt;
            this.nextUpdateAt = nextUpdateAt;
            this.rates = rates;
        }

        public boolean isStale() {
            return System.currentTimeMillis()
                    >= nextUpdateAt;
        }

        public boolean hasCurrency(
                @NonNull String code
        ) {
            return rates.has(
                    normalizeCode(code)
            );
        }

        @Nullable
        public BigDecimal getRate(
                @NonNull String code
        ) {
            String value =
                    rates.optString(
                            normalizeCode(code),
                            ""
                    );

            if (value.isEmpty()) {
                return null;
            }

            try {
                return new BigDecimal(value);

            } catch (NumberFormatException exception) {
                return null;
            }
        }

        @NonNull
        public List<String> getCurrencyCodes() {
            List<String> codes =
                    new ArrayList<>();

            Iterator<String> iterator =
                    rates.keys();

            while (iterator.hasNext()) {
                codes.add(iterator.next());
            }

            Collections.sort(codes);

            return codes;
        }

        public int getCurrencyCount() {
            return rates.length();
        }
    }

    public static final class CurrencyItem {

        public final String code;
        public final String name;

        public CurrencyItem(
                @NonNull String code,
                @NonNull String name
        ) {
            this.code = code;
            this.name = name;
        }

        @NonNull
        @Override
        public String toString() {
            return code + " — " + name;
        }
    }

    public static final class CurrencyPair {

        public final String sourceCode;
        public final String targetCode;
        public final long createdAt;

        public CurrencyPair(
                @NonNull String sourceCode,
                @NonNull String targetCode,
                long createdAt
        ) {
            this.sourceCode = sourceCode;
            this.targetCode = targetCode;
            this.createdAt = createdAt;
        }
    }

    public static final class ConversionRecord {

        public final String sourceCode;
        public final String targetCode;

        public final BigDecimal amount;
        public final BigDecimal convertedAmount;
        public final BigDecimal exchangeRate;

        public final long rateUpdatedAt;
        public final long createdAt;

        public ConversionRecord(
                @NonNull String sourceCode,
                @NonNull String targetCode,
                @NonNull BigDecimal amount,
                @NonNull BigDecimal convertedAmount,
                @NonNull BigDecimal exchangeRate,
                long rateUpdatedAt,
                long createdAt
        ) {
            this.sourceCode = sourceCode;
            this.targetCode = targetCode;
            this.amount = amount;
            this.convertedAmount = convertedAmount;
            this.exchangeRate = exchangeRate;
            this.rateUpdatedAt = rateUpdatedAt;
            this.createdAt = createdAt;
        }
    }

    private static final class RateLimitException
            extends IOException {
    }
}
