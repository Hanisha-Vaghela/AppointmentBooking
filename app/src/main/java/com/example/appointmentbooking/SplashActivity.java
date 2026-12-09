package com.example.appointmentbooking;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

// Note: on Android 12+ the system shows its own splash first; this screen follows it.
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 2000;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        animateLogo();
        handler.postDelayed(this::checkSession, SPLASH_DELAY_MS);
    }

    private void animateLogo() {
        View logo = findViewById(R.id.ivLogo);

        AlphaAnimation fade = new AlphaAnimation(0f, 1f);
        fade.setDuration(900);

        ScaleAnimation scale = new ScaleAnimation(0.7f, 1f, 0.7f, 1f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(900);

        AnimationSet set = new AnimationSet(true);
        set.addAnimation(fade);
        set.addAnimation(scale);
        logo.startAnimation(set);

        AlphaAnimation textFade = new AlphaAnimation(0f, 1f);
        textFade.setDuration(1200);
        findViewById(R.id.tvAppName).startAnimation(textFade);
        findViewById(R.id.tvTagline).startAnimation(textFade);
    }

    /** Decides where to go: Login, or straight to the right dashboard if already signed in. */
    private void checkSession() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || !user.isEmailVerified()) {
            goTo(LoginActivity.class);
            return;
        }

        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        FirebaseAuth.getInstance().signOut();
                        goTo(LoginActivity.class);
                        return;
                    }
                    String role = doc.getString("role");
                    if ("provider".equals(role)) {
                        goTo(ProviderDashboardActivity.class);
                    } else {
                        goTo(CustomerDashboardActivity.class);
                    }
                })
                .addOnFailureListener(e -> goTo(LoginActivity.class));
    }

    private void goTo(Class<?> target) {
        startActivity(new Intent(this, target));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
