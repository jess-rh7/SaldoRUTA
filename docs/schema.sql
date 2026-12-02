-- SaldoRUTA - Script del modelo de datos (SQLite)
-- Equipo: Gabriel Neri García, Jessica Reyes Hernández, Andrea Lizeth Cerón López
-- El mismo esquema se crea en BaseDatos.java (método onCreate).
-- Las tablas estaciones y conexiones se llenan al crear la base desde
-- app/src/main/assets/estaciones.csv y conexiones.csv.

PRAGMA foreign_keys = ON;

CREATE TABLE tarjetas (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    alias   TEXT    NOT NULL,
    numero  TEXT    NOT NULL,            -- '' si no se capturó
    saldo   REAL    NOT NULL,
    creada  INTEGER NOT NULL             -- milisegundos desde 1970
);

CREATE TABLE movimientos (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    tarjeta_id  INTEGER NOT NULL,
    tipo        TEXT    NOT NULL,        -- 'viaje' (resta), 'recarga' (suma) o 'ajuste' (monto con signo)
    monto       REAL    NOT NULL,
    descripcion TEXT    NOT NULL,
    fecha       INTEGER NOT NULL,
    FOREIGN KEY (tarjeta_id) REFERENCES tarjetas(id) ON DELETE CASCADE
);

CREATE TABLE estaciones (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    linea     TEXT    NOT NULL,          -- '1', '2', '3', '3A' (ramal Alpha) o '4'
    orden     INTEGER NOT NULL,          -- posición dentro de la línea
    nombre    TEXT    NOT NULL,
    latitud   REAL    NOT NULL,          -- 0 si aún no se conoce
    longitud  REAL    NOT NULL,
    origen    TEXT    NOT NULL           -- '' (sin dato), 'registrada' (CSV), 'gps' o 'internet' (aproximada)
);

CREATE TABLE conexiones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    estacion_a  INTEGER NOT NULL,
    estacion_b  INTEGER NOT NULL,
    tipo        TEXT    NOT NULL,        -- 'transbordo' (sin costo), 'caminando' (otra tarifa) o 'mismo_servicio'
    FOREIGN KEY (estacion_a) REFERENCES estaciones(id),
    FOREIGN KEY (estacion_b) REFERENCES estaciones(id)
);
