package com.ict602.pawsmap;

import android.Manifest;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Looper;
import android.text.TextUtils;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.io.IOException;
import android.location.Location;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.ict602.pawsmap.api.ApiClient;
import com.ict602.pawsmap.api.ApiService;
import com.ict602.pawsmap.models.Report;
import com.ict602.pawsmap.models.ReportListResponse;
import com.ict602.pawsmap.utils.MarkerUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import android.widget.RadioButton;

import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.ScrollView;

import java.util.LinkedHashMap;

import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;

public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback {
    private GoogleMap googleMap;

    // Refresh button and loading animation
    private View btnRefresh;
    private RotateAnimation refreshAnimation;
    // Group reports with identical GPS coordinates
    private final Map<LatLng, List<Report>> groupedReports =
            new LinkedHashMap<>();
    // Laravel API
    private ApiService apiService;

    private Call<ReportListResponse> reportsCall;

    // Store downloaded reports
    private final List<Report> reportList =
            new ArrayList<>();

    // Store report markers
    private final List<Marker> reportMarkers =
            new ArrayList<>();

    // Reuse category marker icons
    private final Map<String, BitmapDescriptor> markerIcons =
            new HashMap<>();

    // Empty state message
    private TextView tvEmptyReports;
    private BottomSheetBehavior<LinearLayout> bottomSheetBehavior;
    private LinearLayout bottomSheet;

    private FusedLocationProviderClient fusedLocationClient;

    // Default camera location: UiTM Shah Alam
    private static final LatLng DEFAULT_LOCATION =
            new LatLng(3.0699, 101.5037);

    private static final float DEFAULT_ZOOM = 15f;

    private final ActivityResultLauncher<Intent> reportLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadReports();
                        }
                    });

    // Request location permissions
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (hasLocationPermission()) {
                            enableUserLocation();
                        } else {
                            clearLocation("Location off · Tap to allow");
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
        locationLabel = findViewById(R.id.tvCurrentLocation);
        locationLabel.setMaxLines(1);
        locationLabel.setEllipsize(TextUtils.TruncateAt.END);
        locationLabel.setText("Detecting location…");
        locationLabel.setOnClickListener(v -> retryLocation());
        // Initialise Laravel REST API
        apiService = ApiClient.getClient()
                .create(ApiService.class);

// Initialise empty state
        tvEmptyReports = findViewById(R.id.tvEmptyReports);
// Initialise refresh button
        btnRefresh = findViewById(R.id.btnRefresh);

// Initialise loading animation
        refreshAnimation = new RotateAnimation(
                0f,
                360f,
                Animation.RELATIVE_TO_SELF,
                0.5f,
                Animation.RELATIVE_TO_SELF,
                0.5f
        );

        refreshAnimation.setDuration(900);

        refreshAnimation.setInterpolator(
                new LinearInterpolator()
        );

        refreshAnimation.setRepeatCount(
                Animation.INFINITE
        );

// Manual refresh
        btnRefresh.setOnClickListener(v -> {

            if (reportsCall == null && googleMap != null) {

                loadReports(true);
            }
        });

        // Open Report Animal Form
        findViewById(R.id.btnReportAnimal).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    ReportActivity.class
            );

            reportLauncher.launch(intent);

        });

        // Initialise draggable bottom sheet
        setupBottomSheet();
        // Open About PawsMap
        findViewById(R.id.btnAbout)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            MainActivity.this,
                            AboutActivity.class
                    );

                    startActivity(intent);
                });
        setupNearby(savedInstanceState);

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
        googleMap.setOnCameraMoveStartedListener(reason -> {
            if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                centerNextFix = false;
            }
        });
        // Adjust map for bottom sheet
        bottomSheet.post(this::updateMapPadding);

        // Default map type
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

