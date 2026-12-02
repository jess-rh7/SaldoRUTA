package mx.upaep.saldoruta;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

// Pantalla de inicio con el logo de TRITECH; después abre la pantalla principal
public class SplashActivity extends AppCompatActivity {

    private static final long DURACION_MS = 1800;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable abrirPrincipal = () -> {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // El logo aparece poco a poco
        View contenido = findViewById(R.id.contenidosplash);
        contenido.setAlpha(0f);
        contenido.animate().alpha(1f).setDuration(700).start();

        handler.postDelayed(abrirPrincipal, DURACION_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(abrirPrincipal);
    }
}
