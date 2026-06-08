package com.example.mapapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

/**
 * ════════════════════════════════════════════════════════════
 *  MainActivity – Activité principale
 * ════════════════════════════════════════════════════════════
 *
 *  Responsabilités :
 *  1. Demander les permissions de localisation à l'exécution
 *  2. Récupérer l'identifiant unique de l'appareil (ANDROID_ID)
 *  3. Lire la position GPS en temps réel via LocationManager
 *  4. Naviguer vers GoogleMapActivity
 */
public class MainActivity extends AppCompatActivity implements LocationListener {

    // ────────────────────────────────────────────
    //  Constantes
    // ────────────────────────────────────────────

    /** Code de requête pour les permissions de localisation */
    private static final int PERMISSION_REQUEST_CODE = 100;

    /** Intervalle minimum entre deux mises à jour GPS (ms) */
    private static final long MIN_TIME_MS = 5_000L;

    /** Distance minimum entre deux mises à jour GPS (mètres) */
    private static final float MIN_DISTANCE_M = 5f;

    // ────────────────────────────────────────────
    //  Vues
    // ────────────────────────────────────────────

    private TextView      tvDeviceId;
    private TextView      tvCoordinates;
    private TextView      tvAccuracy;
    private TextView      tvStatus;
    private MaterialButton btnOpenMap;
    private ProgressBar   progressBar;

    // ────────────────────────────────────────────
    //  Services système
    // ────────────────────────────────────────────

    private LocationManager locationManager;

    // ────────────────────────────────────────────
    //  Données
    // ────────────────────────────────────────────

    private String  deviceId;
    private double  currentLat = 0.0;
    private double  currentLng = 0.0;
    private boolean hasLocation = false;