// Handle single and multiple reports
        googleMap.setOnMarkerClickListener(marker -> {

            Object tag = marker.getTag();

            if (!(tag instanceof LatLng)) {
                return false;
            }

            List<Report> reports =
                    groupedReports.get((LatLng) tag);

            if (reports == null || reports.isEmpty()) {
                return false;
            }

            // Single report
            if (reports.size() == 1) {

                showReportDetails(reports.get(0));

            } else {

                // Multiple reports at the same location
                showLocationReports(
                        new ArrayList<>(reports)
                );
            }

            return true;
        });
        // Map controls
        googleMap.getUiSettings().setZoomControlsEnabled(true);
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

        // Retrieve animal reports from Laravel
        loadReports();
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

    private TextView locationLabel;
    private Location userLocation;
    private boolean screenActive;
    private boolean centerNextFix = true;
    private int lookupVersion;
    private LocationCallback activeCallback;
    private final ExecutorService geocodeWorker = Executors.newSingleThreadExecutor();

    private final Runnable noFix = () -> {
        if (screenActive && userLocation == null) {
            locationLabel.setText("Location unavailable · Tap to retry");
        }
    };

    @Override
    protected void onStart() {
        super.onStart();
        screenActive = true;
        if (googleMap != null) enableUserLocation();
    }

    @Override
    protected void onStop() {
        screenActive = false;
        stopTracking();
        super.onStop();
    }

    private void stopTracking() {
        lookupVersion++;
        locationLabel.removeCallbacks(noFix);
        if (activeCallback != null) {
            fusedLocationClient.removeLocationUpdates(activeCallback);
            activeCallback = null;
        }
    }

    private void retryLocation() {
        if (googleMap == null) return;
        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }
        stopTracking();
        centerNextFix = true;
        enableUserLocation();
    }

    private void enableUserLocation() {
        if (!screenActive || googleMap == null || activeCallback != null) return;
        if (!hasLocationPermission()) {
            clearLocation("Location off · Tap to allow");
            return;
        }
        clearLocation("Detecting location…");
        locationLabel.postDelayed(noFix, 15000L);
        try {
            googleMap.setMyLocationEnabled(true);
            googleMap.getUiSettings().setMyLocationButtonEnabled(true);
            LocationRequest request = new LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY, 15000L)
                    .setMinUpdateIntervalMillis(5000L)
                    .setMinUpdateDistanceMeters(25f)
                    .setMaxUpdateAgeMillis(10000L)
                    .build();
            LocationCallback callback = new LocationCallback() {
                @Override public void onLocationResult(@NonNull LocationResult result) {
                    Location fix = result.getLastLocation();
                    if (this != activeCallback || !screenActive || fix == null) return;
                    locationLabel.removeCallbacks(noFix);
                    userLocation = fix;
                    renderNearby(false);
                    resolveLabel(fix);
                    if (centerNextFix) {
                        centerNextFix = false;
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                                new LatLng(fix.getLatitude(), fix.getLongitude()), 17f));
                    }
                }
            };
            activeCallback = callback;
            fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                    .addOnFailureListener(error -> {
                        if (activeCallback != callback) return;
                        stopTracking();
                        clearLocation("Location unavailable · Tap to retry");
                    });
        } catch (SecurityException denied) {
            stopTracking();
            clearLocation("Location off · Tap to allow");
        }
    }

    private void clearLocation(String message) {
        locationLabel.setText(message);
        if (userLocation != null) {
            userLocation = null;
            renderNearby(false);
        }
    }

    private void resolveLabel(Location fix) {
        final int version = ++lookupVersion;
        double lat = fix.getLatitude(), lng = fix.getLongitude();
        // Show coordinates until a usable place name arrives.
        locationLabel.setText(String.format(Locale.US, "%.5f, %.5f", lat, lng));
        try {
            if (!Geocoder.isPresent()) return;
            Geocoder coder = new Geocoder(getApplicationContext(), Locale.getDefault());
            if (Build.VERSION.SDK_INT >= 33) {
                coder.getFromLocation(lat, lng, 1, addresses -> applyAddress(version, addresses));
            } else {
                geocodeWorker.execute(() -> resolveLegacy(coder, lat, lng, version));
            }
        } catch (RuntimeException unavailable) {
            // The coordinates remain visible when the provider is unavailable.
        }
    }

    @SuppressWarnings("deprecation")
    private void resolveLegacy(Geocoder coder, double lat, double lng, int version) {
        try {
            applyAddress(version, coder.getFromLocation(lat, lng, 1));
        } catch (IOException | RuntimeException unavailable) {
            // Keep the coordinates if the geocoder cannot provide an address.
        }
    }

    private void applyAddress(int version, List<Address> addresses) {
        if (addresses == null || addresses.isEmpty() || addresses.get(0) == null) return;
        Address address = addresses.get(0);
        String city = firstName(address.getLocality(), address.getSubAdminArea(),
                address.getSubLocality(), address.getThoroughfare());
        String region = firstName(address.getAdminArea(), address.getCountryName());
        String place = city.isEmpty() ? region : city;
        if (!region.isEmpty() && !city.isEmpty() && !city.equalsIgnoreCase(region)) {
            place += ", " + region;
        }
        final String label = place;
        runOnUiThread(() -> {
            if (screenActive && version == lookupVersion && !label.isEmpty()) {
                locationLabel.setText(label);
            }
        });
    }

    private static String firstName(String... names) {
        for (String name : names) {
            if (name != null && !name.trim().isEmpty()) return name.trim();
        }
        return "";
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

    // Start refresh animation
    private void startRefreshAnimation() {

        if (btnRefresh == null || refreshAnimation == null) {
            return;
        }

        btnRefresh.setEnabled(false);
        btnRefresh.setAlpha(0.7f);

        btnRefresh.startAnimation(refreshAnimation);
    }

    // Stop refresh animation
    private void stopRefreshAnimation() {

        if (btnRefresh == null) {
            return;
        }

        btnRefresh.clearAnimation();
        btnRefresh.setAlpha(1f);
        btnRefresh.setEnabled(true);
    }

    // Retrieve reports from Laravel REST API
    // Automatic loading
    private void loadReports() {

        loadReports(false);
    }

    // Retrieve reports from Laravel REST API
    private void loadReports(boolean manualRefresh) {

        if (googleMap == null) {
            return;
        }

        // Cancel previous request if necessary
        if (reportsCall != null) {
            reportsCall.cancel();
        }

        startRefreshAnimation();

        // Show loading message during initial loading
        if (!reportsLoaded) {

            tvEmptyReports.setVisibility(View.VISIBLE);

            tvEmptyReports.setText(
                    "Loading reports..."
            );
        }

        reportsCall = apiService.getReports();

        reportsCall.enqueue(
                new Callback<ReportListResponse>() {

                    @Override
                    public void onResponse(
                            Call<ReportListResponse> call,
                            Response<ReportListResponse> response
                    ) {

                        if (call != reportsCall
                                || isFinishing()
                                || isDestroyed()) {

                            return;
                        }

                        reportsCall = null;

                        stopRefreshAnimation();

                        ReportListResponse body = response.body();

                        if (response.isSuccessful()
                                && body != null
                                && body.isSuccess()
                                && body.getData() != null) {

                            // Update downloaded reports
                            reportList.clear();

                            reportList.addAll(
                                    body.getData()
                            );

                            reportsLoaded = true;

                            // Update report cards and markers
                            renderNearby();

                            // Show feedback for manual refresh only
                            if (manualRefresh) {

                                Toast.makeText(
                                        MainActivity.this,
                                        "Reports refreshed successfully.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                        } else {

                            showReportLoadingError();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ReportListResponse> call,
                            Throwable t
                    ) {

                        if (call.isCanceled()
                                || call != reportsCall
                                || isFinishing()
                                || isDestroyed()) {

                            return;
                        }

                        reportsCall = null;

                        stopRefreshAnimation();

                        showReportLoadingError();
                    }
                }
        );
    }

    private static void styleCategory(String category, ImageView symbol, TextView heading) {
        int icon = R.drawable.ic_location;
        int color = 0xFF006D6D;
        if ("Needs Help".equals(category)) {
            icon = R.drawable.ic_needs_help;
            color = 0xFFC62828;
        } else if ("Feeding Spot".equals(category)) {
            icon = R.drawable.ic_feeding_spot;
            color = 0xFF996000;
        } else if ("Up for Adoption".equals(category)) {
            icon = R.drawable.ic_adoption;
            color = 0xFF7B30A4;
        }
        symbol.setImageResource(icon);
        symbol.setColorFilter(color);
        heading.setTextColor(color);
    }

    private BottomSheetDialog details;

    private void showReportDetails(Report report) {
        if (isFinishing() || isDestroyed() || details != null) return;
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View panel = getLayoutInflater().inflate(R.layout.sheet_paws_details, null);
        dialog.setContentView(panel);
        details = dialog;
        TextView heading = panel.findViewById(R.id.pawsDetailTitle);
        heading.setText(displayText(report.getCategory()));
        styleCategory(report.getCategory(), panel.findViewById(R.id.pawsDetailIcon), heading);
        TextView description = panel.findViewById(R.id.pawsDetailDescription);
        description.setText(displayText(report.getDescription()));
        TextView address = panel.findViewById(R.id.pawsDetailAddress);
        address.setText(displayText(report.getLocation()));
        TextView author = panel.findViewById(R.id.pawsDetailAuthor);
        author.setText(displayText(report.getUsername()));
        TextView date = panel.findViewById(R.id.pawsDetailDate);
        date.setText(formatDate(report.getCreatedAt()));
        TextView distance = panel.findViewById(R.id.pawsDetailDistance);
        Float meters = distances.get(report);
        if (meters == null) {
            distance.setVisibility(View.GONE);
        } else {
            distance.setText(meters < 1000 ? Math.round(meters) + " m away"
                    : String.format(Locale.getDefault(), "%.1f km away", meters / 1000f));
        }
        panel.findViewById(R.id.pawsDetailClose).setOnClickListener(v -> dialog.dismiss());
        panel.findViewById(R.id.pawsDetailMap).setOnClickListener(v -> {
            dialog.dismiss();
            centerNextFix = false;
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            LatLng point = new LatLng(report.getLatitude(), report.getLongitude());
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(point, 18f));
        });
        dialog.setOnDismissListener(d -> {
            if (details == dialog) details = null;
        });
        dialog.setOnShowListener(d -> {
            View sheet = (View) panel.getParent();
            sheet.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        });
        dialog.show();
    }

    private static String displayText(String text) {
        return text == null || text.trim().isEmpty() ? "Unavailable" : text.trim();
    }

    // Laravel returns UTC timestamps with optional fractional seconds.
    private static String formatDate(String value) {

        if (value == null ||
                value.length() < 20 ||
                !value.endsWith("Z")) {

            return displayText(value);
        }

        // Read UTC timestamp from Laravel
        SimpleDateFormat inputFormat =
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss",
                        Locale.US
                );

        inputFormat.setTimeZone(
                TimeZone.getTimeZone("UTC")
        );

        inputFormat.setLenient(false);

        try {

            Date date = inputFormat.parse(
                    value.substring(0, 19)
            );

            if (date == null) {
                return value;
            }

            // Convert to Malaysia Time
            SimpleDateFormat outputFormat =
                    new SimpleDateFormat(
                            "dd MMM yyyy, h:mm a",
                            Locale.US
                    );

            outputFormat.setTimeZone(
                    TimeZone.getTimeZone("Asia/Kuala_Lumpur")
            );

            return outputFormat.format(date) + " (MYT)";

        } catch (ParseException e) {

            return value;
        }
    }

    // Display animal reports on Google Maps
    private void displayReportMarkers() {

        if (googleMap == null) {
            return;
        }

        // Remove existing report markers
        for (Marker marker : reportMarkers) {
            marker.remove();
        }

        reportMarkers.clear();
        groupedReports.clear();

        // Group visible reports by GPS coordinates
        for (Report report : visibleReports) {

            if (report == null) {
                continue;
            }

            LatLng location = new LatLng(
                    report.getLatitude(),
                    report.getLongitude()
            );

            groupedReports
                    .computeIfAbsent(
                            location,
                            key -> new ArrayList<>()
                    )
                    .add(report);
        }

        // Create one marker for each unique location
        for (Map.Entry<LatLng, List<Report>> entry
                : groupedReports.entrySet()) {

            LatLng location = entry.getKey();

            List<Report> reports = entry.getValue();

            if (reports.isEmpty()) {
                continue;
            }

            Report firstReport = reports.get(0);

            String category = firstReport.getCategory();

            // Prioritise urgent reports
            for (Report report : reports) {

                if ("Needs Help".equals(report.getCategory())) {

                    category = "Needs Help";
                    break;
                }
            }

            // Reuse existing marker icons
            BitmapDescriptor icon = markerIcons.get(category);

            if (icon == null) {

                icon = MarkerUtils.createMarker(
                        this,
                        category
                );

                markerIcons.put(category, icon);
            }

            String title;

            String snippet;

            if (reports.size() == 1) {

                title = category;

                snippet = firstReport.getDescription();

            } else {

                title = reports.size()
                        + " Reports at This Location";

                snippet = "Tap to view all reports";
            }

            MarkerOptions options = new MarkerOptions()
                    .position(location)
                    .title(title)
                    .snippet(snippet)
                    .icon(icon)
                    .anchor(0.5f, 0.96f);

            Marker marker = googleMap.addMarker(options);

            if (marker != null) {

                marker.setTag(location);

                reportMarkers.add(marker);
            }
        }
    }

    // Display multiple reports at the same location
    private void showLocationReports(List<Report> reports) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        BottomSheetDialog dialog =
                new BottomSheetDialog(this);

        // Main container
        LinearLayout container = new LinearLayout(this);

        container.setOrientation(LinearLayout.VERTICAL);

        container.setBackgroundResource(
                R.drawable.paws_detail_panel
        );

        container.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(28)
        );

        // Drag handle
        View handle = new View(this);

        handle.setBackgroundResource(
                R.drawable.paws_detail_handle
        );

        LinearLayout.LayoutParams handleParams =
                new LinearLayout.LayoutParams(
                        dp(40),
                        dp(4)
                );

        handleParams.gravity =
                android.view.Gravity.CENTER_HORIZONTAL;

        handleParams.bottomMargin = dp(18);

        container.addView(handle, handleParams);

        // Header
        LinearLayout header = new LinearLayout(this);

        header.setOrientation(LinearLayout.HORIZONTAL);

        header.setGravity(
                android.view.Gravity.CENTER_VERTICAL
        );

        // Title
        TextView title = new TextView(this);

        title.setText(
                reports.size() + " Reports at This Location"
        );

        title.setTextSize(19);

        title.setTextColor(
                Color.parseColor("#006D6D")
        );

        title.setTypeface(
                title.getTypeface(),
                Typeface.BOLD
        );

        header.addView(
                title,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        // Close button
        android.widget.ImageButton closeButton =
                new android.widget.ImageButton(this);

        closeButton.setImageResource(R.drawable.ic_close);

        closeButton.setColorFilter(
                Color.parseColor("#006D6D")
        );

        closeButton.setBackgroundColor(Color.TRANSPARENT);

        closeButton.setContentDescription("Close reports");

        closeButton.setOnClickListener(v -> dialog.dismiss());

        header.addView(
                closeButton,
                new LinearLayout.LayoutParams(
                        dp(48),
                        dp(48)
                )
        );

        container.addView(header);

        // Location information
        TextView location = new TextView(this);

        location.setText(
                displayText(reports.get(0).getLocation())
        );

        location.setTextSize(13);

        location.setTextColor(
                Color.parseColor("#637573")
        );

        location.setPadding(
                0,
                dp(4),
                0,
                dp(16)
        );

        container.addView(location);

        // Display each report
        for (Report report : reports) {

            View item = getLayoutInflater().inflate(
                    R.layout.item_nearby_paws,
                    container,
                    false
            );

            NearbyHolder holder = new NearbyHolder(item);

            String category = report.getCategory();

            holder.category.setText(
                    displayText(category)
            );

            styleCategory(
                    category,
                    holder.icon,
                    holder.category
            );

            holder.description.setText(
                    displayText(report.getDescription())
            );

            holder.author.setText(
                    displayText(report.getUsername())
                            + "  •  "
                            + formatDate(report.getCreatedAt())
            );

            // Location already shown in header
            holder.place.setVisibility(View.GONE);

            // Display distance
            Float meters = distances.get(report);

            if (meters != null) {

                holder.distance.setVisibility(View.VISIBLE);

                holder.distance.setText(
                        meters < 1000
                                ? Math.round(meters) + " m"
                                : String.format(
                                Locale.getDefault(),
                                "%.1f km",
                                meters / 1000f
                        )
                );

            } else {

                holder.distance.setVisibility(View.GONE);
            }

            // Open selected report
            item.setOnClickListener(v -> {

                dialog.dismiss();

                showReportDetails(report);
            });

            container.addView(item);
        }

        // Scrollable content
        ScrollView scrollView = new ScrollView(this);

        scrollView.addView(container);

        dialog.setContentView(scrollView);

        // Rounded bottom sheet
        dialog.setOnShowListener(d -> {

            View sheet = (View) scrollView.getParent();

            sheet.setBackgroundColor(Color.TRANSPARENT);

            dialog.getBehavior().setState(
                    BottomSheetBehavior.STATE_EXPANDED
            );
        });

        dialog.show();
    }

    // Convert dp into pixels
    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // Handle API connection errors
    private void showReportLoadingError() {
        if (!reportsLoaded) {
            tvEmptyReports.setVisibility(View.VISIBLE);

            tvEmptyReports.setText(
                    "Could not load reports. Tap refresh to retry."
            );
        }

        Toast.makeText(
                this,
                "Unable to refresh reports. Check your connection.",
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onDestroy() {
        stopRefreshAnimation();

        if (reportsCall != null) {
            reportsCall.cancel();
        }

        if (details != null) {
            details.dismiss();
        }

        geocodeWorker.shutdownNow();

        super.onDestroy();
    }
    private final String[] categories = {"All categories", "Needs Help", "Feeding Spot", "Up for Adoption"};
    private int filterIndex;
    private boolean reportsLoaded;
    private RecyclerView nearby;
    private final List<Report> visibleReports = new ArrayList<>();
    private final Map<Report, Float> distances = new HashMap<>();
    private final NearbyAdapter adapter = new NearbyAdapter();

    private void setupNearby(Bundle state) {

        nearby = findViewById(R.id.rvNearbyReports);

        nearby.setLayoutManager(
                new LinearLayoutManager(this)
        );

        nearby.setAdapter(adapter);
        nearby.setVisibility(View.GONE);

        if (state != null) {
            filterIndex = state.getInt("category", 0);
        }

        View filter = findViewById(R.id.btnFilter);

        filter.setContentDescription(
                "Filter reports: " + categories[filterIndex]
        );

        filter.setSelected(filterIndex != 0);

        filter.setOnClickListener(v -> showFilterBottomSheet());
    }

    private void showFilterBottomSheet() {

        BottomSheetDialog dialog =
                new BottomSheetDialog(this);

        View panel = getLayoutInflater().inflate(
                R.layout.sheet_filter_reports,
                null
        );

        dialog.setContentView(panel);

        LinearLayout container =
                panel.findViewById(R.id.filterOptionsContainer);

        panel.findViewById(R.id.btnCloseFilter)
                .setOnClickListener(v -> dialog.dismiss());

        for (int i = 0; i < categories.length; i++) {

            final int index = i;

            View item = getLayoutInflater().inflate(
                    R.layout.item_filter_category,
                    container,
                    false
            );

            ImageView icon =
                    item.findViewById(R.id.ivFilterIcon);

            TextView title =
                    item.findViewById(R.id.tvFilterCategory);

            TextView count =
                    item.findViewById(R.id.tvFilterCount);

            RadioButton radio =
                    item.findViewById(R.id.rbFilterSelected);

            // Category name
            title.setText(categories[index]);

            // Category icon and colour
            if (index == 0) {

                icon.setImageResource(R.drawable.ic_filter);
                icon.setColorFilter(0xFF006D6D);
                title.setTextColor(0xFF006D6D);

            } else {

                styleCategory(
                        categories[index],
                        icon,
                        title
                );
            }

            // Count reports by category
            int total = 0;

            for (Report report : reportList) {

                if (report == null) {
                    continue;
                }

                if (index == 0 ||
                        categories[index].equals(
                                report.getCategory()
                        )) {

                    total++;
                }
            }

            count.setText(String.valueOf(total));

            // Highlight selected category
            boolean selected = index == filterIndex;

            radio.setChecked(selected);
            item.setSelected(selected);

            if (selected) {

                item.setBackgroundResource(
                        R.drawable.bg_category_selected
                );

            } else {

                item.setBackgroundResource(
                        R.drawable.bg_form_card
                );
            }

            // Apply selected filter
            item.setOnClickListener(v -> {

                filterIndex = index;

                View filter = findViewById(R.id.btnFilter);

                filter.setSelected(index != 0);

                filter.setContentDescription(
                        "Filter reports: " + categories[index]
                );

                renderNearby();

                nearby.scrollToPosition(0);

                dialog.dismiss();
            });

            container.addView(item);
        }

        // Rounded background and expanded state
        dialog.setOnShowListener(d -> {

            View sheet = (View) panel.getParent();

            sheet.setBackgroundColor(
                    android.graphics.Color.TRANSPARENT
            );

            dialog.getBehavior().setState(
                    BottomSheetBehavior.STATE_EXPANDED
            );
        });

        dialog.show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        state.putInt("category", filterIndex);
        super.onSaveInstanceState(state);
    }

    private void renderNearby() {
        renderNearby(true);
    }

    private void renderNearby(boolean updateMarkers) {
        if (!reportsLoaded || googleMap == null) return;
        visibleReports.clear();
        distances.clear();
        float[] meters = new float[1];
        for (Report report : reportList) {
            if (report == null) continue;
            if (filterIndex != 0 && !categories[filterIndex].equals(report.getCategory())) continue;
            Double lat = report.getLatitude();
            Double lng = report.getLongitude();
            if (lat == null || lng == null || !Double.isFinite(lat) || !Double.isFinite(lng)
                    || Math.abs(lat) > 90 || Math.abs(lng) > 180) continue;
            visibleReports.add(report);
            if (userLocation != null) {
                Location.distanceBetween(userLocation.getLatitude(), userLocation.getLongitude(),
                        lat, lng, meters);
                distances.put(report, meters[0]);
            }
        }
        if (userLocation != null) {
            visibleReports.sort((a, b) -> Float.compare(distances.get(a), distances.get(b)));
        }
        if (updateMarkers) displayReportMarkers();
        adapter.notifyDataSetChanged();
        boolean empty = visibleReports.isEmpty();
        nearby.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmptyReports.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) tvEmptyReports.setText(filterIndex == 0 ? "No reports found."
                : "No reports for " + categories[filterIndex] + ". Try another category.");
    }

    private void focusReport(Report report) {
        centerNextFix = false;
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
        LatLng point = new LatLng(report.getLatitude(), report.getLongitude());
        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(point, 18f));
        showReportDetails(report);
    }

    private static class NearbyHolder extends RecyclerView.ViewHolder {
        final TextView category, distance, description, place, author;
        final ImageView icon;

        NearbyHolder(View view) {
            super(view);
            category = view.findViewById(R.id.nearCategory);
            distance = view.findViewById(R.id.nearDistance);
            description = view.findViewById(R.id.nearDescription);
            place = view.findViewById(R.id.nearPlace);
            author = view.findViewById(R.id.nearAuthor);
            icon = view.findViewById(R.id.nearIcon);
        }
    }

    private class NearbyAdapter extends RecyclerView.Adapter<NearbyHolder> {
        @NonNull @Override
        public NearbyHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new NearbyHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_nearby_paws, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull NearbyHolder holder, int position) {
            Report report = visibleReports.get(position);
            String category = report.getCategory();
            holder.category.setText(displayText(category));
            styleCategory(category, holder.icon, holder.category);
            Float meters = distances.get(report);
            holder.distance.setVisibility(meters == null ? View.GONE : View.VISIBLE);
            if (meters != null) {
                holder.distance.setText(meters < 1000 ? Math.round(meters) + " m"
                        : String.format(Locale.getDefault(), "%.1f km", meters / 1000f));
            }
            holder.description.setText(displayText(report.getDescription()));
            holder.place.setText(displayText(report.getLocation()));
            holder.author.setText(displayText(report.getUsername()) + "  ·  "
                    + formatDate(report.getCreatedAt()));
            holder.itemView.setOnClickListener(v -> focusReport(report));
        }

        @Override
        public int getItemCount() {
            return visibleReports.size();
        }
    }

}
