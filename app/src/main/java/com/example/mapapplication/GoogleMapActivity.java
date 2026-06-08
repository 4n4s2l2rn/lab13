package com.example.mapapplication;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * ════════════════════════════════════════════════════════════
 *  GoogleMapActivity – Activité de la carte OpenStreetMap
 * ════════════════════════════════════════════════════════════
 *
 *  Responsabilités :
 *  1. Afficher une carte interactive OSM (osmdroid)
 *  2. Afficher la position actuelle de l'utilisateur
 *  3. Enregistrer la position sur le serveur PHP (via Volley)
 *  4. Charger et afficher toutes les positions sauvegardées
 */
public class GoogleMapActivity extends AppCompatActivity implements LocationListener {

    // ────────────────────────────────────────────
    //  Constantes réseau
    // ────────────────────────────────────────────

    /**
     * URL de base du serveur PHP.
     * 10.0.2.2 = localhost sur la machine hôte depuis l'émulateur Android.
     * Pour un appareil physique sur le même réseau Wi-Fi, remplacer par l'IP locale du PC
     * (ex : http://192.168.1.10/map_backend/)
     */
    private static final String BASE_URL = "http://10.0.2.2/map_backend/";
    private static final String URL_SAVE   = BASE_URL + "save_location.php";
    private static final String URL_FETCH  = BASE_URL + "get_locations.php";

    /** Zoom initial de la carte (13 = niveau ville) */
    private static final double DEFAULT_ZOOM = 15.0;

    // ────────────────────────────────────────────
    //  Vues
    // ────────────────────────────────────────────

    private MapView            mapView;
    private TextView           tvMapCoords;
    private TextView           tvNetworkStatus;
    private MaterialButton     btnSaveLocation;
    private MaterialButton     btnLoadLocations;
    private FloatingActionButton fabMyLocation;
    private ProgressBar        mapProgressBar;

    // ────────────────────────────────────────────
    //  Carte & overlays
    // ────────────────────────────────────────────

    private IMapController         mapController;
    private MyLocationNewOverlay   myLocationOverlay;
    private Marker                 currentMarker;

    // ────────────────────────────────────────────
    //  Services & réseau
    // ────────────────────────────────────────────

    private LocationManager locationManager;
    private RequestQueue    requestQueue;

    // ────────────────────────────────────────────
    //  Données reçues de MainActivity
    // ────────────────────────────────────────────

    private String  deviceId;
    private double  currentLat;
    private double  currentLng;
    private boolean hasLocation;

