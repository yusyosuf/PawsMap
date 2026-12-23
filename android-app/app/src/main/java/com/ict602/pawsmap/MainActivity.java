package com.ict602.pawsmap;

import android.Manifest;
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

public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback {
    private GoogleMap googleMap;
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
        // Initialise Laravel REST API
        apiService = ApiClient.getClient()
                .create(ApiService.class);

// Initialise empty state
        tvEmptyReports = findViewById(R.id.tvEmptyReports);

// Refresh reports
        findViewById(R.id.btnRefresh)
                .setOnClickListener(v -> loadReports());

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
        // Adjust map for bottom sheet
        bottomSheet.post(this::updateMapPadding);

        // Default map type
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        googleMap.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (!(tag instanceof Report)) {
                return false;
            }
            showReportDetails((Report) tag);
            return true;
        });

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

                    userLocation = location;
                    renderNearby();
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

    // Retrieve reports from Laravel REST API
    private void loadReports() {
        if (googleMap == null) {
            return;
        }

        if (reportsCall != null) {
            reportsCall.cancel();
        }

        if (!reportsLoaded) {
            tvEmptyReports.setVisibility(View.VISIBLE);

            tvEmptyReports.setText(
                    "Loading reports…"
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

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isSuccess()
                                && response.body().getData() != null) {
                            reportList.clear();

                            reportList.addAll(
                                    response.body().getData()
                            );

                            reportsLoaded = true;
                            renderNearby();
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

                        showReportLoadingError();
                    }
                });
    }

    private void showReportDetails(Report report) {
        String message = displayText(report.getDescription())
                + "\n\nReported by: " + displayText(report.getUsername())
                + "\nReported on: " + formatDate(report.getCreatedAt())
                + "\n\nLocation: " + displayText(report.getLocation());
        new AlertDialog.Builder(this)
                .setTitle(displayText(report.getCategory()))
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static String displayText(String text) {
        return text == null || text.trim().isEmpty() ? "Unavailable" : text.trim();
    }

    // Laravel returns UTC timestamps with optional fractional seconds.
    private static String formatDate(String value) {
        if (value == null || value.length() < 20 || !value.endsWith("Z")) {
            return displayText(value);
        }
        SimpleDateFormat utc = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        utc.setTimeZone(TimeZone.getTimeZone("UTC"));
        utc.setLenient(false);
        try {
            Date date = utc.parse(value.substring(0, 19));
            return date == null ? value : new SimpleDateFormat(
                    "dd MMM yyyy, h:mm a", Locale.getDefault()).format(date);
        } catch (ParseException ignored) {
            return value;
        }
    }

    // Display animal reports on Google Maps
    private void displayReportMarkers() {
        if (googleMap == null) {
            return;
        }

        // Remove previous report markers
        for (Marker marker : reportMarkers) {
            marker.remove();
        }

        reportMarkers.clear();

        // Display downloaded reports
        for (Report report : visibleReports) {
            if (report == null) continue;
            Double lat = report.getLatitude();
            Double lng = report.getLongitude();
            if (lat == null || lng == null || !Double.isFinite(lat) || !Double.isFinite(lng)
                    || Math.abs(lat) > 90 || Math.abs(lng) > 180) continue;
            LatLng reportLocation = new LatLng(lat, lng);

            String category = report.getCategory();

            BitmapDescriptor icon = markerIcons.get(category);

            if (icon == null) {
                icon = MarkerUtils.createMarker(
                        this,
                        category
                );

                markerIcons.put(category, icon);
            }

            MarkerOptions options = new MarkerOptions()
                    .position(reportLocation)
                    .title(category)
                    .snippet(report.getDescription())
                    .icon(icon)
                    .anchor(0.5f, 0.96f);

            Marker marker = googleMap.addMarker(options);

            if (marker != null) {
                marker.setTag(report);

                reportMarkers.add(marker);
            }
        }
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
        if (reportsCall != null) {
            reportsCall.cancel();
        }

        super.onDestroy();
    }
    private final String[] categories = {"All categories", "Needs Help", "Feeding Spot", "Up for Adoption"};
    private int filterIndex;
    private Location userLocation;
    private boolean reportsLoaded;
    private RecyclerView nearby;
    private final List<Report> visibleReports = new ArrayList<>();
    private final Map<Report, Float> distances = new HashMap<>();
    private final NearbyAdapter adapter = new NearbyAdapter();

    private void setupNearby(Bundle state) {
        nearby = findViewById(R.id.rvNearbyReports);
        nearby.setLayoutManager(new LinearLayoutManager(this));
        nearby.setAdapter(adapter);
        nearby.setVisibility(View.GONE);
        if (state != null) filterIndex = state.getInt("category", 0);
        View filter = findViewById(R.id.btnFilter);
        filter.setContentDescription("Filter reports: " + categories[filterIndex]);
        filter.setSelected(filterIndex != 0);
        filter.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Filter reports")
                .setSingleChoiceItems(categories, filterIndex, (dialog, index) -> {
                    filterIndex = index;
                    filter.setSelected(index != 0);
                    filter.setContentDescription("Filter reports: " + categories[index]);
                    dialog.dismiss();
                    renderNearby();
                    nearby.scrollToPosition(0);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        state.putInt("category", filterIndex);
        super.onSaveInstanceState(state);
    }

    private void renderNearby() {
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
        displayReportMarkers();
        adapter.notifyDataSetChanged();
        boolean empty = visibleReports.isEmpty();
        nearby.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmptyReports.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) tvEmptyReports.setText(filterIndex == 0 ? "No reports found."
                : "No reports for " + categories[filterIndex] + ". Try another category.");
    }

    private void focusReport(Report report) {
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
            holder.icon.setImageResource(icon);
            holder.icon.setColorFilter(color);
            holder.category.setTextColor(color);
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
