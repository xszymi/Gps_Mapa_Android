package com.example.Gps_Mapa_v4;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WeatherActivity extends AppCompatActivity {

    private final String APIkey = "8a658f11fa437c629f59216d81528e18";
    private TextView cityText;
    private TextView temperatureText;
    private TextView weatherText;
    private TextView humidityText;
    private TextView windText;
    private EditText cityEditText;
    private Button checkWeatherButton;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weather);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        cityText = findViewById(R.id.miasto);
        temperatureText = findViewById(R.id.temperatura);
        weatherText = findViewById(R.id.pogoda);
        humidityText = findViewById(R.id.wilgotnosc);
        windText = findViewById(R.id.wiatr);
        cityEditText = findViewById(R.id.sprawdz_miasto);
        checkWeatherButton = findViewById(R.id.sprawdz);

        getWeather("Toruń");

        checkWeatherButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                getWeather(cityEditText.getText().toString());
            }
        });
    }

    private void getWeather(String cityName){
        String url = "https://api.openweathermap.org/data/2.5/weather?q="+cityName+"&appid="+APIkey+"&units=metric";
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() ->{
            OkHttpClient client = new OkHttpClient();
            Request request = new Request.Builder().url(url).build();
            try{
                Response response = client.newCall(request).execute();
                String result = response.body().string();
                runOnUiThread(() -> updateUi(result));
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private void updateUi(String result) {
        if(result != null){
            try {
                JSONObject jsonObject = new JSONObject(result);
                if(jsonObject.getInt("cod") == 200) {
                    JSONObject main = jsonObject.getJSONObject("main");
                    double temperature = main.getDouble("temp");
                    String weather = jsonObject.getJSONArray("weather").getJSONObject(0).getString("description");
                    double humidity = main.getDouble("humidity");
                    double wind = jsonObject.getJSONObject("wind").getDouble("speed");
                    cityText.setText(jsonObject.getString("name"));
                    temperatureText.setText(String.format("%.0f°C", temperature));
                    weatherText.setText(weather);
                    humidityText.setText(String.format("%.0f%%", humidity));
                    windText.setText(String.format("%.0f km/h", wind));
                }
                else{
                    Toast.makeText(WeatherActivity.this, "Nie znaleziono miasta o podanej nazwie", Toast.LENGTH_SHORT).show();
                }
            }catch (JSONException e){
                e.printStackTrace();
            }
        }
    }
}