    // ════════════════════════════════════════════
    //  Cycle de vie
    // ════════════════════════════════════════════

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ⚠️ IMPORTANT : configurer osmdroid AVANT setContentView
        // User-Agent obligatoire pour respecter les conditions d'utilisation OSM
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_google_map);

        extractIntentExtras();
        initViews();
        initMap();
        initLocationManager();
        requestQueue = Volley.newRequestQueue(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();   // Reprendre le rendu osmdroid
        startLocationUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();    // Mettre en pause osmdroid pour économiser la batterie
        locationManager.removeUpdates(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapView.onDetach();   // Libérer les ressources osmdroid
        if (requestQueue != null) requestQueue.cancelAll(this);
    }

    // ════════════════════════════════════════════
    //  Initialisation
    // ════════════════════════════════════════════

    /** Récupère les extras envoyés par MainActivity */
    private void extractIntentExtras() {
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            deviceId    = extras.getString("device_id", "unknown");
            currentLat  = extras.getDouble("latitude",  48.8566); // Paris par défaut
            currentLng  = extras.getDouble("longitude", 2.3522);
            hasLocation = extras.getBoolean("has_location", false);
        } else {
            deviceId    = "unknown";
            currentLat  = 48.8566;
            currentLng  = 2.3522;
            hasLocation = false;
        }
    }

    /** Lie les vues et branche les listeners */
    private void initViews() {
        mapView          = findViewById(R.id.mapView);
        tvMapCoords      = findViewById(R.id.tvMapCoords);
        tvNetworkStatus  = findViewById(R.id.tvNetworkStatus);
        btnSaveLocation  = findViewById(R.id.btnSaveLocation);
        btnLoadLocations = findViewById(R.id.btnLoadLocations);
        fabMyLocation    = findViewById(R.id.fabMyLocation);
        mapProgressBar   = findViewById(R.id.mapProgressBar);

        btnSaveLocation .setOnClickListener(v -> saveLocationToServer());
        btnLoadLocations.setOnClickListener(v -> loadLocationsFromServer());
        fabMyLocation   .setOnClickListener(v -> centerOnCurrentLocation());
    }

    /**
     * Initialise la MapView osmdroid :
     *  - Source de tuiles : OpenStreetMap standard
     *  - Zoom multi-touch activé
     *  - Overlay "ma position" avec flèche de direction
     *  - Centre la carte sur la position initiale
     */
    private void initMap() {
        // Tuiles OSM gratuites (nécessite Internet)
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false); // On utilise le multi-touch

        mapController = mapView.getController();
        mapController.setZoom(DEFAULT_ZOOM);

        // Overlay "Ma Position" : cercle bleu + flèche de direction
        myLocationOverlay = new MyLocationNewOverlay(
                new GpsMyLocationProvider(this), mapView);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        mapView.getOverlays().add(myLocationOverlay);

        // Centrer sur la position passée en extra (si disponible)
        GeoPoint startPoint = new GeoPoint(currentLat, currentLng);
        mapController.setCenter(startPoint);

        // Placer le marqueur de position initiale
        if (hasLocation) {
            placeCurrentMarker(currentLat, currentLng, "Ma position initiale");
            updateCoordsDisplay(currentLat, currentLng);
        }
    }

    private void initLocationManager() {
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    // ════════════════════════════════════════════
    //  Localisation GPS
    // ════════════════════════════════════════════

    @SuppressWarnings("MissingPermission")
    private void startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 3000, 3, this);
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 3000, 3, this);
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        currentLat  = location.getLatitude();
        currentLng  = location.getLongitude();
        hasLocation = true;

        // Mettre à jour l'affichage des coordonnées
        updateCoordsDisplay(currentLat, currentLng);

        // Déplacer le marqueur courant
        placeCurrentMarker(currentLat, currentLng,
                String.format("Position (±%.0fm)", location.getAccuracy()));
    }

    @Override public void onProviderEnabled(@NonNull String provider)  {}
    @Override public void onProviderDisabled(@NonNull String provider) {}

    // ════════════════════════════════════════════
    //  Gestion des marqueurs
    // ════════════════════════════════════════════

    /**
     * Place (ou déplace) le marqueur représentant la position actuelle.
     * Si le marqueur existe déjà, sa position est mise à jour sans en créer un nouveau.
     */
    private void placeCurrentMarker(double lat, double lng, String snippet) {
        GeoPoint point = new GeoPoint(lat, lng);

        if (currentMarker == null) {
            currentMarker = new Marker(mapView);
            currentMarker.setTitle("Ma Position");
            mapView.getOverlays().add(currentMarker);
        }

        currentMarker.setPosition(point);
        currentMarker.setSnippet(snippet);
        currentMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.invalidate(); // Forcer le redessin
    }

    /**
     * Ajoute un marqueur pour une position historique chargée depuis le serveur.
     * Couleur différenciée pour distinguer de la position courante.
     */
    private void addHistoryMarker(double lat, double lng, String title, String snippet) {
        Marker marker = new Marker(mapView);
        marker.setPosition(new GeoPoint(lat, lng));
        marker.setTitle(title);
        marker.setSnippet(snippet);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlays().add(marker);
    }

    // ════════════════════════════════════════════
    //  Requêtes réseau (Volley)
    // ════════════════════════════════════════════

    /**
     * Envoie la position courante au serveur PHP via une requête POST.
     *
     * Paramètres envoyés :
     *  - device_id  : identifiant de l'appareil
     *  - latitude   : latitude GPS
     *  - longitude  : longitude GPS
     *
     * Réponse attendue (JSON) : {"success": true, "message": "..."}
     */
    private void saveLocationToServer() {
        if (!hasLocation) {
            Toast.makeText(this, "⚠️ Aucune position GPS disponible", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        setNetworkStatus("📡 Enregistrement en cours…");

        final double latToSave = currentLat;
        final double lngToSave = currentLng;

        StringRequest request = new StringRequest(
                Request.Method.POST,
                URL_SAVE,
                response -> {
                    showLoading(false);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.optBoolean("success", false)) {
                            setNetworkStatus("✅ " + json.optString("message", "Position enregistrée"));
                            Toast.makeText(this, "Position enregistrée !", Toast.LENGTH_SHORT).show();
                        } else {
                            setNetworkStatus("❌ " + json.optString("message", "Erreur serveur"));
                        }
                    } catch (JSONException e) {
                        setNetworkStatus("❌ Réponse invalide du serveur");
                    }
                },
                error -> {
                    showLoading(false);
                    setNetworkStatus("❌ Erreur réseau : " + error.getMessage());
                    Toast.makeText(this,
                            "Serveur inaccessible – vérifiez que PHP est lancé",
                            Toast.LENGTH_LONG).show();
                }
        ) {
            /** Paramètres POST envoyés dans le corps de la requête */
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("device_id", deviceId);
                params.put("latitude",  String.valueOf(latToSave));
                params.put("longitude", String.valueOf(lngToSave));
                return params;
            }
        };

        request.setTag(this);
        requestQueue.add(request);
    }

    /**
     * Récupère toutes les positions enregistrées depuis le serveur PHP.
     *
     * Réponse attendue (JSON) :
     * {
     *   "success": true,
     *   "data": [
     *     {"id":1, "device_id":"abc", "latitude":48.8, "longitude":2.3, "timestamp":"..."},
     *     ...
     *   ]
     * }
     */
    private void loadLocationsFromServer() {
        showLoading(true);
        setNetworkStatus("📡 Chargement des positions…");

        StringRequest request = new StringRequest(
                Request.Method.GET,
                URL_FETCH,
                response -> {
                    showLoading(false);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.optBoolean("success", false)) {
                            JSONArray data = json.getJSONArray("data");
                            // Supprimer les anciens marqueurs historiques
                            clearHistoryMarkers();
                            // Ajouter un marqueur pour chaque position
                            for (int i = 0; i < data.length(); i++) {
                                JSONObject loc = data.getJSONObject(i);
                                double lat = loc.getDouble("latitude");
                                double lng = loc.getDouble("longitude");
                                String devId   = loc.optString("device_id", "?");
                                String time    = loc.optString("timestamp", "");
                                addHistoryMarker(lat, lng,
                                        "Device: " + devId,
                                        "Enregistré: " + time);
                            }
                            mapView.invalidate();
                            setNetworkStatus("✅ " + data.length() + " position(s) chargée(s)");
                        } else {
                            setNetworkStatus("❌ " + json.optString("message", "Erreur serveur"));
                        }
                    } catch (JSONException e) {
                        setNetworkStatus("❌ Erreur parsing JSON : " + e.getMessage());
                    }
                },
                error -> {
                    showLoading(false);
                    setNetworkStatus("❌ Erreur réseau : " + error.getMessage());
                }
        );

        request.setTag(this);
        requestQueue.add(request);
    }

    // ════════════════════════════════════════════
    //  Actions carte
    // ════════════════════════════════════════════

    /** Centre la carte sur la position actuelle et zoome */
    private void centerOnCurrentLocation() {
        if (hasLocation) {
            GeoPoint point = new GeoPoint(currentLat, currentLng);
            mapController.animateTo(point);
            mapController.setZoom(DEFAULT_ZOOM);
        } else {
            Toast.makeText(this, "Position GPS non disponible", Toast.LENGTH_SHORT).show();
        }
    }

    /** Supprime les marqueurs d'historique (conserve le marqueur courant et l'overlay GPS) */
    private void clearHistoryMarkers() {
        // On retire tous les Marker sauf currentMarker
        mapView.getOverlays().removeIf(overlay ->
                overlay instanceof Marker && overlay != currentMarker
        );
    }

    // ════════════════════════════════════════════
    //  Utilitaires UI
    // ════════════════════════════════════════════

    private void updateCoordsDisplay(double lat, double lng) {
        runOnUiThread(() ->
                tvMapCoords.setText(
                        String.format("📍 Lat: %.5f  |  Lng: %.5f", lat, lng))
        );
    }

    private void setNetworkStatus(String msg) {
        runOnUiThread(() -> tvNetworkStatus.setText(msg));
    }

    private void showLoading(boolean show) {
        runOnUiThread(() ->
                mapProgressBar.setVisibility(show ? View.VISIBLE : View.GONE)
        );
    }
}
