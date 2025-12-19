package com.example.myapplication;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import org.json.JSONObject;

import io.socket.client.IO;
import io.socket.client.Socket;

public class LocationService extends Service {

    private static final String TAG = "LOCATION_SERVICE";
    private static final String CHANNEL_ID = "driver_location_channel";

    private Socket socket;
    private LocationManager locationManager;
    private LocationListener locationListener;

    @Override
    public void onCreate() {
        super.onCreate();

        createNotificationChannel();
        startForeground(1, buildNotification());

        connectSocket();

        locationManager =
                (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        startLocationUpdates();
    }

    private void connectSocket() {
        try {
            IO.Options options = new IO.Options();
            options.forceNew = true;
            options.reconnection = true;

            socket = IO.socket("http://10.30.39.98:3000", options);
            socket.connect();

            socket.on(Socket.EVENT_CONNECT, args ->
                    Log.d(TAG, "✅ Socket connected (background)")
            );

        } catch (Exception e) {
            Log.e(TAG, "Socket error", e);
        }
    }

    private void startLocationUpdates() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        locationListener = location -> {
            try {
                JSONObject data = new JSONObject();
                data.put("lat", location.getLatitude());
                data.put("lng", location.getLongitude());

                socket.emit("driver_location", data);
                Log.d(TAG, "📍 Background sent: " + data);

            } catch (Exception e) {
                Log.e(TAG, "Location error", e);
            }
        };

        locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000,
                0,
                locationListener
        );
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        // 🔥 STOP GPS UPDATES
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }

        // 🔥 STOP FOREGROUND
        stopForeground(true);

        // 🔥 DISCONNECT SOCKET
        if (socket != null) {
            socket.disconnect();
        }

        Log.d(TAG, "🛑 Location service stopped completely");
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Bus Tracking Active")
                .setContentText("Sharing live location")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Driver Location",
                    NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(android.content.Intent intent) {
        return null;
    }
}
