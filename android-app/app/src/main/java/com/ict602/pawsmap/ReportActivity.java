package com.ict602.pawsmap;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.ict602.pawsmap.api.ApiClient;
import com.ict602.pawsmap.api.ApiService;
import com.ict602.pawsmap.models.ReportRequest;
import com.ict602.pawsmap.models.ReportResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import android.util.Log;

import android.content.Intent;
import android.graphics.Color;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;

public class ReportActivity extends AppCompatActivity {

    // Form components
    private TextInputEditText etUsername, etDescription;
    private TextInputLayout layoutUsername, layoutDescription;

    private RadioGroup rgCategory;

    private TextView tvCategoryError;
    private TextView tvReportLocation;
    private TextView tvCoordinates;

    private ImageButton btnRefreshLocation;
    private MaterialButton btnSubmitReport;

    // Location selection components
    private MaterialButton btnCurrentLocation;
    private MaterialButton btnChooseLocation;
    private TextView tvLocationNote;

    // Track manually selected location
    private boolean isManualLocation = false;

    // Location services
    private FusedLocationProviderClient locationClient;

    private Double latitude;
    private Double longitude;
    private String locationName;
    private String deviceInfo;
    // Retrofit API
    private ApiService apiService;
    private Call<ReportResponse> submitCall;

    private CancellationTokenSource locationToken;

    private final ExecutorService geocoderExecutor =
            Executors.newSingleThreadExecutor();

    private int locationRequestId = 0;

    private final ActivityResultLauncher<Intent> locationPickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        Intent data = result.getData();
                        if (result.getResultCode() != RESULT_OK || data == null) {
                            return;
                        }
                        if (setManualLocation(
                                data.getDoubleExtra(LocationPickerActivity.EXTRA_LATITUDE, Double.NaN),
                                data.getDoubleExtra(LocationPickerActivity.EXTRA_LONGITUDE, Double.NaN),
                                data.getStringExtra(LocationPickerActivity.EXTRA_ADDRESS))) {
                            Toast.makeText(this, "Location updated successfully.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Invalid selected location.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

    private static boolean validCoordinates(double lat, double lng) {
        return Double.isFinite(lat) && Double.isFinite(lng)
                && Math.abs(lat) <= 90 && Math.abs(lng) <= 180;
    }

    private boolean setManualLocation(double lat, double lng, String address) {
        if (!validCoordinates(lat, lng)) {
            return false;
        }

        // Ignore any GPS or address lookup still running for the old point.
        int requestId = ++locationRequestId;
        if (locationToken != null) {
            locationToken.cancel();
            locationToken = null;
        }
        isManualLocation = true;
        latitude = lat;
        longitude = lng;
        String coordinates = String.format(Locale.US, "%.6f, %.6f", lat, lng);
        String label = address == null ? "" : address.trim();
        locationName = label.isEmpty() || label.length() > 255 ? coordinates : label;
        tvReportLocation.setText(locationName);
        tvCoordinates.setText(coordinates);
        updateLocationButtons();
        if (locationName.equals(coordinates)) {
            getLocationName(lat, lng, requestId);
        }
        return true;
    }

    // Location permission request
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (hasLocationPermission()) {
                            getCurrentLocation();
                        } else if (isManualLocation) {
                            Toast.makeText(this, "Permission denied. Keeping your map location.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            showLocationError("Permission denied. Choose a location on the map.");
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_report);

        // Handle system bars and keyboard
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.ime()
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

        initialiseViews();
        // Initialise Retrofit API
        apiService = ApiClient.getClient()
                .create(ApiService.class);

        locationClient =
                LocationServices.getFusedLocationProviderClient(this);

        // Get device information automatically
        deviceInfo = getDeviceInfo();

        // Back button
        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        // Refresh GPS location
        btnRefreshLocation.setOnClickListener(
                v -> useCurrentLocation()
        );

// Use current GPS location
        btnCurrentLocation.setOnClickListener(
                v -> useCurrentLocation()
        );

// Open location picker
        btnChooseLocation.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ReportActivity.this,
                    LocationPickerActivity.class
            );

            // Send existing location to the map
            if (latitude != null && longitude != null) {

                intent.putExtra(
                        LocationPickerActivity.EXTRA_LATITUDE,
                        latitude.doubleValue()
                );

                intent.putExtra(
                        LocationPickerActivity.EXTRA_LONGITUDE,
                        longitude.doubleValue()
                );
            }

            locationPickerLauncher.launch(intent);
        });

