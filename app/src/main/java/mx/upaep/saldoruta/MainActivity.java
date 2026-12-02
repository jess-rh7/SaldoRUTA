package mx.upaep.saldoruta;

/*
 * ISW211 - Programación de Dispositivos Móviles - Evaluación final
 * Proyecto: SaldoRUTA (tarjeta RUTA Puebla: saldo, recargas y rutas)
 *
 * Integrantes del equipo:
 *  - Gabriel Neri García
 *  - Jessica Reyes Hernández
 *  - Andrea Lizeth Cerón López
 */

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView txtalias, txtsaldo, txtviajes, txtmovimientos;
    private Button btnviaje, btnrecarga, btnruta, btnestaciones, btnajustar, btntarifas,
            btntarjetas, btnsitio, btncompartir;

    private BaseDatos baseDatos;
    private SharedPreferences prefs;
    private int tarjetaId = -1;

    private SimpleDateFormat formato = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());


    private interface AlTerminar {
        void ok(double monto);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtalias = findViewById(R.id.txtalias);
        txtsaldo = findViewById(R.id.txtsaldo);
        txtviajes = findViewById(R.id.txtviajes);
        txtmovimientos = findViewById(R.id.txtmovimientos);
        btnviaje = findViewById(R.id.btnviaje);
        btnrecarga = findViewById(R.id.btnrecarga);
        btnruta = findViewById(R.id.btnruta);
        btnestaciones = findViewById(R.id.btnestaciones);
        btnajustar = findViewById(R.id.btnajustar);
        btntarifas = findViewById(R.id.btntarifas);
        btntarjetas = findViewById(R.id.btntarjetas);
        btnsitio = findViewById(R.id.btnsitio);
        btncompartir = findViewById(R.id.btncompartir);

        baseDatos = new BaseDatos(this);
        prefs = getSharedPreferences("saldoruta_prefs", MODE_PRIVATE);

        btnviaje.setOnClickListener(v -> elegirViaje());
        btnrecarga.setOnClickListener(v -> registrarRecarga());
        btnajustar.setOnClickListener(v -> ajustarSaldo());
        btntarifas.setOnClickListener(v -> configurarTarifas());
        btntarjetas.setOnClickListener(v -> startActivity(new Intent(this, TarjetasActivity.class)));
        btnruta.setOnClickListener(v -> startActivity(new Intent(this, RutaActivity.class)));
        btnestaciones.setOnClickListener(v -> startActivity(new Intent(this, EstacionesActivity.class)));
        btnsitio.setOnClickListener(v -> abrirSitio());
        btncompartir.setOnClickListener(v -> startActivity(
                new Intent(this, EstacionesActivity.class).putExtra("compartir", true)));
    }

    // Se recarga al volver de otras pantallas
    @Override
    protected void onResume() {
        super.onResume();
        mostrarTarjeta();
    }

    // ------------------------------------------------------------ pantalla

    private double tarifa123() {
        return BaseDatos.tarifa123(prefs); // $7.50 si el usuario no la ha cambiado
    }

    private double tarifa4() {
        return BaseDatos.tarifa4(prefs);   // $20.00 si el usuario no la ha cambiado
    }

    private String dinero(double valor) {
        return Calculos.dinero(valor);
    }

    private void mostrarTarjeta() {
        tarjetaId = prefs.getInt("tarjeta_activa", -1);
        Cursor c = null;
        if (tarjetaId != -1) {
            c = baseDatos.obtenerTarjeta(tarjetaId);
            if (!c.moveToFirst()) { // la tarjeta ya no existe
                c.close();
                c = null;
                tarjetaId = -1;
            }
        }

        boolean hayTarjeta = (c != null);
        btnviaje.setEnabled(hayTarjeta);
        btnrecarga.setEnabled(hayTarjeta);
        btnajustar.setEnabled(hayTarjeta);

        if (!hayTarjeta) {
            txtalias.setText("Aún no tienes tarjeta registrada");
            txtsaldo.setText("$0.00");
            txtviajes.setText("Entra a \"Mis tarjetas\" para registrar la tuya");
            txtmovimientos.setText("");
            return;
        }

        double saldo = c.getDouble(3);
        txtalias.setText(c.getString(1));
        txtsaldo.setText(dinero(saldo));
        c.close();

        // Cuántos viajes alcanzan
        String aviso = "";
        if (tarifa123() > 0) {
            int viajes = (int) (saldo / tarifa123());
            aviso = "Te alcanzan " + viajes + " viajes en Líneas 1, 2 y 3";
            if (tarifa4() > 0) {
                aviso = aviso + " (" + (int) (saldo / tarifa4()) + " en Línea 4)";
            }
            if (viajes < 2) {
                aviso = aviso + "\nSaldo bajo: recarga en una máquina de cualquier estación";
            }
        } else {
            aviso = "Configura las tarifas para saber cuántos viajes te alcanzan";
        }
        txtviajes.setText(aviso);

        // Últimos movimientos
        StringBuilder texto = new StringBuilder();
        Cursor m = baseDatos.obtenerMovimientos(tarjetaId, 10);
        while (m.moveToNext()) {
            String tipo = m.getString(1);
            double monto = m.getDouble(2);
            String signo;
            if (tipo.equals("viaje")) {
                signo = "- ";
            } else if (tipo.equals("recarga")) {
                signo = "+ ";
            } else {
                signo = monto >= 0 ? "+ " : "- ";
            }
            texto.append(formato.format(new Date(m.getLong(4)))).append("   ")
                    .append(signo).append(dinero(Math.abs(monto))).append("   ")
                    .append(m.getString(3)).append("\n");
        }
        m.close();
        if (texto.length() == 0) {
            texto.append("Todavía no hay movimientos.");
        }
        txtmovimientos.setText(texto.toString());
    }

    // ------------------------------------------------------------ acciones

    private void elegirViaje() {
        if (tarifa123() <= 0) {
            Toast.makeText(this, "Primero configura las tarifas", Toast.LENGTH_SHORT).show();
            configurarTarifas();
            return;
        }
        final String[] opciones = {
                "Líneas 1, 2 o 3 (" + dinero(tarifa123()) + ")",
                "Línea 4 (" + (tarifa4() > 0 ? dinero(tarifa4()) : "sin tarifa") + ")",
                "Otro monto (alimentadora, etc.)"};
        new AlertDialog.Builder(this)
                .setTitle("¿En qué viajaste?")
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        cobrarViaje(tarifa123(), "Viaje en Línea 1, 2 o 3");
                    } else if (which == 1) {
                        if (tarifa4() <= 0) {
                            Toast.makeText(this, "Configura la tarifa de la Línea 4",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            cobrarViaje(tarifa4(), "Viaje en Línea 4");
                        }
                    } else {
                        pedirMonto("Otro monto", "Monto cobrado ($)", false,
                                monto -> cobrarViaje(monto, "Viaje (otro monto)"));
                    }
                })
                .show();
    }

    private void cobrarViaje(double monto, String descripcion) {
        boolean ok = baseDatos.registrarMovimiento(tarjetaId, "viaje", monto, descripcion);
        if (!ok) {
            Toast.makeText(this, "Saldo insuficiente: recarga tu tarjeta", Toast.LENGTH_LONG).show();
        }
        mostrarTarjeta();
    }

    private void registrarRecarga() {
        pedirMonto("Registrar recarga", "Monto que recargaste en la máquina ($)", false, monto -> {
            baseDatos.registrarMovimiento(tarjetaId, "recarga", monto, "Recarga en máquina");
            mostrarTarjeta();
        });
    }

    private void ajustarSaldo() {
        pedirMonto("Ajustar saldo", "Saldo que muestra la máquina ($)", true, monto -> {
            baseDatos.ajustarSaldo(tarjetaId, monto);
            mostrarTarjeta();
        });
    }

    private void configurarTarifas() {
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(48, 16, 48, 0);

        final EditText edt123 = new EditText(this);
        edt123.setHint("Tarifa Líneas 1, 2 y 3 ($)");
        edt123.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (tarifa123() > 0) {
            edt123.setText(String.format(Locale.US, "%.2f", tarifa123()));
        }
        final EditText edt4 = new EditText(this);
        edt4.setHint("Tarifa Línea 4 ($)");
        edt4.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (tarifa4() > 0) {
            edt4.setText(String.format(Locale.US, "%.2f", tarifa4()));
        }
        caja.addView(edt123);
        caja.addView(edt4);

        new AlertDialog.Builder(this)
                .setTitle("Tarifas vigentes")
                .setMessage("Escribe lo que te cobran hoy; las tarifas pueden cambiar.")
                .setView(caja)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    prefs.edit()
                            .putFloat("tarifa_123", leerNumero(edt123))
                            .putFloat("tarifa_4", leerNumero(edt4))
                            .apply();
                    mostrarTarjeta();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private float leerNumero(EditText campo) {
        try {
            return Float.parseFloat(campo.getText().toString().replace(",", "."));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Cuadro de diálogo con un campo numérico. Si permiteCero es true acepta 0.
    private void pedirMonto(String titulo, String mensaje, final boolean permiteCero,
                            final AlTerminar accion) {
        final EditText campo = new EditText(this);
        campo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        campo.setHint("0.00");
        LinearLayout caja = new LinearLayout(this);
        caja.setPadding(48, 16, 48, 0);
        caja.addView(campo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setView(caja)
                .setPositiveButton("Aceptar", (dialog, which) -> {
                    double monto = leerNumero(campo);
                    boolean valido = permiteCero ? (monto >= 0 && campo.getText().length() > 0)
                            : monto > 0;
                    if (valido) {
                        accion.ok(monto);
                    } else {
                        Toast.makeText(this, "Escribe un monto válido", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirSitio() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://ruta.puebla.gob.mx")));
        } catch (Exception e) {
            Toast.makeText(this, "No hay un navegador instalado", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        baseDatos.close();
    }
}