    // ════════════════════════════════════════════
    //  Cycle de vie
    // ════════════════════════════════════════════

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        loadDeviceId();
        requestLocationPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reprendre les mises à jour GPS quand l'activité est visible
        if (hasLocationPermission()) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Arrêter les mises à jour GPS pour économiser la batterie
        locationManager.removeUpdates(this);
    }

    // ════════════════════════════════════════════
    //  Initialisation
    // ════════════════════════════════════════════

    /** Lie les références aux vues du layout */
    private void initViews() {
        tvDeviceId    = findViewById(R.id.tvDeviceId);
        tvCoordinates = findViewById(R.id.tvCoordinates);
        tvAccuracy    = findViewById(R.id.tvAccuracy);
        tvStatus      = findViewById(R.id.tvStatus);
        btnOpenMap    = findViewById(R.id.btnOpenMap);
        progressBar   = findViewById(R.id.progressBar);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        // Ouvrir la carte au clic
        btnOpenMap.setOnClickListener(v -> openMapActivity());
    }

    /**
     * Récupère l'identifiant unique de l'appareil.
     *
     * On utilise Settings.Secure.ANDROID_ID car :
     *  - L'accès à l'IMEI nécessite READ_PRIVILEGED_PHONE_STATE depuis Android 10
     *  - ANDROID_ID est stable, unique par appareil+app, et ne nécessite pas de permission spéciale.
     */
    private void loadDeviceId() {
        deviceId = Settings.Secure.getString(
                getContentResolver(),
                Settings.Secure.ANDROID_ID
        );
        tvDeviceId.setText(deviceId != null ? deviceId : "Indisponible");
    }

    // ════════════════════════════════════════════
    //  Gestion des permissions
    // ════════════════════════════════════════════

    /** Vérifie si la permission ACCESS_FINE_LOCATION est accordée */
    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Déclenche la demande de permissions de localisation.
     * Si la permission est déjà accordée, démarre directement le GPS.
     */
    private void requestLocationPermissions() {
        if (hasLocationPermission()) {
            updateStatus("✅ Permission accordée — Recherche GPS…");
            startLocationUpdates();
        } else {
            // Afficher une explication si l'utilisateur a déjà refusé une fois
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.ACCESS_FINE_LOCATION)) {
                showPermissionRationaleDialog();
            } else {
                // Demande directe
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                        },
                        PERMISSION_REQUEST_CODE
                );
            }
        }
    }

    /** Boîte de dialogue expliquant pourquoi la permission est nécessaire */
    private void showPermissionRationaleDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Permission requise")
                .setMessage("Cette application a besoin d'accéder à votre position GPS "
                        + "pour afficher votre localisation sur la carte et l'enregistrer "
                        + "sur le serveur.")
                .setPositiveButton("Accorder", (dialog, which) ->
                        ActivityCompat.requestPermissions(
                                this,
                                new String[]{
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                },
                                PERMISSION_REQUEST_CODE
                        ))
                .setNegativeButton("Annuler", (dialog, which) ->
                        updateStatus("❌ Permission refusée — Application limitée"))
                .show();
    }

    /** Callback déclenché après que l'utilisateur a répondu à la demande de permission */
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                            @NonNull String[] permissions,
                                            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                updateStatus("✅ Permission accordée — Recherche GPS…");
                startLocationUpdates();
            } else {
                updateStatus("❌ Permission refusée — Fonctionnalités GPS désactivées");
                Toast.makeText(this,
                        "La localisation est nécessaire pour le bon fonctionnement de l'app",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    // ════════════════════════════════════════════
    //  Localisation GPS
    // ════════════════════════════════════════════

    /**
     * Démarre l'écoute des mises à jour de position depuis le GPS et le réseau.
     * Affecte le SuppressLint car la vérification de permission se fait via hasLocationPermission().
     */
    @SuppressWarnings("MissingPermission")
    private void startLocationUpdates() {
        progressBar.setVisibility(View.VISIBLE);

        // Essayer d'abord le fournisseur GPS (précision maximale)
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    MIN_TIME_MS,
                    MIN_DISTANCE_M,
                    this
            );
        }

        // Utiliser aussi le réseau (plus rapide pour la 1ère localisation)
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    MIN_TIME_MS,
                    MIN_DISTANCE_M,
                    this
            );
        }

        // Afficher immédiatement la dernière position connue si disponible
        Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (lastKnown != null) {
            onLocationChanged(lastKnown);
        }
    }

    // ════════════════════════════════════════════
    //  LocationListener callbacks
    // ════════════════════════════════════════════

    /**
     * Appelé à chaque nouvelle position GPS disponible.
     * Met à jour l'affichage et stocke les coordonnées pour la navigation vers la carte.
     */
    @Override
    public void onLocationChanged(@NonNull Location location) {
        progressBar.setVisibility(View.GONE);

        currentLat  = location.getLatitude();
        currentLng  = location.getLongitude();
        hasLocation = true;

        // Afficher les coordonnées formatées
        String coords = String.format("Lat : %.6f\nLng : %.6f", currentLat, currentLng);
        tvCoordinates.setText(coords);
        tvAccuracy.setText(String.format("Précision : ±%.1f m", location.getAccuracy()));

        updateStatus("✅ Position obtenue via " + location.getProvider());
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        updateStatus("📡 Fournisseur activé : " + provider);
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        updateStatus("⚠️ Fournisseur désactivé : " + provider);
    }

    // ════════════════════════════════════════════
    //  Navigation
    // ════════════════════════════════════════════

    /** Ouvre l'activité de la carte en passant les coordonnées et l'ID appareil */
    private void openMapActivity() {
        Intent intent = new Intent(this, GoogleMapActivity.class);
        intent.putExtra("device_id", deviceId);
        intent.putExtra("latitude",  currentLat);
        intent.putExtra("longitude", currentLng);
        intent.putExtra("has_location", hasLocation);
        startActivity(intent);
    }

    // ════════════════════════════════════════════
    //  Utilitaires
    // ════════════════════════════════════════════

    private void updateStatus(String message) {
        runOnUiThread(() -> tvStatus.setText(message));
    }
}
