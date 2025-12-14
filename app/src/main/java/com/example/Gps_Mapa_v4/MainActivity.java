package com.example.Gps_Mapa_v4;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.Gps_Mapa_v4.R;
import com.google.android.material.navigationrail.NavigationRailView;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.OutputStream;
import java.util.List;

public class MainActivity extends AppCompatActivity implements LocationListener {
    private static String Tag = "2022";
    private static final int MY_PERMISSION_ACCESS_FINE_LOCATION = 1;
    private static final int MY_PERMISSION_ACCESS_CPARSE_LOCATION = 2;
    private static final int MY_PERMISSION_INTERNET = 3;
    private static final int MY_PERMISSION_ACCESS_NETWORK_STATE = 4;
    SwipeRefreshLayout swipeRefreshLayout;
    private LocationManager locationManager;
    private Criteria criteria;
    private Location location;
    private TextView bestprovider;
    private TextView longitude;
    private TextView latitude;
    private TextView text_network;
    private TextView text_gps;
    private TextView archwialdata;
    private MapController mapController;
    private NavigationRailView navigationRailView;
    private String bp;
    private int amount = 0;
    private MapView osm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        longitude = findViewById(R.id.longitude);
        latitude = findViewById(R.id.latitude);

        if(ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_NETWORK_STATE) != PackageManager.PERMISSION_GRANTED
        ){
            requestPermissions(new String[] {Manifest.permission.ACCESS_FINE_LOCATION}, MY_PERMISSION_ACCESS_FINE_LOCATION);
            requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, MY_PERMISSION_ACCESS_CPARSE_LOCATION);
            requestPermissions(new String[] {Manifest.permission.INTERNET}, MY_PERMISSION_INTERNET);
            requestPermissions(new String[] {Manifest.permission.ACCESS_NETWORK_STATE}, MY_PERMISSION_ACCESS_NETWORK_STATE);
        }

        text_gps = findViewById(R.id.text_gps);
        if(isGPSAvailable()){
            text_gps.setText("GPS connect");
            text_gps.setTextColor(Color.GREEN);
        }
        else{
            text_gps.setText("No GPS");
            text_gps.setTextColor(Color.RED);
        }
        criteria = new Criteria();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        bp = locationManager.getBestProvider(criteria,true);
        bestprovider = findViewById(R.id.bestprovider);
        archwialdata = findViewById(R.id.archival_data);
        if(bp != null) {
            location = locationManager.getLastKnownLocation(bp);
            locationManager.requestLocationUpdates(
                    ""+bp,
                    500L,
                    0.5f,
                    (LocationListener) this
            );
            bestprovider.setText("Best Provider: " + bp);
            if(location != null) {
                longitude.setText("Longitude: " + location.getLongitude());
                latitude.setText("Latiitude: " + location.getLatitude());
                archwialdata.setText("Measurements readings:\n\n");
                Log.d("GPSA", bp + " " + location.getLongitude() + "  :  " + location.getLatitude());
            }
        }

        text_network = findViewById(R.id.text_network);
        if(isNetworkAvailable()){
            text_network.setText("Internet connect");
            text_network.setTextColor(Color.GREEN);
        }
        else{
            text_network.setText("No internet");
            text_network.setTextColor(Color.RED);
        }

        swipeRefreshLayout = findViewById(R.id.main);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeRefreshLayout.setRefreshing(false);
            if(isNetworkAvailable()){
                text_network.setText("Internet connect");
                text_network.setTextColor(Color.GREEN);
            }
            else{
                text_network.setText("No internet");
                text_network.setTextColor(Color.RED);
            }
            if(isGPSAvailable()){
                text_gps.setText("GPS connect");
                text_gps.setTextColor(Color.GREEN);
            }
            else{
                text_gps.setText("No GPS");
                text_gps.setTextColor(Color.RED);
            }
        });
        swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);

        osm = findViewById(R.id.osm);
        Context context = getApplicationContext();
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));

        osm.setTileSource(TileSourceFactory.MAPNIK);
        osm.setBuiltInZoomControls(true);
        osm.setMultiTouchControls(true);

        mapController = (MapController) osm.getController();
        mapController.setZoom(12);

        if(location!=null) {
            GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
            mapController.setCenter(geoPoint);
            mapController.animateTo(geoPoint);
            addMarkerToMap(geoPoint);
        }

        osm.setMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                Log.i("GPSA","onScroll()");
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                Log.i("GPSA","onZoom()");
                return false;
            }
        });

        navigationRailView = findViewById(R.id.menu);
        navigationRailView.setOnItemSelectedListener(item ->{
            if(item.getItemId() == R.id.sms){
                sendSmsWithCordinates();
                return true;
            }
            if(item.getItemId() == R.id.zapisz){
                saveMapToFile();
                return true;
            }
            if(item.getItemId() == R.id.udostepnij){
                shareCordinates();
                return true;
            }
            if(item.getItemId() == R.id.pogoda){
                Intent intent = new Intent(getApplicationContext(),WeatherActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case MY_PERMISSION_ACCESS_FINE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION) && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("GPSA", " uprawnień" + requestCode + " " + permissions[0] + grantResults[0]);
                    Log.d(Tag, "Permissions ACCESS_FINE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCESS_FINE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                } else {
                    Log.d(Tag, "Permissions ACCESS_FINE_LOCATION was declined");
                    Toast.makeText(this, "Permissions ACCESS_FINE_LOCATION was declined", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case MY_PERMISSION_ACCESS_CPARSE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_COARSE_LOCATION) && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("GPSA", " uprawnień" + requestCode + " " + permissions[0] + grantResults[0]);
                    Log.d(Tag, "Permissions ACCESS_COARSE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCESS_COARSE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                } else {
                    Log.d(Tag, "Permissions ACCESS_COARSE_LOCATION was declined");
                    Toast.makeText(this, "Permissions ACCESS_COARSE_LOCATION was declined", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            default: Log.d(Tag, "Antoher permission");
        }
    }
    @SuppressLint("SetTextI18n")
    @Override
    public void onLocationChanged(@NonNull Location location) {
        bp = locationManager.getBestProvider(criteria, true);
        if(ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED){
            location = locationManager.getLastKnownLocation(bp);
            bestprovider.setText("Best provider: " + bp);
            longitude.setText("Longitude: " + location.getLongitude());
            latitude.setText("Latiitude: " + location.getLatitude());
            archwialdata.setText(archwialdata.getText()+""+location.getLongitude() + "  :  " + location.getLatitude()+"\n");
            amount += 1;
            Log.d("GPSA", amount + " pomiar: " + bp + " " + location.getLongitude() + " " + location.getLatitude());
            GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
            mapController.setCenter(geoPoint);
            mapController.animateTo(geoPoint);
            addMarkerToMap(geoPoint);
        }
    }

    @Override
    public void onFlushComplete(int requestCode) {
        LocationListener.super.onFlushComplete(requestCode);
    }

    @Override
    public void onLocationChanged(@NonNull List<Location> locations) {
        LocationListener.super.onLocationChanged(locations);
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
        LocationListener.super.onStatusChanged(provider, status, extras);
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        LocationListener.super.onProviderEnabled(provider);
    }

    @Override
    public void onPointerCaptureChanged(boolean hasCapture) {
        super.onPointerCaptureChanged(hasCapture);
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        LocationListener.super.onProviderDisabled(provider);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        return cm.getActiveNetworkInfo() != null &&
                cm.getActiveNetworkInfo().isConnected();
    }
    private boolean isGPSAvailable() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void shareCordinates() {
        if(bp != null && location != null) {
            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, bp + " " + location.getLongitude() + " " + location.getLatitude());
            sendIntent.setType("text/plain");

            Intent shareIntent = Intent.createChooser(sendIntent, "Udostępnij tekst");
            startActivity(shareIntent);
        }
        else{
            Toast.makeText(this,"Napotkano problem z pobraniem kordynatów",Toast.LENGTH_SHORT).show();
        }
    }
    private void sendSmsWithCordinates() {
        if(bp != null && location != null) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Wyślij sms z kordynatami");
            builder.setMessage("Podaj numer telefonu:");
            EditText input = new EditText(this);
            input.setInputType(InputType.TYPE_CLASS_PHONE);
            builder.setView(input);
            builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String destinationAddress = input.getText().toString();
                    Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"+destinationAddress));
                    intent.putExtra("sms_body", bp + " " + location.getLongitude() + " " + location.getLatitude());
                    try {
                        startActivity(intent);
                    } catch (android.content.ActivityNotFoundException ex) {
                        Toast.makeText( MainActivity.this, "Napotkano problem z wysłąniem SMSa.", Toast.LENGTH_SHORT).show();
                    }
                }
            });
            builder.setNegativeButton("Anuluj", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    dialog.cancel();
                }
            });
            builder.show();
        }
        else{
            Toast.makeText(this,"Napotkano problem z pobraniem kordynatów",Toast.LENGTH_SHORT).show();
        }
    }

    private void addMarkerToMap (GeoPoint center){
        Marker marker = new Marker(osm);
        marker.setPosition(center);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setIcon(getResources().getDrawable(R.drawable.marker));
        osm.getOverlays().clear();
        osm.getOverlays().add(marker);
        osm.invalidate();
        marker.setTitle("My position");
    }
    private void saveMapToFile(){
        Bitmap bitmap = Bitmap.createBitmap(
                osm.getWidth(),
                osm.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(bitmap);
        osm.draw(canvas);

        String filename = "map" + System.currentTimeMillis() + ".png";

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);

        Uri uri = getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            Toast.makeText(this,"zapisano mapę",Toast.LENGTH_SHORT);
        } catch (Exception e) {
            Toast.makeText(this,"nie udało się zapisać mapy",Toast.LENGTH_SHORT);
        }
    }
}