package mx.upaep.saldoruta;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class EstacionesActivity extends AppCompatActivity implements LocationListener {

    private ListView listaestaciones;
    private TextView txtprogreso;
    private Button btncercania, btngeocodificar, btncompartir;

    private BaseDatos baseDatos;
    private LocationManager locationManager;


    private class Fila {
        int id;
        String linea;
        String nombre;
        double lat;
        double lon;
        String origen;
        float distancia = -1;
    }

    private ArrayList<Fila> filas = new ArrayList<>();
    private Location miUbicacion = null;


    private int modo = 0;
    private int estacionPendiente = -1;
    private boolean geocodificando = false;
    private boolean activa = true;


    private static final long ESPERA_GPS_MS = 60000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tiempoAgotado = () -> {
        if (modo != 0) {
            locationManager.removeUpdates(this);
            modo = 0;
            estacionPendiente = -1;
            Toast.makeText(this, "No se obtuvo buena señal. Intenta al aire libre.",
                    Toast.LENGTH_LONG).show();
            cargar();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_estaciones);
        setTitle("Estaciones y recarga");

        listaestaciones = findViewById(R.id.listaestaciones);
        txtprogreso = findViewById(R.id.txtprogreso);
        btncercania = findViewById(R.id.btncercania);
        btngeocodificar = findViewById(R.id.btngeocodificar);
        btncompartir = findViewById(R.id.btncompartir);

        baseDatos = new BaseDatos(this);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        btncercania.setOnClickListener(v -> {
            modo = 1;
            pedirUbicacion();
        });
        btngeocodificar.setOnClickListener(v -> geocodificarTodas());
        btncompartir.setOnClickListener(v -> {
            modo = 3;
            pedirUbicacion();
        });
        listaestaciones.setOnItemClickListener((parent, view, position, id) -> mostrarOpciones(position));

        cargar();
        
        if (savedInstanceState == null && getIntent().getBooleanExtra("compartir", false)) {
            modo = 3;
            pedirUbicacion();
        }
    }



    private void cargar() {
        filas.clear();
        Cursor c = baseDatos.obtenerEstaciones();
        while (c.moveToNext()) {
            Fila f = new Fila();
            f.id = c.getInt(0);
            f.linea = c.getString(1);
            f.nombre = c.getString(3);
            f.lat = c.getDouble(4);
            f.lon = c.getDouble(5);
            f.origen = c.getString(6);
            if (miUbicacion != null && !(f.lat == 0 && f.lon == 0)) {
                float[] r = new float[1];
                Location.distanceBetween(miUbicacion.getLatitude(), miUbicacion.getLongitude(),
                        f.lat, f.lon, r);
                f.distancia = r[0];
            }
            filas.add(f);
        }
        c.close();


        if (miUbicacion != null) {
            Collections.sort(filas, new Comparator<Fila>() {
                @Override
                public int compare(Fila a, Fila b) {
                    if (a.distancia < 0 && b.distancia < 0) {
                        return 0;
                    }
                    if (a.distancia < 0) {
                        return 1;
                    }
                    if (b.distancia < 0) {
                        return -1;
                    }
                    return Float.compare(a.distancia, b.distancia);
                }
            });
        }

        ArrayList<String> textos = new ArrayList<>();
        int conUbicacion = 0;
        for (Fila f : filas) {
            String linea2 = Calculos.nombreLinea(f.linea);
            String texto = f.nombre + "  (" + linea2 + ")\n";
            if (f.lat == 0 && f.lon == 0) {
                texto = texto + "Sin ubicación guardada";
            } else {
                conUbicacion++;
                texto = texto + String.format(Locale.US, "%.5f, %.5f", f.lat, f.lon)
                        + etiquetaOrigen(f.origen);
                if (f.distancia >= 0) {
                    texto = texto + String.format(Locale.US, "  -  a %.0f m", f.distancia);
                }
            }
            textos.add(texto);
        }
        listaestaciones.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, textos));
        if (!geocodificando) {
            txtprogreso.setText("Estaciones con ubicación: " + conUbicacion + " de " + filas.size());
        }
    }

    private String etiquetaOrigen(String origen) {
        if (origen.equals("internet")) {
            return " (aprox.)";
        }
        if (origen.equals("gps")) {
            return " (GPS)";
        }
        return " (registrada)";
    }

    private void mostrarOpciones(final int posicion) {
        final Fila f = filas.get(posicion);
        String[] opciones = {"Ver en el mapa",
                "Estoy en esta estación: guardar mi ubicación",
                "Ubicar esta estación con internet",
                "Compartir esta estación"};
        new AlertDialog.Builder(this)
                .setTitle(f.nombre)
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        verEnMapa(f);
                    } else if (which == 1) {
                        modo = 2;
                        estacionPendiente = f.id;
                        pedirUbicacion();
                    } else if (which == 2) {
                        ubicarUna(f);
                    } else {
                        compartirEstacion(f);
                    }
                })
                .show();
    }

    private void verEnMapa(Fila f) {
        Uri uri;
        if (f.lat == 0 && f.lon == 0) {
            uri = Uri.parse("geo:0,0?q=" + Uri.encode("Estación " + f.nombre + " RUTA Puebla"));
        } else {
            uri = Uri.parse("geo:" + f.lat + "," + f.lon + "?q=" + f.lat + "," + f.lon
                    + "(" + Uri.encode(f.nombre) + ")");
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            Toast.makeText(this, "No hay una app de mapas instalada", Toast.LENGTH_SHORT).show();
        }
    }



    private void ubicarUna(final Fila f) {
        if (!Geocoder.isPresent()) {
            Toast.makeText(this, "Este teléfono no tiene servicio de direcciones", Toast.LENGTH_LONG).show();
            return;
        }
        txtprogreso.setText("Buscando " + f.nombre + "...");
        new Thread(() -> {
            boolean encontrada = buscarYGuardar(f);
            runOnUiThread(() -> {
                Toast.makeText(this, encontrada ? "Estación ubicada (aprox.)"
                        : "No se pudo ubicar (revisa tu internet)", Toast.LENGTH_SHORT).show();
                cargar();
            });
        }).start();
    }

    
    private boolean buscarYGuardar(Fila f) {
        try {
            Geocoder geocoder = new Geocoder(this, new Locale("es", "MX"));
            List<Address> resultados = geocoder.getFromLocationName(
                    "Estación " + f.nombre + " RUTA, Puebla, México", 1,
                    18.85, -98.45, 19.20, -97.95);
            if (resultados != null && !resultados.isEmpty()) {
                baseDatos.guardarUbicacionEstacion(f.id, resultados.get(0).getLatitude(),
                        resultados.get(0).getLongitude(), "internet");
                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void geocodificarTodas() {
        if (geocodificando) {
            return;
        }
        if (!Geocoder.isPresent()) {
            Toast.makeText(this, "Este teléfono no tiene servicio de direcciones", Toast.LENGTH_LONG).show();
            return;
        }
        final ArrayList<Fila> pendientes = new ArrayList<>();
        for (Fila f : filas) {
            if (f.lat == 0 && f.lon == 0) {
                pendientes.add(f);
            }
        }
        if (pendientes.isEmpty()) {
            Toast.makeText(this, "Todas las estaciones ya tienen ubicación", Toast.LENGTH_SHORT).show();
            return;
        }

        geocodificando = true;
        btngeocodificar.setEnabled(false);
        final int[] contador = {0, 0}; // {revisadas, encontradas}

        new Thread(() -> {
            for (Fila f : pendientes) {
                if (!activa) {
                    break;
                }
                if (buscarYGuardar(f)) {
                    contador[1]++;
                }
                contador[0]++;
                runOnUiThread(() -> txtprogreso.setText("Ubicando estaciones... "
                        + contador[0] + " de " + pendientes.size()));
                try {
                    Thread.sleep(250); // pausa corta para no saturar el servicio
                } catch (InterruptedException e) {
                    break;
                }
            }
            runOnUiThread(() -> {
                geocodificando = false;
                btngeocodificar.setEnabled(true);
                if (contador[1] == 0) {
                    Toast.makeText(this, "No se pudo ubicar ninguna. ¿Hay internet?", Toast.LENGTH_LONG).show();
                }
                cargar();
            });
        }).start();
    }



    private boolean tienePermiso(String permiso) {
        return ContextCompat.checkSelfPermission(this, permiso) == PackageManager.PERMISSION_GRANTED;
    }


    private boolean permisoSuficiente() {
        if (tienePermiso(Manifest.permission.ACCESS_FINE_LOCATION)) {
            return true;
        }
        return (modo == 1 || modo == 3) && tienePermiso(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void pedirUbicacion() {
        if (permisoSuficiente()) {
            iniciarUbicacion();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (permisoSuficiente()) {
            iniciarUbicacion();
        } else if (modo == 2) {
            Toast.makeText(this, "Para guardar la estación se necesita la ubicación precisa",
                    Toast.LENGTH_LONG).show();
            modo = 0;
        } else {
            Toast.makeText(this, "Se necesita el permiso de ubicación", Toast.LENGTH_LONG).show();
            modo = 0;
        }
    }

    @SuppressLint("MissingPermission")
    private void iniciarUbicacion() {
        boolean hayProveedor = false;

        if (tienePermiso(Manifest.permission.ACCESS_FINE_LOCATION)
                && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
            hayProveedor = true;
        }
        if (modo != 2 && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0, this);
            hayProveedor = true;
        }
        if (hayProveedor) {
            txtprogreso.setText("Buscando tu ubicación...");
            handler.removeCallbacks(tiempoAgotado);
            handler.postDelayed(tiempoAgotado, ESPERA_GPS_MS);
        } else {
            Toast.makeText(this, "Activa la ubicación del teléfono", Toast.LENGTH_LONG).show();
            modo = 0;
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (modo == 1) {
            handler.removeCallbacks(tiempoAgotado);
            locationManager.removeUpdates(this);
            miUbicacion = location;
            modo = 0;
            cargar();
        } else if (modo == 2) {
   
            if (location.getAccuracy() > 40) {
                txtprogreso.setText(String.format(Locale.US,
                        "Esperando mejor señal GPS (±%.0f m)...", location.getAccuracy()));
                return;
            }
            handler.removeCallbacks(tiempoAgotado);
            locationManager.removeUpdates(this);
            baseDatos.guardarUbicacionEstacion(estacionPendiente, location.getLatitude(),
                    location.getLongitude(), "gps");
            modo = 0;
            estacionPendiente = -1;
                        Toast.makeText(this, "Ubicación de la estación guardada", Toast.LENGTH_SHORT).show();
            cargar();
        } else if (modo == 3) {
            handler.removeCallbacks(tiempoAgotado);
            locationManager.removeUpdates(this);
            miUbicacion = location;
            modo = 0;
            cargar(); // calcula la distancia a cada estación
            compartirUbicacion(location);
        }
    }

    // ------------------------------------------------------------ compartir

    private String enlaceMapa(double latitud, double longitud) {
        return String.format(Locale.US,
                "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", latitud, longitud);
    }

    // Abre la lista de apps para compartir (WhatsApp, mensajes, correo, etc.)
    private void compartirTexto(String titulo, String texto) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, texto);
        startActivity(Intent.createChooser(intent, titulo));
    }

    
    private void compartirUbicacion(Location location) {
        StringBuilder texto = new StringBuilder("Estoy aquí: ")
                .append(enlaceMapa(location.getLatitude(), location.getLongitude()));

        Fila cercana = null;
        for (Fila f : filas) {
            if (f.distancia >= 0 && (cercana == null || f.distancia < cercana.distancia)) {
                cercana = f;
            }
        }
        if (cercana != null) {
            texto.append("\nEstación RUTA más cercana: ").append(cercana.nombre)
                    .append(" (").append(Calculos.nombreLinea(cercana.linea)).append("), a ")
                    .append(String.format(Locale.US, "%.0f m", cercana.distancia));
        }
        texto.append("\n\nEnviado desde SaldoRUTA");
        compartirTexto("Compartir mi ubicación", texto.toString());
    }

    private void compartirEstacion(Fila f) {
        String enlace;
        if (f.lat == 0 && f.lon == 0) {
            enlace = "https://www.google.com/maps/search/?api=1&query="
                    + Uri.encode("Estación " + f.nombre + " RUTA Puebla");
        } else {
            enlace = enlaceMapa(f.lat, f.lon);
        }
        compartirTexto("Compartir estación", "Estación " + f.nombre + " ("
                + Calculos.nombreLinea(f.linea) + ") de RUTA Puebla: " + enlace);
    }

    
    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        activa = false;
        handler.removeCallbacks(tiempoAgotado);
        locationManager.removeUpdates(this);
        baseDatos.close();
    }
}
