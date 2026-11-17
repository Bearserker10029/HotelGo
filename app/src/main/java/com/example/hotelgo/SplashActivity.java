package com.example.hotelgo;

import com.example.hotelgo.auth.LoginActivity;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private boolean isNavigated = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        LinearLayout layoutLogo = findViewById(R.id.layoutLogo);
        ImageView imgFondo = findViewById(R.id.imgFondo);
        ImageView imgAuto = findViewById(R.id.imgAuto);
        TextView tvAppName = findViewById(R.id.tvAppName);
        TextView tvTagline = findViewById(R.id.tvTagline);

        // Aplicar fuente Helvetica al texto
        if (tvAppName != null) {
            tvAppName.setTypeface(Typeface.create("helvetica", Typeface.BOLD));
        }
        if (tvTagline != null) {
            tvTagline.setTypeface(Typeface.create("helvetica", Typeface.NORMAL));
        }

        // 1. Animación del Logo
        if (layoutLogo != null) {
            layoutLogo.setAlpha(0f);
            layoutLogo.setScaleX(0.3f);
            layoutLogo.setScaleY(0.3f);

            layoutLogo.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(1000)
                    .setInterpolator(new OvershootInterpolator(1.2f))
                    .withEndAction(() -> {
                        Animation pulse = AnimationUtils.loadAnimation(SplashActivity.this, R.anim.logo_pulse);
                        if (imgFondo != null) {
                            imgFondo.startAnimation(pulse);
                        }
                    })
                    .start();
        }

        // 2. Animación fluida de desplazamiento del Auto
        if (imgAuto != null) {
            imgAuto.post(() -> {
                int screenWidth = getResources().getDisplayMetrics().widthPixels;
                int autoWidth = imgAuto.getWidth() > 0 ? imgAuto.getWidth() : 300;

                float startX = -(screenWidth / 2f + autoWidth);
                float endX = (screenWidth / 2f + autoWidth);

                imgAuto.setTranslationX(startX);
                imgAuto.animate()
                        .translationX(endX)
                        .setDuration(2600)
                        .setInterpolator(new AccelerateDecelerateInterpolator())
                        .setListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator animation) {
                                navigateToMain();
                            }
                        })
                        .start();
            });
        }

        // 3. Temporizador de seguridad (3 segundos)
        handler.postDelayed(this::navigateToMain, 3000);
    }

    private synchronized void navigateToMain() {
        if (!isNavigated) {
            isNavigated = true;
            handler.removeCallbacksAndMessages(null);
            // Firebase Auth: el login decide a qué rol entrar (ya no hay selector de roles)
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
