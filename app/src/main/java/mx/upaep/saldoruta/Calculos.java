package mx.upaep.saldoruta;

import java.util.ArrayList;
import java.util.Locale;

/*
 * Cálculos que no dependen de Android: redondeo de dinero y búsqueda de rutas.
 * Al no usar clases de Android se pueden probar con JUnit (ver CalculosTest).
 */
public class Calculos {

    // Tarifas iniciales (el usuario las puede cambiar en "Tarifas")
    public static final double TARIFA_123 = 7.50;
    public static final double TARIFA_4 = 20.00;

    // Tipos de unión entre dos estaciones del grafo
    public static final int MISMA_LINEA = 0;   // estaciones seguidas o cambio troncal-ramal
    public static final int TRANSBORDO = 1;    // cambio de línea sin salir: no se paga
    public static final int CAMINANDO = 2;     // se sale y se entra a otra estación: se paga otra vez

    // "Peso" de cada unión para Dijkstra (una parada pesa 1)
    private static final int PESO_TRANSBORDO = 8;
    private static final int PESO_CAMINANDO = 10;

    // ------------------------------------------------------------ dinero

    // Redondea a centavos para evitar errores como 8.300000190734863
    public static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    public static String dinero(double valor) {
        return String.format(Locale.US, "$%,.2f", valor);
    }

    public static int tipoConexion(String texto) {
        if (texto.equals("transbordo")) {
            return TRANSBORDO;
        }
        if (texto.equals("caminando")) {
            return CAMINANDO;
        }
        return MISMA_LINEA; // 'mismo_servicio'
    }

    public static String nombreLinea(String linea) {
        if (linea.equals("3A")) {
            return "Línea 3, ramal Alpha";
        }
        return "Línea " + linea;
    }

    // ------------------------------------------------------------ rutas

    public static class Resultado {
        public boolean encontrada = false;
        public String texto = "";
        public double costo = 0;
        public int abordajes = 0;
        public int pagos = 0;
        public boolean faltaTarifa = false;
    }

    private final String[] lineas;
    private final String[] nombres;
    private final int total;
    // Cada vecino es {destino, peso, tipo}
    private final ArrayList<ArrayList<int[]>> vecinos = new ArrayList<>();

    // lineas y nombres deben venir ordenados por línea y orden de recorrido
    public Calculos(String[] lineas, String[] nombres) {
        this.lineas = lineas;
        this.nombres = nombres;
        this.total = lineas.length;
        for (int i = 0; i < total; i++) {
            vecinos.add(new ArrayList<int[]>());
        }
        // Estaciones seguidas de una misma línea: 1 parada de distancia
        for (int i = 1; i < total; i++) {
            if (lineas[i].equals(lineas[i - 1])) {
                vecinos.get(i - 1).add(new int[]{i, 1, MISMA_LINEA});
                vecinos.get(i).add(new int[]{i - 1, 1, MISMA_LINEA});
            }
        }
    }

    public void agregarConexion(int a, int b, int tipo) {
        int peso = 1;
        if (tipo == TRANSBORDO) {
            peso = PESO_TRANSBORDO;
        } else if (tipo == CAMINANDO) {
            peso = PESO_CAMINANDO;
        }
        vecinos.get(a).add(new int[]{b, peso, tipo});
        vecinos.get(b).add(new int[]{a, peso, tipo});
    }

    private double tarifaDe(String linea, double tarifa123, double tarifa4) {
        return linea.equals("4") ? tarifa4 : tarifa123;
    }

