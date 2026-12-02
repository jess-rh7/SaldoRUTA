package mx.upaep.saldoruta;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;

/*
 * Pruebas del cálculo de rutas y de dinero con los CSV reales de la app.
 * Se ejecutan en la computadora (clic derecho > Run 'CalculosTest'), sin teléfono.
 */
public class CalculosTest {

    private static final String ASSETS = "src/main/assets/";

    private ArrayList<String> lineas = new ArrayList<>();
    private ArrayList<String> nombres = new ArrayList<>();
    private Calculos calculos;

    public CalculosTest() throws IOException {
        for (String[] p : leer("estaciones.csv")) {
            lineas.add(p[0]);
            nombres.add(p[2]);
        }
        calculos = new Calculos(lineas.toArray(new String[0]), nombres.toArray(new String[0]));
        for (String[] p : leer("conexiones.csv")) {
            calculos.agregarConexion(indice(p[0], p[1]), indice(p[2], p[3]),
                    Calculos.tipoConexion(p[4]));
        }
    }

    private ArrayList<String[]> leer(String archivo) throws IOException {
        ArrayList<String[]> filas = new ArrayList<>();
        BufferedReader lector = new BufferedReader(new InputStreamReader(
                new FileInputStream(ASSETS + archivo), "UTF-8"));
        String texto = lector.readLine(); // encabezado
        while ((texto = lector.readLine()) != null) {
            if (!texto.trim().isEmpty()) {
                filas.add(texto.trim().split(",", -1));
            }
        }
        lector.close();
        return filas;
    }

    private int indice(String linea, String nombre) {
        for (int i = 0; i < nombres.size(); i++) {
            if (lineas.get(i).equals(linea) && nombres.get(i).equals(nombre)) {
                return i;
            }
        }
        throw new IllegalArgumentException("No existe la estación " + nombre + " (Línea " + linea + ")");
    }

    private Calculos.Resultado ruta(String lineaA, String a, String lineaB, String b) {
        return calculos.calcular(indice(lineaA, a), indice(lineaB, b),
                Calculos.TARIFA_123, Calculos.TARIFA_4);
    }

    @Test
    public void redondeaCentavos() {
        assertEquals(8.30, Calculos.redondear((double) 8.3f), 0.0);
        assertEquals(15.00, Calculos.redondear(7.50 + 7.50), 0.0);
        assertEquals(0.30, Calculos.redondear(0.1 + 0.2), 0.0);
        assertEquals("$1,234.50", Calculos.dinero(1234.5));
    }

    @Test
    public void mismaLineaUnPago() {
        Calculos.Resultado r = ruta("3", "Terminal Valsequillo", "3", "Terminal CAPU");
        assertTrue(r.encontrada);
        assertEquals(1, r.abordajes);
        assertEquals(1, r.pagos);
        assertEquals(7.50, r.costo, 0.0);
    }

    @Test
    public void transbordoDentroDeLaEstacionNoSePaga() {
        Calculos.Resultado r = ruta("1", "Terminal Tlaxcalancingo", "3", "Terminal CAPU");
        assertEquals(2, r.abordajes);
        assertEquals(1, r.pagos);
        assertEquals(7.50, r.costo, 0.0);
    }

    @Test
    public void origenEnEstacionDeTransbordoNoCobraDoble() {
        // Antes salía "Línea 1: de China Poblana a China Poblana (0 paradas)" y cobraba dos veces
        Calculos.Resultado r = ruta("1", "China Poblana", "3", "Terminal CAPU");
        assertEquals(1, r.abordajes);
        assertEquals(1, r.pagos);
        assertEquals(7.50, r.costo, 0.0);
        assertTrue(!r.texto.contains("0 paradas"));
    }

    @Test
    public void mismaEstacionEnDosLineas() {
        Calculos.Resultado r = ruta("1", "China Poblana", "3", "China Poblana");
        assertEquals(0, r.abordajes);
    }

    @Test
    public void conLinea4SeCobraLaTarifaMasAlta() {
        Calculos.Resultado r = ruta("3", "Terminal CAPU", "4", "Terminal FINSA");
        assertEquals(1, r.pagos);
        assertEquals(20.00, r.costo, 0.0);
    }

    @Test
    public void salirDePeriplazaAPerifericoSePagaDeNuevo() {
        Calculos.Resultado r = ruta("2", "Terminal Margaritas", "4", "Periplaza");
        assertEquals(1, r.abordajes);
        assertEquals(1, r.pagos);
        assertTrue(r.texto.contains("camina a Periplaza"));

        Calculos.Resultado r2 = ruta("2", "Terminal Margaritas", "4", "Huejotzingo");
        assertEquals(2, r2.pagos);
        assertEquals(27.50, r2.costo, 0.0);
    }

    @Test
    public void soloCaminando() {
        Calculos.Resultado r = ruta("2", "Periférico", "4", "Periplaza");
        assertEquals(0, r.abordajes);
        assertTrue(r.texto.contains("camina"));
    }

    @Test
    public void todasLasEstacionesSeConectan() {
        int origen = indice("1", "Terminal Tlaxcalancingo");
        for (int i = 0; i < nombres.size(); i++) {
            if (i != origen) {
                assertTrue("Sin ruta a " + nombres.get(i),
                        calculos.calcular(origen, i, 7.5, 20).encontrada);
            }
        }
    }
}
