package mx.upaep.saldoruta;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class TarjetasActivity extends AppCompatActivity {

    private EditText edtalias, edtnumero, edtsaldo;
    private Button btnagregar;
    private ListView listatarjetas;
    private BaseDatos baseDatos;
    private SharedPreferences prefs;

    private ArrayList<String> textos = new ArrayList<>();
    private ArrayList<Integer> ids = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tarjetas);
        setTitle("Mis tarjetas");

        edtalias = findViewById(R.id.edtalias);
        edtnumero = findViewById(R.id.edtnumero);
        edtsaldo = findViewById(R.id.edtsaldo);
        btnagregar = findViewById(R.id.btnagregar);
        listatarjetas = findViewById(R.id.listatarjetas);
        baseDatos = new BaseDatos(this);
        prefs = getSharedPreferences("saldoruta_prefs", MODE_PRIVATE);

        btnagregar.setOnClickListener(v -> agregar());
        listatarjetas.setOnItemClickListener((parent, view, position, id) -> {
            prefs.edit().putInt("tarjeta_activa", ids.get(position)).apply();
            Toast.makeText(this, "Tarjeta seleccionada", Toast.LENGTH_SHORT).show();
            cargar();
        });
        listatarjetas.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmarBorrar(position);
            return true;
        });

        cargar();
    }

    private void agregar() {
        String alias = edtalias.getText().toString().trim();
        String numero = edtnumero.getText().toString().trim();
        double saldo;
        try {
            saldo = Double.parseDouble(edtsaldo.getText().toString().replace(",", "."));
        } catch (NumberFormatException e) {
            saldo = -1;
        }

        if (alias.isEmpty()) {
            edtalias.setError("Escribe un nombre");
            return;
        }
        if (saldo < 0) {
            edtsaldo.setError("Escribe el saldo (puede ser 0)");
            return;
        }

        long id = baseDatos.crearTarjeta(alias, numero, saldo);
        // La primera tarjeta queda como activa; las demás se eligen tocándolas
        if (prefs.getInt("tarjeta_activa", -1) == -1 && id != -1) {
            prefs.edit().putInt("tarjeta_activa", (int) id).apply();
        }
        edtalias.setText("");
        edtnumero.setText("");
        edtsaldo.setText("");
        Toast.makeText(this, "Tarjeta registrada", Toast.LENGTH_SHORT).show();
        cargar();
    }

    private void cargar() {
        textos.clear();
        ids.clear();
        int activa = prefs.getInt("tarjeta_activa", -1);

        Cursor c = baseDatos.obtenerTarjetas();
        while (c.moveToNext()) {
            ids.add(c.getInt(0));
            String texto = c.getString(1);
            if (!c.getString(2).isEmpty()) {
                texto = texto + "  (" + c.getString(2) + ")";
            }
            texto = texto + "\nSaldo: " + String.format(Locale.US, "$%,.2f", c.getDouble(3));
            if (c.getInt(0) == activa) {
                texto = texto + "   ← en uso";
            }
            textos.add(texto);
        }
        c.close();

        listatarjetas.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, textos));
    }

    private void confirmarBorrar(final int posicion) {
        new AlertDialog.Builder(this)
                .setMessage("¿Borrar esta tarjeta y todos sus movimientos?")
                .setPositiveButton("Borrar", (dialog, which) -> {
                    int id = ids.get(posicion);
                    baseDatos.borrarTarjeta(id);
                    if (prefs.getInt("tarjeta_activa", -1) == id) {
                        prefs.edit().putInt("tarjeta_activa", -1).apply();
                    }
                    cargar();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        baseDatos.close();
    }
}
