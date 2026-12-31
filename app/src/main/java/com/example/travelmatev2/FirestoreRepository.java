package com.example.travelmatev2;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/**
 * TravelMate - Cloud Firestore Repository
 * ICT602 Group Project
 * JAVON GROUP
 *
 * FT-03C - Online Database Integration
 *
 * Centralized database management for:
 * 1. User Profile
 * 2. My Journey
 * 3. Currency Conversion History
 * 4. Favourite Currencies
 *
 * All user data is scoped to the
 * currently authenticated Firebase UID.
 */
public final class FirestoreRepository {

    // ==========================================
    // DATABASE COLLECTIONS
    // ==========================================

    public static final String COLLECTION_USERS =
            "users";

    public static final String COLLECTION_TRIPS =
            "trips";

    public static final String COLLECTION_CURRENCY_HISTORY =
            "currency_history";

    public static final String COLLECTION_CURRENCY_FAVOURITES =
            "currency_favourites";

    // ==========================================
    // DATABASE FIELDS
    // ==========================================

    public static final String FIELD_UID =
            "uid";

    public static final String FIELD_FULL_NAME =
            "fullName";

    public static final String FIELD_EMAIL =
            "email";

    public static final String FIELD_CREATED_AT =
            "createdAt";

    public static final String FIELD_UPDATED_AT =
            "updatedAt";

    // ==========================================
    // FIREBASE INSTANCES
    // ==========================================

    private final FirebaseAuth firebaseAuth;

    private final FirebaseFirestore firestore;

    private static FirestoreRepository instance;

    private FirestoreRepository() {

        firebaseAuth = FirebaseAuth.getInstance();

        firestore = FirebaseFirestore.getInstance();
    }

    // ==========================================
    // SINGLETON INSTANCE
    // ==========================================

    public static synchronized FirestoreRepository
    getInstance() {

        if (instance == null) {

            instance = new FirestoreRepository();
        }

        return instance;
    }

    // ==========================================
    // AUTHENTICATION HELPERS
    // ==========================================

    public boolean isAuthenticated() {

        return firebaseAuth.getCurrentUser() != null;
    }

    private FirebaseUser requireCurrentUser() {

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {

            throw new IllegalStateException(
                    "User is not authenticated."
            );
        }

        return user;
    }

    public String getCurrentUserId() {

        return requireCurrentUser().getUid();
    }

    private DocumentReference getUserDocument() {

        return firestore
                .collection(COLLECTION_USERS)
                .document(getCurrentUserId());
    }

    private CollectionReference getUserCollection(
            @NonNull String collectionName
    ) {

        return getUserDocument()
                .collection(collectionName);
    }

    private String normalizeName(String name) {

        if (name == null || name.trim().isEmpty()) {

            return "Traveller";
        }

        return name.trim();
    }

    private boolean isValidDocumentId(String id) {

        return id != null
                && !id.trim().isEmpty()
                && !id.contains("/")
                && !id.equals(".")
                && !id.equals("..");
    }

    // ==========================================
    // CREATE / SYNCHRONIZE USER PROFILE
    // ==========================================

