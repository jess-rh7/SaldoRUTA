package mx.upaep.saldoruta;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class BaseDatos extends SQLiteOpenHelper {
    private static final int DB_VERSION = 2;

    private Context contexto;

    public BaseDatos(Context context) {
        super(context, "saldoruta.db", null, DB_VERSION);
        contexto = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tarjetas ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "alias TEXT NOT NULL,"
                + "numero TEXT NOT NULL,"
                + "saldo REAL NOT NULL,"
                + "creada INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE movimientos ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "tarjeta_id INTEGER NOT NULL,"
                + "tipo TEXT NOT NULL,"
                + "monto REAL NOT NULL,"
                + "descripcion TEXT NOT NULL,"
                + "fecha INTEGER NOT NULL,"
                + "FOREIGN KEY (tarjeta_id) REFERENCES tarjetas(id) ON DELETE CASCADE)");
        crearEstacionesYConexiones(db);
    }

    private void crearEstacionesYConexiones(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE estaciones ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "linea TEXT NOT NULL,"
                + "orden INTEGER NOT NULL,"
                + "nombre TEXT NOT NULL,"
                + "latitud REAL NOT NULL,"
                + "longitud REAL NOT NULL,"
                + "origen TEXT NOT NULL)");
        db.execSQL("CREATE TABLE conexiones ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "estacion_a INTEGER NOT NULL,"
                + "estacion_b INTEGER NOT NULL,"
                + "tipo TEXT NOT NULL,"
                + "FOREIGN KEY (estacion_a) REFERENCES estaciones(id),"
                + "FOREIGN KEY (estacion_b) REFERENCES estaciones(id))");

        sembrarEstaciones(db);
        sembrarConexiones(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS conexiones");
        db.execSQL("DROP TABLE IF EXISTS estaciones");
        crearEstacionesYConexiones(db);
    }

    private void sembrarEstaciones(SQLiteDatabase db) {
        try {
            BufferedReader lector = new BufferedReader(
                    new InputStreamReader(contexto.getAssets().open("estaciones.csv"), "UTF-8"));
            String texto = lector.readLine();
            while ((texto = lector.readLine()) != null) {
                texto = texto.trim();
                if (texto.isEmpty()) {
                    continue;
                }
                String[] p = texto.split(",", -1);
                ContentValues valores = new ContentValues();
                valores.put("linea", p[0]);
                valores.put("orden", Integer.parseInt(p[1]));
                valores.put("nombre", p[2]);
                double lat = 0;
                double lon = 0;
                if (p.length >= 5 && !p[3].isEmpty() && !p[4].isEmpty()) {
                    lat = Double.parseDouble(p[3]);
                    lon = Double.parseDouble(p[4]);
                }
                valores.put("latitud", lat);
                valores.put("longitud", lon);
                valores.put("origen", (lat == 0 && lon == 0) ? "" : "registrada");
                db.insert("estaciones", null, valores);
            }
            lector.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void sembrarConexiones(SQLiteDatabase db) {
        try {
            BufferedReader lector = new BufferedReader(
                    new InputStreamReader(contexto.getAssets().open("conexiones.csv"), "UTF-8"));
            String texto = lector.readLine();
            while ((texto = lector.readLine()) != null) {
                texto = texto.trim();
                if (texto.isEmpty()) {
                    continue;
                }
                String[] p = texto.split(",");
                long a = buscarId(db, p[0], p[1]);
                long b = buscarId(db, p[2], p[3]);
                if (a != -1 && b != -1) {
                    ContentValues valores = new ContentValues();
                    valores.put("estacion_a", a);
                    valores.put("estacion_b", b);
                    valores.put("tipo", p[4]);
                    db.insert("conexiones", null, valores);
                }
            }
            lector.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private long buscarId(SQLiteDatabase db, String linea, String nombre) {
        Cursor c = db.rawQuery("SELECT id FROM estaciones WHERE linea = ? AND nombre = ?",
                new String[]{linea, nombre});
        long id = -1;
        if (c.moveToFirst()) {
            id = c.getLong(0);
        }
        c.close();
        return id;
    }

    public static double tarifa123(SharedPreferences prefs) {
        return Calculos.redondear(prefs.getFloat("tarifa_123", (float) Calculos.TARIFA_123));
    }

    public static double tarifa4(SharedPreferences prefs) {
        return Calculos.redondear(prefs.getFloat("tarifa_4", (float) Calculos.TARIFA_4));
    }

    public long crearTarjeta(String alias, String numero, double saldo) {
        ContentValues valores = new ContentValues();
        valores.put("alias", alias);
        valores.put("numero", numero);
        valores.put("saldo", Calculos.redondear(saldo));
        valores.put("creada", System.currentTimeMillis());
        return getWritableDatabase().insert("tarjetas", null, valores);
    }

    public Cursor obtenerTarjetas() {
        return getReadableDatabase().rawQuery(
                "SELECT id, alias, numero, saldo FROM tarjetas ORDER BY creada", null);
    }

    public Cursor obtenerTarjeta(int id) {
        return getReadableDatabase().rawQuery(
                "SELECT id, alias, numero, saldo FROM tarjetas WHERE id = ?",
                new String[]{String.valueOf(id)});
    }

    public double saldoDe(int tarjetaId) {
        Cursor c = obtenerTarjeta(tarjetaId);
        double saldo = 0;
        if (c.moveToFirst()) {
            saldo = c.getDouble(3);
        }
        c.close();
        return Calculos.redondear(saldo);
    }

    public void borrarTarjeta(int id) {
        getWritableDatabase().delete("tarjetas", "id = ?", new String[]{String.valueOf(id)});
    }

    public boolean registrarMovimiento(int tarjetaId, String tipo, double monto, String descripcion) {
        monto = Calculos.redondear(monto);
        double saldo = saldoDe(tarjetaId);
        double nuevoSaldo;
        if (tipo.equals("viaje")) {
            if (saldo < monto) {
                return false;
            }
            nuevoSaldo = Calculos.redondear(saldo - monto);
        } else {
            nuevoSaldo = Calculos.redondear(saldo + monto);
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues mov = new ContentValues();
            mov.put("tarjeta_id", tarjetaId);
            mov.put("tipo", tipo);
            mov.put("monto", monto);
            mov.put("descripcion", descripcion);
            mov.put("fecha", System.currentTimeMillis());
            db.insert("movimientos", null, mov);

            ContentValues tar = new ContentValues();
            tar.put("saldo", nuevoSaldo);
            db.update("tarjetas", tar, "id = ?", new String[]{String.valueOf(tarjetaId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return true;
    }

    public void ajustarSaldo(int tarjetaId, double saldoReal) {
        double diferencia = Calculos.redondear(saldoReal - saldoDe(tarjetaId));
        if (diferencia == 0) {
            return;
        }
        registrarMovimiento(tarjetaId, "ajuste", diferencia, "Ajuste según la máquina");
    }

    public Cursor obtenerMovimientos(int tarjetaId, int limite) {
        return getReadableDatabase().rawQuery(
                "SELECT id, tipo, monto, descripcion, fecha FROM movimientos "
                        + "WHERE tarjeta_id = ? ORDER BY fecha DESC LIMIT " + limite,
                new String[]{String.valueOf(tarjetaId)});
    }

    public Cursor obtenerEstaciones() {
        return getReadableDatabase().rawQuery(
                "SELECT id, linea, orden, nombre, latitud, longitud, origen "
                        + "FROM estaciones ORDER BY linea, orden", null);
    }

    public void guardarUbicacionEstacion(int id, double latitud, double longitud, String origen) {
        ContentValues valores = new ContentValues();
        valores.put("latitud", latitud);
        valores.put("longitud", longitud);
        valores.put("origen", origen);
        getWritableDatabase().update("estaciones", valores, "id = ?",
                new String[]{String.valueOf(id)});
    }

    public Cursor obtenerConexiones() {
        return getReadableDatabase().rawQuery(
                "SELECT estacion_a, estacion_b, tipo FROM conexiones", null);
    }
}
