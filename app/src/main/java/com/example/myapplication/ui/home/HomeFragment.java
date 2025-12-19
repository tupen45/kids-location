package com.example.myapplication.ui.home;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.example.myapplication.LocationService;
import com.example.myapplication.R;

import org.json.JSONObject;

import java.net.URL;
import java.util.Scanner;

public class HomeFragment extends Fragment {

    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    private ImageView imgBus;
    private View routeLine;
    private TextView tvLocation, tvStatus;

    private float progress = 0f;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);

        imgBus = root.findViewById(R.id.imgBus);
        routeLine = root.findViewById(R.id.routeLine);
        tvLocation = root.findViewById(R.id.tvLocation);
        tvStatus = root.findViewById(R.id.tvStatus);

        ImageButton btnStart = root.findViewById(R.id.btnStartDriving);
        ImageButton btnStop = root.findViewById(R.id.btnStopDriving);

        btnStart.setOnClickListener(v -> start());
        btnStop.setOnClickListener(v -> stop());

        return root;
    }

    private void start() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST
            );
            return;
        }

        Intent intent = new Intent(requireContext(), LocationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            requireContext().startForegroundService(intent);
        else
            requireContext().startService(intent);

        tvStatus.setText("Driving started");
        moveBus();
        fetchLocationName();
    }

    private void stop() {
        requireContext().stopService(
                new Intent(requireContext(), LocationService.class)
        );
        tvStatus.setText("Driving stopped");
    }

    private void moveBus() {
        routeLine.post(() -> {
            int max = routeLine.getHeight() - imgBus.getHeight();
            imgBus.animate()
                    .translationY(progress * max)
                    .setDuration(700)
                    .start();

            progress += 0.05f;
            if (progress > 1f) progress = 0f;
        });
    }

    private void fetchLocationName() {
        new Thread(() -> {
            try {
                URL url = new URL(
                        "http://10.30.39.98:3000/geocode?lat=25.74&lng=88.25"
                );

                Scanner sc = new Scanner(url.openStream());
                String json = sc.useDelimiter("\\A").next();
                sc.close();

                JSONObject obj = new JSONObject(json);

                String location = "Unknown location";
                try {
                    location = obj.getString("location");
                } catch (Exception ignored) {}

                String finalLocation = location;

                requireActivity().runOnUiThread(() ->
                        tvLocation.setText(finalLocation)
                );

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        tvLocation.setText("Location unavailable")
                );
            }
        }).start();
    }

}