    /*
     * Calcula la ruta con menos paradas y transbordos (Dijkstra) y su costo.
     * Regla de cobro: al transbordar sin salir de la estación no se paga; si se sale
     * y se entra a otra estación, se paga de nuevo. En cada pago se cobra la tarifa
     * más alta de las líneas usadas en ese tramo (por ejemplo, si se usa la Línea 4).
     */
    public Resultado calcular(int origen, int destino, double tarifa123, double tarifa4) {
        Resultado r = new Resultado();
        if (origen < 0 || destino < 0 || origen >= total || destino >= total) {
            return r;
        }

        double infinito = 1e9;
        double[] distancia = new double[total];
        int[] anterior = new int[total];
        int[] tipoLlegada = new int[total];
        boolean[] visto = new boolean[total];
        for (int i = 0; i < total; i++) {
            distancia[i] = infinito;
            anterior[i] = -1;
        }
        distancia[origen] = 0;

        for (int paso = 0; paso < total; paso++) {
            int u = -1;
            for (int i = 0; i < total; i++) {
                if (!visto[i] && (u == -1 || distancia[i] < distancia[u])) {
                    u = i;
                }
            }
            if (u == -1 || distancia[u] >= infinito) {
                break;
            }
            visto[u] = true;
            for (int[] v : vecinos.get(u)) {
                if (distancia[u] + v[1] < distancia[v[0]]) {
                    distancia[v[0]] = distancia[u] + v[1];
                    anterior[v[0]] = u;
                    tipoLlegada[v[0]] = v[2];
                }
            }
        }

        if (distancia[destino] >= infinito) {
            return r;
        }
        r.encontrada = true;

        ArrayList<Integer> camino = new ArrayList<>();
        for (int n = destino; n != -1; n = anterior[n]) {
            camino.add(0, n);
        }

        // Tramos: {inicio, fin, tipo de la unión que sigue (-1 si es el último)}
        ArrayList<int[]> tramos = new ArrayList<>();
        int inicio = 0;
        for (int i = 1; i <= camino.size(); i++) {
            int tipo = (i == camino.size()) ? -1 : tipoLlegada[camino.get(i)];
            if (tipo == MISMA_LINEA) {
                continue;
            }
            tramos.add(new int[]{inicio, i - 1, tipo});
            inicio = i;
        }

        StringBuilder texto = new StringBuilder();
        int pendiente = -1;    // unión acumulada antes del siguiente tramo
        int ultimoFin = -1;    // posición en el camino donde terminó el último tramo
        double tarifaGrupo = 0;

        for (int[] t : tramos) {
            int paradas = t[1] - t[0];
            if (paradas == 0) {
                // Solo se pasa por la estación (por ejemplo, el origen es un transbordo)
                pendiente = Math.max(pendiente, t[2]);
                continue;
            }
            int a = camino.get(t[0]);
            int b = camino.get(t[1]);

            // Cómo se llega a este tramo
            if (ultimoFin == -1) {
                if (pendiente == CAMINANDO) {
                    texto.append("Sal de ").append(nombres[camino.get(0)])
                            .append(" y camina a ").append(nombres[a]).append("\n");
                }
            } else {
                String desde = nombres[camino.get(ultimoFin)];
                if (pendiente == CAMINANDO) {
                    texto.append("    Sal de ").append(desde).append(" y camina a ").append(nombres[a])
                            .append(" (se paga otra tarifa)\n");
                    r.costo += tarifaGrupo;
                    r.pagos++;
                    tarifaGrupo = 0;
                } else if (desde.equals(nombres[a])) {
                    texto.append("    Transborda en ").append(desde).append(" sin salir (sin costo)\n");
                } else {
                    texto.append("    Transborda de ").append(desde).append(" a ").append(nombres[a])
                            .append(" sin salir (sin costo)\n");
                }
            }

            boolean pasaPorRamal = false;
            for (int k = t[0]; k <= t[1]; k++) {
                if (lineas[camino.get(k)].equals("3A")) {
                    pasaPorRamal = true;
                }
            }
            String etiqueta = "Línea " + lineas[a].substring(0, 1);
            if (pasaPorRamal) {
                etiqueta = etiqueta + " (con ramal Alpha)";
            }
            r.abordajes++;
            texto.append(r.abordajes).append(") ").append(etiqueta).append(": de ")
                    .append(nombres[a]).append(" a ").append(nombres[b])
                    .append(" (").append(paradas).append(paradas == 1 ? " parada)" : " paradas)")
                    .append("\n");

            double tarifa = tarifaDe(lineas[a], tarifa123, tarifa4);
            if (tarifa <= 0) {
                r.faltaTarifa = true;
            }
            tarifaGrupo = Math.max(tarifaGrupo, tarifa);
            ultimoFin = t[1];
            pendiente = t[2];
        }

        if (r.abordajes == 0) {
            if (pendiente == CAMINANDO) {
                r.texto = "No necesitas abordar: camina de " + nombres[origen]
                        + " a " + nombres[destino] + ".";
            } else {
                r.texto = "El origen y el destino están en la misma estación; no necesitas abordar.";
            }
            return r;
        }
        r.costo = redondear(r.costo + tarifaGrupo);
        r.pagos++;

        if (pendiente == CAMINANDO && ultimoFin < camino.size() - 1) {
            texto.append("    Sal de ").append(nombres[camino.get(ultimoFin)])
                    .append(" y camina a ").append(nombres[destino]).append("\n");
        }
        r.texto = texto.toString();
        return r;
    }
}