    /**
     * Creates a Firestore profile if one
     * does not exist.
     *
     * Existing profiles are synchronized
     * with Firebase Authentication without
     * overwriting the original createdAt.
     */
    public Task<Void> syncCurrentUserProfile() {

        try {

            FirebaseUser user =
                    requireCurrentUser();

            String uid = user.getUid();

            String fullName =
                    normalizeName(user.getDisplayName());

            String email =
                    user.getEmail() == null
                            ? ""
                            : user.getEmail();

            DocumentReference userDocument =
                    firestore
                            .collection(COLLECTION_USERS)
                            .document(uid);

            return firestore.<Void>runTransaction(
                    transaction -> {

                        DocumentSnapshot snapshot =
                                transaction.get(userDocument);

                        Map<String, Object> userData =
                                new HashMap<>();

                        userData.put(
                                FIELD_UID,
                                uid
                        );

                        userData.put(
                                FIELD_FULL_NAME,
                                fullName
                        );

                        userData.put(
                                FIELD_EMAIL,
                                email
                        );

                        userData.put(
                                FIELD_UPDATED_AT,
                                FieldValue.serverTimestamp()
                        );

                        if (!snapshot.exists()) {

                            userData.put(
                                    FIELD_CREATED_AT,
                                    FieldValue.serverTimestamp()
                            );
                        }

                        transaction.set(
                                userDocument,
                                userData,
                                SetOptions.merge()
                        );

                        return null;
                    }
            );

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // READ USER PROFILE
    // ==========================================

    public Task<DocumentSnapshot> getUserProfile() {

        try {

            return getUserDocument().get();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // UPDATE USER PROFILE
    // ==========================================

    /**
     * Updates the Firestore display name.
     *
     * Firebase Authentication display name
     * should also be updated by the caller.
     */
    public Task<Void> updateUserProfile(
            @NonNull String fullName
    ) {

        try {

            String cleanName = fullName.trim();

            if (cleanName.isEmpty()
                    || cleanName.length() > 100) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid full name."
                        )
                );
            }

            Map<String, Object> updates =
                    new HashMap<>();

            updates.put(
                    FIELD_FULL_NAME,
                    cleanName
            );

            updates.put(
                    FIELD_UPDATED_AT,
                    FieldValue.serverTimestamp()
            );

            return getUserDocument()
                    .update(updates);

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // MY JOURNEY - CREATE TRIP
    // ==========================================

    public Task<DocumentReference> createTrip(
            @NonNull Map<String, Object> tripData
    ) {

        try {

            Map<String, Object> data =
                    new HashMap<>(tripData);

            data.put(
                    FIELD_UID,
                    getCurrentUserId()
            );

            data.put(
                    FIELD_CREATED_AT,
                    FieldValue.serverTimestamp()
            );

            data.put(
                    FIELD_UPDATED_AT,
                    FieldValue.serverTimestamp()
            );

            return getUserCollection(
                    COLLECTION_TRIPS
            ).add(data);

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // MY JOURNEY - READ ALL TRIPS
    // ==========================================

    public Task<QuerySnapshot> getTrips() {

        try {

            return getUserCollection(
                    COLLECTION_TRIPS
            )
                    .orderBy(
                            FIELD_CREATED_AT,
                            Query.Direction.DESCENDING
                    )
                    .get();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // MY JOURNEY - READ SINGLE TRIP
    // ==========================================

    public Task<DocumentSnapshot> getTrip(
            @NonNull String tripId
    ) {

        try {

            if (!isValidDocumentId(tripId)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid trip ID."
                        )
                );
            }

            return getUserCollection(
                    COLLECTION_TRIPS
            )
                    .document(tripId)
                    .get();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // MY JOURNEY - UPDATE TRIP
    // ==========================================

    public Task<Void> updateTrip(
            @NonNull String tripId,
            @NonNull Map<String, Object> tripData
    ) {

        try {

            if (!isValidDocumentId(tripId)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid trip ID."
                        )
                );
            }

            Map<String, Object> updates =
                    new HashMap<>(tripData);

            // Protect original ownership
            // and creation timestamp.

            updates.remove(FIELD_UID);

            updates.remove(FIELD_CREATED_AT);

            updates.put(
                    FIELD_UPDATED_AT,
                    FieldValue.serverTimestamp()
            );

            return getUserCollection(
                    COLLECTION_TRIPS
            )
                    .document(tripId)
                    .update(updates);

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // MY JOURNEY - DELETE TRIP
    // ==========================================

    public Task<Void> deleteTrip(
            @NonNull String tripId
    ) {

        try {

            if (!isValidDocumentId(tripId)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid trip ID."
                        )
                );
            }

            return getUserCollection(
                    COLLECTION_TRIPS
            )
                    .document(tripId)
                    .delete();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // CURRENCY HISTORY - SAVE CONVERSION
    // ==========================================

    public Task<DocumentReference> saveCurrencyHistory(
            @NonNull Map<String, Object> conversionData
    ) {

        try {

            Map<String, Object> data =
                    new HashMap<>(conversionData);

            data.put(
                    FIELD_UID,
                    getCurrentUserId()
            );

            data.put(
                    FIELD_CREATED_AT,
                    FieldValue.serverTimestamp()
            );

            return getUserCollection(
                    COLLECTION_CURRENCY_HISTORY
            ).add(data);

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // CURRENCY HISTORY - READ HISTORY
    // ==========================================

    public Task<QuerySnapshot> getCurrencyHistory() {

        try {

            return getUserCollection(
                    COLLECTION_CURRENCY_HISTORY
            )
                    .orderBy(
                            FIELD_CREATED_AT,
                            Query.Direction.DESCENDING
                    )
                    .limit(50)
                    .get();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // CURRENCY HISTORY - DELETE RECORD
    // ==========================================

    public Task<Void> deleteCurrencyHistory(
            @NonNull String historyId
    ) {

        try {

            if (!isValidDocumentId(historyId)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid history ID."
                        )
                );
            }

            return getUserCollection(
                    COLLECTION_CURRENCY_HISTORY
            )
                    .document(historyId)
                    .delete();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // FAVOURITE CURRENCIES - SAVE
    // ==========================================

    public Task<Void> saveFavouriteCurrency(
            @NonNull String currencyPair,
            @NonNull Map<String, Object> currencyData
    ) {

        try {

            if (!isValidDocumentId(currencyPair)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid currency pair."
                        )
                );
            }

            Map<String, Object> data =
                    new HashMap<>(currencyData);

            data.put(
                    FIELD_UID,
                    getCurrentUserId()
            );

            data.put(
                    FIELD_UPDATED_AT,
                    FieldValue.serverTimestamp()
            );

            return getUserCollection(
                    COLLECTION_CURRENCY_FAVOURITES
            )
                    .document(currencyPair)
                    .set(
                            data,
                            SetOptions.merge()
                    );

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // FAVOURITE CURRENCIES - READ
    // ==========================================

    public Task<QuerySnapshot> getFavouriteCurrencies() {

        try {

            return getUserCollection(
                    COLLECTION_CURRENCY_FAVOURITES
            )
                    .orderBy(
                            FIELD_UPDATED_AT,
                            Query.Direction.DESCENDING
                    )
                    .get();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }

    // ==========================================
    // FAVOURITE CURRENCIES - REMOVE
    // ==========================================

    public Task<Void> removeFavouriteCurrency(
            @NonNull String currencyPair
    ) {

        try {

            if (!isValidDocumentId(currencyPair)) {

                return Tasks.forException(
                        new IllegalArgumentException(
                                "Invalid currency pair."
                        )
                );
            }

            return getUserCollection(
                    COLLECTION_CURRENCY_FAVOURITES
            )
                    .document(currencyPair)
                    .delete();

        } catch (Exception exception) {

            return Tasks.forException(exception);
        }
    }
}
