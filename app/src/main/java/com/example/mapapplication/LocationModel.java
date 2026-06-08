package com.example.mapapplication;

/**
 * Modèle de données représentant une localisation enregistrée.
 * Correspond à une ligne dans la table MySQL `locations`.
 */
public class LocationModel {

    private int    id;
    private String deviceId;
    private double latitude;
    private double longitude;
    private float  accuracy;
    private String timestamp;

    // ────────────────────────────────────────────
    //  Constructeurs
    // ────────────────────────────────────────────

    public LocationModel() { }

    public LocationModel(String deviceId, double latitude, double longitude, float accuracy) {
        this.deviceId  = deviceId;
        this.latitude  = latitude;
        this.longitude = longitude;
        this.accuracy  = accuracy;
    }

    // ────────────────────────────────────────────
    //  Getters / Setters
    // ────────────────────────────────────────────

    public int getId()                  { return id; }
    public void setId(int id)           { this.id = id; }

    public String getDeviceId()                  { return deviceId; }
    public void setDeviceId(String deviceId)     { this.deviceId = deviceId; }

    public double getLatitude()                  { return latitude; }
    public void setLatitude(double latitude)     { this.latitude = latitude; }

    public double getLongitude()                 { return longitude; }
    public void setLongitude(double longitude)   { this.longitude = longitude; }

    public float getAccuracy()                   { return accuracy; }
    public void setAccuracy(float accuracy)      { this.accuracy = accuracy; }

    public String getTimestamp()                 { return timestamp; }
    public void setTimestamp(String timestamp)   { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "Location{id=" + id +
               ", device=" + deviceId +
               ", lat=" + latitude +
               ", lng=" + longitude + "}";
    }
}
