package mx.upaep.saldoruta;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.HashMap;
import java.util.Locale;

public class RutaActivity extends AppCompatActivity implements LocationListener {

    private Spinner spnorigen, spndestino;
    private Button btnmiubicacion, btnbuscar, btnregistrarviaje;
    private TextView txtcercana, txtresultado;

    private BaseDatos baseDatos;
    private SharedPreferences prefs;
    private LocationManager locationManager;

    // Datos de las estaciones (la posición en los arreglos es el "índice" de la estación)
    private int total = 0;
    private int[] ids;
    private String[] lineas;
    private String[] nombres;
    private double[] lats;
    private double[] lons;
    private HashMap<Integer, Integer> indicePorId = new HashMap<>();

    // Grafo y cálculo de rutas (sin dependencias de Android)
    private Calculos calculos;

    private double costoUltimaRuta = 0;
    private String descripcionUltimaRuta = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ruta);
        setTitle("Planear ruta");

        spnorigen = findViewById(R.id.spnorigen);
        spndestino = findViewById(R.id.spndestino);
        btnmiubicacion = findViewById(R.id.btnmiubicacion);
        btnbuscar = findViewById(R.id.btnbuscar);
        btnregistrarviaje = findViewById(R.id.btnregistrarviaje);
        txtcercana = findViewById(R.id.txtcercana);
        txtresultado = findViewById(R.id.txtresultado);

        baseDatos = new BaseDatos(this);
        prefs = getSharedPreferences("saldoruta_prefs", MODE_PRIVATE);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        cargarEstaciones();
        construirGrafo();

        btnmiubicacion.setOnClickListener(v -> pedirUbicacion());
        btnbuscar.setOnClickListener(v -> buscarRuta());
        btnregistrarviaje.setOnClickListener(v -> registrarViaje());
    }

    // ------------------------------------------------------------ datos

    private void cargarEstaciones() {
        Cursor c = baseDatos.obtenerEstaciones();
        total = c.getCount();
        ids = new int[total];
        lineas = new String[total];
        nombres = new String[total];
        lats = new double[total];
        lons = new double[total];
        String[] etiquetas = new String[total];

        int i = 0;
        while (c.moveToNext()) {
            ids[i] = c.getInt(0);
            lineas[i] = c.getString(1);
            nombres[i] = c.getString(3);
            lats[i] = c.getDouble(4);
            lons[i] = c.getDouble(5);
            indicePorId.put(ids[i], i);
            etiquetas[i] = nombres[i] + "  (" + nombreLinea(lineas[i]) + ")";
            i++;
        }
        c.close();

        spnorigen.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, etiquetas));
        spndestino.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, etiquetas));
    }

    private String nombreLinea(String linea) {
        return Calculos.nombreLinea(linea);
    }

    private void construirGrafo() {
        calculos = new Calculos(lineas, nombres);
        // Conexiones entre líneas o ramales (assets/conexiones.csv)
        Cursor c = baseDatos.obtenerConexiones();
        while (c.moveToNext()) {
            Integer a = indicePorId.get(c.getInt(0));
            Integer b = indicePorId.get(c.getInt(1));
            if (a == null || b == null) {
                continue;
            }
            calculos.agregarConexion(a, b, Calculos.tipoConexion(c.getString(2)));
        }
        c.close();
    }

    // ------------------------------------------------------------ búsqueda de ruta

    private void buscarRuta() {
        int origen = spnorigen.getSelectedItemPosition();
        int destino = spndestino.getSelectedItemPosition();
        btnregistrarviaje.setVisibility(Button.GONE);
        costoUltimaRuta = 0;

        if (total == 0) {
            return;
        }
        if (origen == destino) {
            Toast.makeText(this, "El origen y el destino son la misma estación", Toast.LENGTH_SHORT).show();
            return;
        }

        Calculos.Resultado r = calculos.calcular(origen, destino,
                BaseDatos.tarifa123(prefs), BaseDatos.tarifa4(prefs));
        if (!r.encontrada) {
            txtresultado.setText("No se encontró una ruta con los datos guardados.");
            return;
        }
        if (r.abordajes == 0) {
            txtresultado.setText(r.texto);
            return;
        }

        StringBuilder texto = new StringBuilder("Ruta sugerida\n\n").append(r.texto);
        texto.append("\nAbordajes: ").append(r.abordajes);
        texto.append("\nPagos: ").append(r.pagos)
                .append(r.pagos == 1 ? " (los transbordos dentro de la estación no se pagan)" : "");
        if (r.faltaTarifa) {
            texto.append("\nConfigura las tarifas en la pantalla principal para calcular el costo.");
        } else {
            texto.append("\nCosto estimado: ").append(Calculos.dinero(r.costo));
            int tarjetaId = prefs.getInt("tarjeta_activa", -1);
            if (tarjetaId != -1) {
                double saldo = baseDatos.saldoDe(tarjetaId);
                texto.append("\nSaldo de tu tarjeta: ").append(Calculos.dinero(saldo));
                if (saldo >= r.costo) {
                    texto.append("\nTe alcanza para este viaje.");
                } else {
                    texto.append("\nNo te alcanza: faltan ")
                            .append(Calculos.dinero(Calculos.redondear(r.costo - saldo)))
                            .append(". Recarga en una máquina de la estación.");
                }
                costoUltimaRuta = r.costo;
                descripcionUltimaRuta = "Viaje " + nombres[origen] + " a " + nombres[destino];
                btnregistrarviaje.setVisibility(Button.VISIBLE);
            } else {
                texto.append("\nRegistra una tarjeta para comparar con tu saldo.");
            }
        }
        texto.append("\n\nRuta calculada con los datos guardados en la app; confírmala en el mapa oficial de RUTA.");
        txtresultado.setText(texto.toString());
    }

    private void registrarViaje() {
        int tarjetaId = prefs.getInt("tarjeta_activa", -1);
        if (tarjetaId == -1 || costoUltimaRuta <= 0) {
            return;
        }
        boolean ok = baseDatos.registrarMovimiento(tarjetaId, "viaje", costoUltimaRuta, descripcionUltimaRuta);
        if (ok) {
            Toast.makeText(this, "Viaje registrado en tu tarjeta", Toast.LENGTH_SHORT).show();
            btnregistrarviaje.setVisibility(Button.GONE);
        } else {
            Toast.makeText(this, "Saldo insuficiente", Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ ubicación

    private boolean tienePermiso(String permiso) {
        return ContextCompat.checkSelfPermission(this, permiso) == PackageManager.PERMISSION_GRANTED;
    }

    // Basta con la ubicación aproximada (Android 12+ deja elegirla) para saber la estación cercana
    private boolean hayPermisoUbicacion() {
        return tienePermiso(Manifest.permission.ACCESS_FINE_LOCATION)
                || tienePermiso(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void pedirUbicacion() {
        if (hayPermisoUbicacion()) {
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
        if (hayPermisoUbicacion()) {
            iniciarUbicacion();
        } else {
            txtcercana.setText("Sin permiso de ubicación. Elige el origen en la lista.");
        }
    }

    @SuppressLint("MissingPermission")
    private void iniciarUbicacion() {
        boolean hayProveedor = false;
        // El GPS solo se puede usar con el permiso de ubicación precisa
        if (tienePermiso(Manifest.permission.ACCESS_FINE_LOCATION)
                && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
            hayProveedor = true;
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0, this);
            hayProveedor = true;
        }
        if (hayProveedor) {
            txtcercana.setText("Buscando tu ubicación...");
        } else {
            txtcercana.setText("Activa la ubicación del teléfono.");
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        locationManager.removeUpdates(this);

        int masCercana = -1;
        float menorDistancia = Float.MAX_VALUE;
        float[] resultado = new float[1];
        for (int i = 0; i < total; i++) {
            if (lats[i] == 0 && lons[i] == 0) {
                continue; // esa estación aún no tiene ubicación
            }
            Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                    lats[i], lons[i], resultado);
            if (resultado[0] < menorDistancia) {
                menorDistancia = resultado[0];
                masCercana = i;
            }
        }

        if (masCercana == -1) {
            txtcercana.setText("Aún no hay ubicaciones de estaciones. Entra a \"Estaciones y recarga\" "
                    + "y usa \"Ubicar estaciones con internet\".");
            return;
        }
        spnorigen.setSelection(masCercana);
        txtcercana.setText(String.format(Locale.US, "Estación más cercana: %s (%s), a %.0f m",
                nombres[masCercana], nombreLinea(lineas[masCercana]), menorDistancia));
    }

    // Se dejan vacíos; algunos teléfonos con Android antiguo los necesitan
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
        locationManager.removeUpdates(this);
        baseDatos.close();
    }
}
