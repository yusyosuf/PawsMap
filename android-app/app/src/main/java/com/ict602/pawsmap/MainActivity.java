package com.ict602.pawsmap;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;

import android.view.View;
import android.widget.LinearLayout;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.content.Intent;


public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private BottomSheetBehavior<LinearLayout> bottomSheetBehavior;
    private LinearLayout bottomSheet;

    private FusedLocationProviderClient fusedLocationClient;

    // Default camera location: UiTM Shah Alam
    private static final LatLng DEFAULT_LOCATION =
            new LatLng(3.0699, 101.5037);

    private static final float DEFAULT_ZOOM = 15f;

    // Request location permissions
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (hasLocationPermission()) {
                            enableUserLocation();
                        } else {

                            Toast.makeText(
                                    this,
                                    "Location permission denied. You can still explore the map.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Splash Screen
        SplashScreen splashScreen =
                SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        // Splash screen fade-out animation
        splashScreen.setOnExitAnimationListener(provider -> {

            provider.getView()
                    .animate()
                    .alpha(0f)
                    .setDuration(400)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(provider::remove)
                    .start();

        });

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_main);

        // Open Report Animal Form
        findViewById(R.id.btnReportAnimal).setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    ReportActivity.class
            );

            startActivity(intent);

        });

        // Initialise draggable bottom sheet
        setupBottomSheet();

        // Initialise location services
        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        // Handle system bars
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Initialise Google Maps
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {

        googleMap = map;
        // Adjust map for bottom sheet
        bottomSheet.post(this::updateMapPadding);

        // Default map type
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        // Map controls
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setMapToolbarEnabled(false);

        // Display default location first
        googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        DEFAULT_LOCATION,
                        DEFAULT_ZOOM
                )
        );

        // Check location permission
        if (hasLocationPermission()) {
            enableUserLocation();
        } else {
            requestLocationPermission();
        }
    }

    // Check whether location permission is granted
    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

                ||

                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;
    }

    // Request precise and approximate location permissions
    private void requestLocationPermission() {

        locationPermissionLauncher.launch(
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                }
        );
    }

    // Enable blue location dot and location button
    private void enableUserLocation() {

        if (googleMap == null || !hasLocationPermission()) {
            return;
        }

        try {

            googleMap.setMyLocationEnabled(true);

            googleMap.getUiSettings()
                    .setMyLocationButtonEnabled(true);

            getCurrentLocation();

        } catch (SecurityException e) {

            Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Retrieve current user location
    private void getCurrentLocation() {

        if (!hasLocationPermission()) {
            return;
        }

        try {

            fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
            ).addOnSuccessListener(this, location -> {

                if (location != null && googleMap != null) {

                    LatLng currentLocation = new LatLng(
                            location.getLatitude(),
                            location.getLongitude()
                    );

                    // Animate camera to current location
                    googleMap.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    currentLocation,
                                    17f
                            )
                    );

                } else {

                    Toast.makeText(
                            this,
                            "Location unavailable. Please check your GPS.",
                            Toast.LENGTH_LONG
                    ).show();
                }

            }).addOnFailureListener(this, e -> {

                Toast.makeText(
                        this,
                        "Unable to retrieve current location.",
                        Toast.LENGTH_LONG
                ).show();
            });

        } catch (SecurityException e) {

            Toast.makeText(
                    this,
                    "Location access denied.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Configure draggable bottom sheet
    private void setupBottomSheet() {

        bottomSheet = findViewById(R.id.bottomSheet);

        bottomSheetBehavior =
                BottomSheetBehavior.from(bottomSheet);

        // Allow dragging
        bottomSheetBehavior.setDraggable(true);

        // Prevent complete dismissal
        bottomSheetBehavior.setHideable(false);

        // Enable half-expanded state
        bottomSheetBehavior.setFitToContents(false);

        // Initial visible height
        bottomSheetBehavior.setHalfExpandedRatio(0.45f);

        bottomSheetBehavior.setState(
                BottomSheetBehavior.STATE_HALF_EXPANDED
        );

        // Update map when bottom sheet moves
        bottomSheetBehavior.addBottomSheetCallback(
                new BottomSheetBehavior.BottomSheetCallback() {

                    @Override
                    public void onStateChanged(
                            @NonNull View sheet,
                            int newState
                    ) {
                        updateMapPadding();
                    }

                    @Override
                    public void onSlide(
                            @NonNull View sheet,
                            float slideOffset
                    ) {
                        updateMapPadding();
                    }
                }
        );

        bottomSheet.post(this::updateMapPadding);
    }

    // Keep map controls above the bottom sheet
    private void updateMapPadding() {

        if (googleMap == null || bottomSheet == null) {
            return;
        }

        View mapContainer = findViewById(R.id.mapContainer);

        int containerHeight = mapContainer.getHeight();

        if (containerHeight <= 0) {
            return;
        }

        int visibleSheetHeight =
                containerHeight - bottomSheet.getTop();

        int bottomPadding = Math.max(
                0,
                Math.min(visibleSheetHeight, containerHeight - 1)
        );

        googleMap.setPadding(0, 0, 0, bottomPadding);
    }
}