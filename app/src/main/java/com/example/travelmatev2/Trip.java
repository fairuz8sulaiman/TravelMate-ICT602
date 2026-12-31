package com.example.travelmatev2;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

public class Trip {

    @DocumentId
    private String tripId;

    private String destination;
    private String departureDate;
    private String returnDate;
    private String notes;

    @ServerTimestamp
    private Timestamp createdAt;

    @ServerTimestamp
    private Timestamp updatedAt;

    public Trip() {
    }

    public Trip(String destination,
                String departureDate,
                String returnDate,
                String notes) {

        this.destination = destination;
        this.departureDate = departureDate;
        this.returnDate = returnDate;
        this.notes = notes;
    }

    public String getTripId() {
        return tripId;
    }

    public void setTripId(String tripId) {
        this.tripId = tripId;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getDepartureDate() {
        return departureDate;
    }

    public void setDepartureDate(String departureDate) {
        this.departureDate = departureDate;
    }

    public String getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(String returnDate) {
        this.returnDate = returnDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Exclude
    public String getStatus(String currentDate) {

        if (currentDate == null
                || departureDate == null
                || returnDate == null
                || currentDate.isEmpty()
                || departureDate.isEmpty()
                || returnDate.isEmpty()
                || departureDate.compareTo(returnDate) > 0) {

            return "Unknown";
        }

        if (currentDate.compareTo(departureDate) < 0) {
            return "Upcoming";
        }

        if (currentDate.compareTo(returnDate) > 0) {
            return "Completed";
        }

        return "Ongoing";
    }

    @Exclude
    public boolean isUpcoming(String currentDate) {
        return "Upcoming".equals(getStatus(currentDate));
    }

    @Exclude
    public boolean isOngoing(String currentDate) {
        return "Ongoing".equals(getStatus(currentDate));
    }

    @Exclude
    public boolean isCompleted(String currentDate) {
        return "Completed".equals(getStatus(currentDate));
    }
}
