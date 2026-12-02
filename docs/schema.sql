PRAGMA foreign_keys = ON;

CREATE TABLE tarjetas (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    alias   TEXT    NOT NULL,
    numero  TEXT    NOT NULL,
    saldo   REAL    NOT NULL,
    creada  INTEGER NOT NULL
);

CREATE TABLE movimientos (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    tarjeta_id  INTEGER NOT NULL,
    tipo        TEXT    NOT NULL,
    monto       REAL    NOT NULL,
    descripcion TEXT    NOT NULL,
    fecha       INTEGER NOT NULL,
    FOREIGN KEY (tarjeta_id) REFERENCES tarjetas(id) ON DELETE CASCADE
);

CREATE TABLE estaciones (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    linea     TEXT    NOT NULL,
    orden     INTEGER NOT NULL,
    nombre    TEXT    NOT NULL,
    latitud   REAL    NOT NULL,
    longitud  REAL    NOT NULL,
    origen    TEXT    NOT NULL
);

CREATE TABLE conexiones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    estacion_a  INTEGER NOT NULL,
    estacion_b  INTEGER NOT NULL,
    tipo        TEXT    NOT NULL,
    FOREIGN KEY (estacion_a) REFERENCES estaciones(id),
    FOREIGN KEY (estacion_b) REFERENCES estaciones(id)
);
