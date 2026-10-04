package com.example.hotelgo.client;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.hotelgo.R;
import com.example.hotelgo.util.EdgeToEdgeUtils;

/** Se abre al tocar la notificación "Archivo guardado" y muestra el texto recibido como extra. */
public class SegundaActivity extends AppCompatActivity {

    public static final String EXTRA_TEXTO = "com.example.hotelgo.client.EXTRA_TEXTO";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_segunda);
        EdgeToEdgeUtils.apply(this);

        String texto = getIntent().getStringExtra(EXTRA_TEXTO);
        TextView tvTexto = findViewById(R.id.tvTextoGuardado);
        tvTexto.setText(texto != null ? texto : "(sin texto)");

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
    }
}
