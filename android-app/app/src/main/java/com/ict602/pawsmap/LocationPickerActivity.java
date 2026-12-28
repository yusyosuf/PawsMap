package com.ict602.pawsmap;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocationPickerActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    public static final String EXTRA_LATITUDE = "latitude";
    public static final String EXTRA_LONGITUDE = "longitude";
    public static final String EXTRA_ADDRESS = "address";

    private GoogleMap googleMap;
    private Marker selectedMarker;

    private LatLng selectedLocation;
    private String selectedAddress;

    private TextView tvSelectedAddress;
    private TextView tvSelectedCoordinates;

    private MaterialButton btnConfirmLocation;

    private int addressRequestId = 0;

    private final ExecutorService geocoderExecutor =
            Executors.newSingleThreadExecutor();

    // Default map position: UiTM Shah Alam
    private static final LatLng DEFAULT_LOCATION =
            new LatLng(3.0699, 101.5037);

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_location_picker);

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

        // Initialise components
        tvSelectedAddress =
                findViewById(R.id.tvSelectedAddress);

        tvSelectedCoordinates =
                findViewById(R.id.tvSelectedCoordinates);

        btnConfirmLocation =
                findViewById(R.id.btnConfirmLocation);

        // Back button
        findViewById(R.id.btnBackLocation)
                .setOnClickListener(v -> finish());

        // Confirm selected location
        btnConfirmLocation.setOnClickListener(
                v -> confirmLocation()
        );

        // Restore selected location
        Bundle coordinates = savedInstanceState != null
                ? savedInstanceState
                : getIntent().getExtras();

        if (coordinates != null
                && coordinates.containsKey(EXTRA_LATITUDE)
                && coordinates.containsKey(EXTRA_LONGITUDE)) {

            double lat = coordinates.getDouble(EXTRA_LATITUDE);
            double lng = coordinates.getDouble(EXTRA_LONGITUDE);

            if (Double.isFinite(lat)
                    && Double.isFinite(lng)
                    && Math.abs(lat) <= 90
                    && Math.abs(lng) <= 180) {

                selectedLocation = new LatLng(lat, lng);
            }
        }

        // Initialise Google Maps
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.locationPickerMap);

        if (mapFragment != null) {

            mapFragment.getMapAsync(this);

        } else {

            Toast.makeText(
                    this,
                    "Unable to load map.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {

        googleMap = map;

        // Map settings
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        googleMap.getUiSettings()
                .setZoomControlsEnabled(true);

        googleMap.getUiSettings()
                .setCompassEnabled(true);

        googleMap.getUiSettings()
                .setMapToolbarEnabled(false);

        // Display starting location
        LatLng startingLocation =
                selectedLocation != null
                        ? selectedLocation
                        : DEFAULT_LOCATION;

        googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        startingLocation,
                        16f
                )
        );

        // Display existing report location
        if (selectedLocation != null) {

            updateSelectedLocation(selectedLocation);
        }

        // Select location by tapping the map
        googleMap.setOnMapClickListener(latLng -> {

            updateSelectedLocation(latLng);

            googleMap.animateCamera(
                    CameraUpdateFactory.newLatLng(latLng)
            );
        });

        // Allow marker dragging
        googleMap.setOnMarkerDragListener(
                new GoogleMap.OnMarkerDragListener() {

                    @Override
                    public void onMarkerDragStart(
                            @NonNull Marker marker
                    ) {
                        btnConfirmLocation.setEnabled(false);
                    }

                    @Override
                    public void onMarkerDrag(
                            @NonNull Marker marker
                    ) {
                        // Wait until dragging is completed
                    }

                    @Override
                    public void onMarkerDragEnd(
                            @NonNull Marker marker
                    ) {

                        updateSelectedLocation(
                                marker.getPosition()
                        );
                    }
                }
        );
    }

    // Update marker and coordinates
    private void updateSelectedLocation(LatLng location) {

        selectedLocation = location;

        // Remove previous marker
        if (selectedMarker != null) {
            selectedMarker.remove();
        }

        // Add draggable marker
        selectedMarker = googleMap.addMarker(
                new MarkerOptions()
                        .position(location)
                        .title("Selected Location")
                        .draggable(true)
                        .icon(
                                BitmapDescriptorFactory
                                        .defaultMarker(175f)
                        )
        );

        // Display coordinates
        String coordinates = String.format(
                Locale.US,
                "%.6f, %.6f",
                location.latitude,
                location.longitude
        );

        tvSelectedCoordinates.setText(coordinates);

        // Fallback if address is unavailable
        selectedAddress = coordinates;

        tvSelectedAddress.setText("Detecting address...");

        btnConfirmLocation.setEnabled(true);

        // Retrieve address
        getAddress(location, ++addressRequestId);
    }

    // Convert coordinates into an address
    @SuppressWarnings("deprecation")
    private void getAddress(
            LatLng location,
            int requestId
    ) {

        if (!Geocoder.isPresent()) {

            showAddressFallback(requestId);
            return;
        }

        Geocoder geocoder = new Geocoder(
                this,
                Locale.getDefault()
        );

        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU) {

            try {

                geocoder.getFromLocation(
                        location.latitude,
                        location.longitude,
                        1,
                        new Geocoder.GeocodeListener() {

                            @Override
                            public void onGeocode(
                                    @NonNull List<Address> addresses
                            ) {

                                runOnUiThread(() ->
                                        displayAddress(
                                                addresses,
                                                requestId
                                        )
                                );
                            }

                            @Override
                            public void onError(String errorMessage) {

                                runOnUiThread(() ->
                                        showAddressFallback(requestId)
                                );
                            }
                        }
                );

            } catch (RuntimeException e) {

                showAddressFallback(requestId);
            }

        } else {

            geocoderExecutor.execute(() -> {

                try {

                    List<Address> addresses =
                            geocoder.getFromLocation(
                                    location.latitude,
                                    location.longitude,
                                    1
                            );

                    runOnUiThread(() ->
                            displayAddress(
                                    addresses,
                                    requestId
                            )
                    );

                } catch (IOException | RuntimeException e) {

                    runOnUiThread(() ->
                            showAddressFallback(requestId)
                    );
                }
            });
        }
    }

    // Display selected address
    private void displayAddress(
            List<Address> addresses,
            int requestId
    ) {

        if (isFinishing()
                || isDestroyed()
                || requestId != addressRequestId) {

            return;
        }

        if (addresses != null && !addresses.isEmpty()) {

            String address =
                    addresses.get(0).getAddressLine(0);

            if (address != null
                    && !address.trim().isEmpty()
                    && address.length() <= 255) {

                selectedAddress = address;

                tvSelectedAddress.setText(address);

                return;
            }
        }

        showAddressFallback(requestId);
    }

    // Display fallback message
    private void showAddressFallback(int requestId) {

        if (isFinishing()
                || isDestroyed()
                || requestId != addressRequestId) {

            return;
        }

        tvSelectedAddress.setText(
                "Address unavailable. Coordinates will be used."
        );
    }

    // Return selected location to ReportActivity
    private void confirmLocation() {

        if (selectedLocation == null) {

            Toast.makeText(
                    this,
                    "Please select a location.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent resultIntent = new Intent();

        resultIntent.putExtra(
                EXTRA_LATITUDE,
                selectedLocation.latitude
        );

        resultIntent.putExtra(
                EXTRA_LONGITUDE,
                selectedLocation.longitude
        );

        resultIntent.putExtra(
                EXTRA_ADDRESS,
                selectedAddress
        );

        setResult(RESULT_OK, resultIntent);

        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {

        if (selectedLocation != null) {

            outState.putDouble(
                    EXTRA_LATITUDE,
                    selectedLocation.latitude
            );

            outState.putDouble(
                    EXTRA_LONGITUDE,
                    selectedLocation.longitude
            );
        }

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {

        geocoderExecutor.shutdownNow();

        super.onDestroy();
    }
}