        // Category selection
        rgCategory.setOnCheckedChangeListener((group, checkedId) -> {

            tvCategoryError.setVisibility(View.GONE);

            updateDescriptionHint(checkedId);

        });

        // Validate and submit report
        btnSubmitReport.setOnClickListener(v -> {

            if (validateForm()) {
                submitReport();
            }

        });

        boolean restoredPin = savedInstanceState != null
                && savedInstanceState.getBoolean("manualLocation", false)
                && setManualLocation(
                savedInstanceState.getDouble("reportLatitude", Double.NaN),
                savedInstanceState.getDouble("reportLongitude", Double.NaN),
                savedInstanceState.getString("reportAddress"));
        if (!restoredPin) {
            updateLocationButtons();
            checkLocationPermission();
        }
    }

    // Initialise form components
    private void initialiseViews() {

        etUsername = findViewById(R.id.etUsername);
        etDescription = findViewById(R.id.etDescription);

        layoutUsername = findViewById(R.id.layoutUsername);
        layoutDescription = findViewById(R.id.layoutDescription);

        rgCategory = findViewById(R.id.rgCategory);

        tvCategoryError = findViewById(R.id.tvCategoryError);
        tvReportLocation = findViewById(R.id.tvReportLocation);
        tvCoordinates = findViewById(R.id.tvCoordinates);

        btnRefreshLocation =
                findViewById(R.id.btnRefreshLocation);

        btnSubmitReport =
                findViewById(R.id.btnSubmitReport);

        btnCurrentLocation =
                findViewById(R.id.btnCurrentLocation);

        btnChooseLocation =
                findViewById(R.id.btnChooseLocation);

        tvLocationNote =
                findViewById(R.id.tvLocationNote);
    }

    // Switch back to current GPS location
    private void useCurrentLocation() {
        // Keep the selected pin until location permission is granted.
        checkLocationPermission();
    }

    // Update location button appearance
    private void updateLocationButtons() {

        int teal = Color.parseColor("#006D6D");

        int white = Color.parseColor("#FFFFFF");

        // Current Location button
        btnCurrentLocation.setBackgroundTintList(
                ColorStateList.valueOf(
                        isManualLocation ? white : teal
                )
        );

        btnCurrentLocation.setTextColor(
                isManualLocation ? teal : white
        );

        btnCurrentLocation.setIconTint(
                ColorStateList.valueOf(
                        isManualLocation ? teal : white
                )
        );

        btnCurrentLocation.setStrokeColor(
                ColorStateList.valueOf(teal)
        );

        btnCurrentLocation.setStrokeWidth(
                Math.round(
                        getResources().getDisplayMetrics().density
                )
        );

        // Choose on Map button
        btnChooseLocation.setBackgroundTintList(
                ColorStateList.valueOf(
                        isManualLocation ? teal : white
                )
        );

        btnChooseLocation.setTextColor(
                isManualLocation ? white : teal
        );

        btnChooseLocation.setIconTint(
                ColorStateList.valueOf(
                        isManualLocation ? white : teal
                )
        );

        // Update location note
        if (isManualLocation) {

            tvLocationNote.setText(
                    "Your selected map location will be used for this report."
            );

        } else {

            tvLocationNote.setText(
                    "Your current location will be used for this report."
            );
        }
    }
    // Check device location permission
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

    // Request permission if necessary
    private void checkLocationPermission() {

        if (hasLocationPermission()) {

            getCurrentLocation();

        } else {

            permissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }
            );
        }
    }

    // Retrieve GPS coordinates
    private void getCurrentLocation() {

        if (!hasLocationPermission()) {
            return;
        }

        if (locationToken != null) {
            locationToken.cancel();
        }

        isManualLocation = false;
        updateLocationButtons();
        locationToken = new CancellationTokenSource();

        final int requestId = ++locationRequestId;

        latitude = null;
        longitude = null;
        locationName = null;

        tvReportLocation.setText(R.string.detecting_location);
        tvCoordinates.setText("");

        CurrentLocationRequest request =
                new CurrentLocationRequest.Builder()
                        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                        .setMaxUpdateAgeMillis(10000)
                        .setDurationMillis(15000)
                        .build();

        try {

            locationClient.getCurrentLocation(
                    request,
                    locationToken.getToken()
            ).addOnSuccessListener(location -> {

                if (requestId != locationRequestId
                        || isFinishing() || isDestroyed()) {
                    return;
                }

                if (location != null) {

                    latitude = location.getLatitude();
                    longitude = location.getLongitude();

                    String coordinates = String.format(
                            Locale.US,
                            "%.6f, %.6f",
                            latitude,
                            longitude
                    );

                    tvCoordinates.setText(coordinates);

                    // Use coordinates if address is unavailable
                    locationName = coordinates;

                    tvReportLocation.setText("GPS location detected");

                    getLocationName(
                            latitude,
                            longitude,
                            requestId
                    );

                } else {

                    showLocationError(
                            "Location unavailable. Tap refresh."
                    );
                }

            }).addOnFailureListener(e -> {

                if (requestId == locationRequestId
                        && !isFinishing() && !isDestroyed()) {

                    showLocationError(
                            "Unable to retrieve location."
                    );
                }
            });

        } catch (SecurityException e) {

            showLocationError("Location permission is required.");
        }
    }

    // Convert GPS coordinates into an address
    @SuppressWarnings("deprecation")
    private void getLocationName(
            double lat,
            double lng,
            int requestId
    ) {

        if (!Geocoder.isPresent()) {
            return;
        }

        Geocoder geocoder =
                new Geocoder(this, Locale.getDefault());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            try {

                geocoder.getFromLocation(
                        lat,
                        lng,
                        1,
                        addresses -> runOnUiThread(
                                () -> displayAddress(
                                        addresses,
                                        requestId
                                )
                        )
                );

            } catch (RuntimeException ignored) {
                // GPS coordinates remain available.
            }

        } else {

            geocoderExecutor.execute(() -> {

                try {

                    List<Address> addresses =
                            geocoder.getFromLocation(lat, lng, 1);

                    runOnUiThread(
                            () -> displayAddress(
                                    addresses,
                                    requestId
                            )
                    );

                } catch (IOException | RuntimeException ignored) {
                    // GPS coordinates remain available.
                }
            });
        }
    }

    // Display detected address
    private void displayAddress(
            List<Address> addresses,
            int requestId
    ) {

        if (isFinishing() || isDestroyed()
                || requestId != locationRequestId) {
            return;
        }

        if (addresses != null && !addresses.isEmpty()) {

            Address address = addresses.get(0);

            String detectedAddress = address.getAddressLine(0);

            if (detectedAddress != null
                    && !detectedAddress.trim().isEmpty()
                    && detectedAddress.length() <= 255) {

                locationName = detectedAddress;

                tvReportLocation.setText(locationName);
            }
        }
    }

    // Handle location errors
    private void showLocationError(String message) {

        latitude = null;
        longitude = null;
        locationName = null;

        tvReportLocation.setText(message);
        tvCoordinates.setText("");
    }

    // Automatically retrieve device information
    private String getDeviceInfo() {

        return Build.MANUFACTURER
                + " "
                + Build.MODEL
                + " | Android "
                + Build.VERSION.RELEASE;
    }

    // Retrieve selected report category
    private String getSelectedCategory() {

        int selectedId = rgCategory.getCheckedRadioButtonId();

        if (selectedId == R.id.rbNeedsHelp) {

            return "Needs Help";

        } else if (selectedId == R.id.rbFeedingSpot) {

            return "Feeding Spot";

        } else if (selectedId == R.id.rbAdoption) {

            return "Up for Adoption";
        }

        return null;
    }

    // Change description hint based on category
    private void updateDescriptionHint(int checkedId) {

        if (checkedId == R.id.rbNeedsHelp) {

            etDescription.setHint(
                    "Describe the animal, injuries and condition..."
            );

        } else if (checkedId == R.id.rbFeedingSpot) {

            etDescription.setHint(
                    "Describe the animals, quantity and feeding schedule..."
            );

        } else if (checkedId == R.id.rbAdoption) {

            etDescription.setHint(
                    "Describe the animal, age, condition and contact person..."
            );
        }
    }

    // Validate all form inputs
    private boolean validateForm() {

        boolean isValid = true;

        String username = etUsername.getText() == null
                ? ""
                : etUsername.getText().toString().trim();

        String description = etDescription.getText() == null
                ? ""
                : etDescription.getText().toString().trim();

        // Clear previous errors
        layoutUsername.setError(null);
        layoutDescription.setError(null);

        tvCategoryError.setVisibility(View.GONE);

        // Validate username
        if (username.isEmpty()) {

            layoutUsername.setError("Please enter your name.");

            isValid = false;

        } else if (username.length() > 100) {

            layoutUsername.setError(
                    "Name cannot exceed 100 characters."
            );

            isValid = false;
        }

        // Validate category
        if (getSelectedCategory() == null) {

            tvCategoryError.setText(
                    "Please select a report category."
            );

            tvCategoryError.setVisibility(View.VISIBLE);

            isValid = false;
        }

        // Validate description
        if (description.isEmpty()) {

            layoutDescription.setError(
                    "Please enter a description."
            );

            isValid = false;

        } else if (description.length() < 5) {

            layoutDescription.setError(
                    "Description must contain at least 5 characters."
            );

            isValid = false;

        } else if (description.length() > 2000) {

            layoutDescription.setError(
                    "Description cannot exceed 2000 characters."
            );

            isValid = false;
        }

        // A point selected on the map does not require device location access.
        if ((!isManualLocation && !hasLocationPermission())
                || latitude == null || longitude == null
                || !validCoordinates(latitude, longitude)
                || locationName == null || locationName.trim().isEmpty()
                || locationName.length() > 255) {

            Toast.makeText(
                    this,
                    "Use your current location or choose a location on the map.",
                    Toast.LENGTH_LONG
            ).show();

            isValid = false;
        }

        return isValid;
    }

    // Submit report to Laravel REST API
    private void submitReport() {

        if (submitCall != null) {
            return;
        }

        String username =
                etUsername.getText().toString().trim();

        String description =
                etDescription.getText().toString().trim();

        String category = getSelectedCategory();

        // Create request object
        ReportRequest reportRequest = new ReportRequest(
                username,
                category,
                description,
                locationName,
                latitude,
                longitude,
                deviceInfo
        );

        // Prevent duplicate submission
        btnSubmitReport.setEnabled(false);
        btnRefreshLocation.setEnabled(false);
        btnCurrentLocation.setEnabled(false);
        btnChooseLocation.setEnabled(false);
        btnSubmitReport.setText(R.string.submitting);

        // Send HTTP POST request
        submitCall = apiService.submitReport(reportRequest);

        submitCall.enqueue(new Callback<ReportResponse>() {

            @Override
            public void onResponse(
                    Call<ReportResponse> call,
                    Response<ReportResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                resetSubmitButton();

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()) {

                    Toast.makeText(
                            ReportActivity.this,
                            "Animal report submitted successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    // Notify MainActivity
                    setResult(RESULT_OK);

                    // Return to homepage
                    finish();

                } else if (response.code() == 422) {

                    Toast.makeText(
                            ReportActivity.this,
                            "Please check your report details.",
                            Toast.LENGTH_LONG
                    ).show();

                } else {

                    Toast.makeText(
                            ReportActivity.this,
                            "Submission failed. Error: "
                                    + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ReportResponse> call,
                    Throwable t
            ) {

                if (call.isCanceled()
                        || isFinishing()
                        || isDestroyed()) {
                    return;
                }

                resetSubmitButton();

                Log.e("PawsMapAPI", "Submission failed", t);

                Toast.makeText(
                        ReportActivity.this,
                        "Unable to confirm submission. Check your connection and report list before retrying.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // Reset submit button after request
    private void resetSubmitButton() {

        submitCall = null;

        btnSubmitReport.setEnabled(true);
        btnRefreshLocation.setEnabled(true);
        btnCurrentLocation.setEnabled(true);
        btnChooseLocation.setEnabled(true);

        btnSubmitReport.setText(R.string.submit_report);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (isManualLocation && latitude != null && longitude != null) {
            outState.putBoolean("manualLocation", true);
            outState.putDouble("reportLatitude", latitude);
            outState.putDouble("reportLongitude", longitude);
            outState.putString("reportAddress", locationName);
        }
    }

    @Override
    protected void onDestroy() {

        if (locationToken != null) {
            locationToken.cancel();
        }

        if (submitCall != null) {
            submitCall.cancel();
        }

        geocoderExecutor.shutdownNow();

        super.onDestroy();
    }
}
