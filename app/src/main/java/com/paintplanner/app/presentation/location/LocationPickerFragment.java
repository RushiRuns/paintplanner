package com.paintplanner.app.presentation.location;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentLocationPickerBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LocationPickerFragment extends BaseFragment<FragmentLocationPickerBinding> {

    private MyLocationNewOverlay mLocationOverlay;
    private AddressSuggestionAdapter suggestionAdapter;
    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if ((fineLocationGranted != null && fineLocationGranted) || (coarseLocationGranted != null && coarseLocationGranted)) {
                    enableMyLocation();
                } else {
                    ToastUtils.show(getContext(), "Location permission denied");
                }
            });

    @Override
    protected FragmentLocationPickerBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        Context ctx = requireContext().getApplicationContext();
        SharedPreferences prefs = ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE);
        Configuration.getInstance().load(ctx, prefs);
        Configuration.getInstance().setUserAgentValue(ctx.getPackageName());

        return FragmentLocationPickerBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        
        setupMap();
        checkPermissions();
        setupSearch();

        binding.fabMyLocation.setOnClickListener(v -> {
            if (mLocationOverlay != null && mLocationOverlay.getMyLocation() != null) {
                binding.mapview.getController().setZoom(19.0);
                binding.mapview.getController().animateTo(mLocationOverlay.getMyLocation());
            } else {
                ToastUtils.show(getContext(), "Locating...");
                if (mLocationOverlay != null) mLocationOverlay.enableMyLocation();
            }
        });

        binding.btnConfirmLocation.setOnClickListener(v -> {
            // Get the current location name from the preview card
            String locationName = binding.tvSelectedLocationName.getText().toString();
            
            binding.cardConfirm.setVisibility(View.GONE);
            binding.bottomSheetAddress.getRoot().setVisibility(View.VISIBLE);
            
            // Set the location name in the details form header
            binding.bottomSheetAddress.tvLocationTitle.setText(locationName);
            
            // Clear fields for manual entry
            binding.bottomSheetAddress.etFlatNo.setText("");
            binding.bottomSheetAddress.etLandmark.setText("");

            // Pre-select 'Home' by default in the toggle group
            binding.bottomSheetAddress.toggleGroupSaveAs.check(R.id.btn_home);
        });

        binding.bottomSheetAddress.btnShowMap.setOnClickListener(v -> {
            binding.bottomSheetAddress.getRoot().setVisibility(View.GONE);
            binding.cardConfirm.setVisibility(View.VISIBLE);
        });

        binding.bottomSheetAddress.btnProceed.setOnClickListener(v -> {
            String flatNo = binding.bottomSheetAddress.etFlatNo.getText().toString().trim();
            String landmark = binding.bottomSheetAddress.etLandmark.getText().toString().trim();
            
            if (flatNo.isEmpty()) {
                binding.bottomSheetAddress.flatNoLayout.setError("Required");
                return;
            }
            if (landmark.isEmpty()) {
                binding.bottomSheetAddress.landmarkLayout.setError("Required");
                return;
            }

            // Save location data to temp storage
            saveLocationTempData(flatNo, landmark);

            ToastUtils.show(getContext(), "Location Saved Successfully");
            Navigation.findNavController(v).navigate(R.id.action_locationPicker_to_scheduleEnquiry);
        });
    }

    private void saveLocationTempData(String flatNo, String landmark) {
        String locationName = binding.tvSelectedLocationName.getText().toString();
        org.osmdroid.util.GeoPoint center = (org.osmdroid.util.GeoPoint) binding.mapview.getMapCenter();
        
        String addressType = "Home";
        if (binding.bottomSheetAddress.btnWork.isChecked()) addressType = "Work";
        else if (binding.bottomSheetAddress.btnOther.isChecked()) addressType = "Other";

        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("TempBooking", android.content.Context.MODE_PRIVATE);
        prefs.edit()
                .putString("location_name", locationName)
                .putString("latitude", String.valueOf(center.getLatitude()))
                .putString("longitude", String.valueOf(center.getLongitude()))
                .putString("flat_no", flatNo)
                .putString("landmark", landmark)
                .putString("address_type", addressType)
                .apply();
    }

    private void setupSearch() {
        suggestionAdapter = new AddressSuggestionAdapter(address -> {
            binding.etSearch.setText(address);
            binding.cardSuggestions.setVisibility(View.GONE);
            searchLocation(address);
        });
        binding.rvSuggestions.setAdapter(suggestionAdapter);

        binding.btnClear.setOnClickListener(v -> {
            binding.etSearch.setText("");
            binding.cardSuggestions.setVisibility(View.GONE);
        });

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 2) {
                    fetchSuggestions(s.toString());
                    binding.btnClear.setVisibility(View.VISIBLE);
                    binding.cardSuggestions.setVisibility(View.VISIBLE);
                } else {
                    binding.cardSuggestions.setVisibility(View.GONE);
                    binding.btnClear.setVisibility(View.GONE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchLocation(binding.etSearch.getText().toString());
                binding.cardSuggestions.setVisibility(View.GONE);
                return true;
            }
            return false;
        });
    }

    private void fetchSuggestions(String query) {
        new Thread(() -> {
            try {
                if (getContext() == null) return;
                Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocationName(query, 5);
                if (addresses != null) {
                    List<String> suggestionStrings = new ArrayList<>();
                    for (Address addr : addresses) {
                        StringBuilder sb = new StringBuilder();
                        for (int j = 0; j <= addr.getMaxAddressLineIndex(); j++) {
                            sb.append(addr.getAddressLine(j));
                            if (j < addr.getMaxAddressLineIndex()) sb.append(", ");
                        }
                        suggestionStrings.add(sb.toString());
                    }
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (binding == null) return;
                            if (!suggestionStrings.isEmpty()) {
                                suggestionAdapter.updateSuggestions(suggestionStrings);
                                binding.cardSuggestions.setVisibility(View.VISIBLE);
                            } else {
                                binding.cardSuggestions.setVisibility(View.GONE);
                            }
                        });
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void setupMap() {
        binding.mapview.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapview.setMultiTouchControls(true);
        binding.mapview.getController().setZoom(17.0);
        binding.mapview.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);

        // Set initial center to Pune if location not found yet
        GeoPoint startPoint = new GeoPoint(18.5204, 73.8567);
        binding.mapview.getController().setCenter(startPoint);

        binding.mapview.addMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                updateAddressFromMap();
                return true;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                return false;
            }
        });
    }

    private void updateAddressFromMap() {
        if (binding == null) return;
        GeoPoint center = (GeoPoint) binding.mapview.getMapCenter();
        new Thread(() -> {
            try {
                if (getContext() == null) return;
                Geocoder localGeocoder = new Geocoder(getContext(), Locale.getDefault());
                List<Address> addresses = localGeocoder.getFromLocation(center.getLatitude(), center.getLongitude(), 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address addr = addresses.get(0);
                    
                    // Construct a much more detailed location name for the database
                    StringBuilder detailedName = new StringBuilder();
                    if (addr.getFeatureName() != null) detailedName.append(addr.getFeatureName()).append(", ");
                    if (addr.getSubLocality() != null) detailedName.append(addr.getSubLocality()).append(", ");
                    if (addr.getLocality() != null) detailedName.append(addr.getLocality());
                    
                    String name = detailedName.toString().isEmpty() ? "Selected Location" : detailedName.toString();
                    String fullAddr = addr.getAddressLine(0);

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (binding == null) return;
                            binding.tvSelectedLocationName.setText(name);
                            binding.tvSelectedLocationAddress.setText(fullAddr);
                            
                            // Only update the form header, leave fields for manual entry
                            if (binding.bottomSheetAddress.getRoot().getVisibility() == View.VISIBLE) {
                                binding.bottomSheetAddress.tvLocationTitle.setText(name);
                            }
                        });
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation();
        } else {
            requestPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void enableMyLocation() {
        mLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), binding.mapview);
        mLocationOverlay.enableMyLocation();
        mLocationOverlay.runOnFirstFix(() -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding != null && mLocationOverlay.getMyLocation() != null) {
                        binding.mapview.getController().setZoom(19.0);
                        binding.mapview.getController().animateTo(mLocationOverlay.getMyLocation());
                    }
                });
            }
        });
        binding.mapview.getOverlays().add(mLocationOverlay);
    }

    private void searchLocation(String query) {
        if (query.isEmpty()) return;

        new Thread(() -> {
            try {
                if (getContext() == null) return;
                Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocationName(query, 1);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (binding == null) return;
                        if (addresses != null && !addresses.isEmpty()) {
                            Address address = addresses.get(0);
                            GeoPoint target = new GeoPoint(address.getLatitude(), address.getLongitude());
                            binding.mapview.getController().animateTo(target);
                            binding.mapview.getController().setZoom(18.0);
                            
                            // Immediately update the preview UI with searched location
                            String name = address.getFeatureName() != null ? address.getFeatureName() : "Selected Location";
                            StringBuilder fullAddr = new StringBuilder();
                            for (int i = 0; i <= address.getMaxAddressLineIndex(); i++) {
                                fullAddr.append(address.getAddressLine(i)).append(i < address.getMaxAddressLineIndex() ? ", " : "");
                            }
                            
                            binding.tvSelectedLocationName.setText(name);
                            binding.tvSelectedLocationAddress.setText(fullAddr.toString());
                            binding.bottomSheetAddress.tvLocationTitle.setText(name);
                        } else {
                            if (getContext() != null) {
                                ToastUtils.show(getContext(), "Location not found");
                            }
                        }
                    });
                }
            } catch (IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            ToastUtils.show(getContext(), "Error searching location");
                        }
                    });
                }
            }
        }).start();
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.mapview.onResume();
        if (mLocationOverlay != null) mLocationOverlay.enableMyLocation();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.mapview.onPause();
        if (mLocationOverlay != null) mLocationOverlay.disableMyLocation();
    }
}
