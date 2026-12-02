# Modelo de datos - SaldoRUTA

**Equipo:** Gabriel Neri García, Jessica Reyes Hernández, Andrea Lizeth Cerón López

Archivos: [`schema.sql`](schema.sql) (script) y [`img/modelo_er.png`](img/modelo_er.png) (diagrama).

![Modelo de datos](img/modelo_er.png)

## Cómo se almacena, consulta y actualiza la información

La app usa SQLite local (`saldoruta.db`) con cuatro tablas y `SharedPreferences` para dos ajustes.

| Dato | Dónde | Cómo se maneja (`BaseDatos.java`) |
|---|---|---|
| Tarjetas del usuario | `tarjetas` | `crearTarjeta`, `obtenerTarjetas`, `borrarTarjeta`. El saldo se guarda en la tarjeta y se actualiza con cada movimiento. |
| Viajes, recargas y ajustes | `movimientos` | `registrarMovimiento` inserta el movimiento y actualiza el saldo en una sola transacción. Un viaje no se registra si el saldo no alcanza. `ajustarSaldo` corrige el saldo con lo que muestra la máquina de la estación. `obtenerMovimientos` lista los más recientes. |
| Estaciones de RUTA | `estaciones` | Se cargan al crear la base desde `assets/estaciones.csv`. `obtenerEstaciones` las lista por línea y orden. `guardarUbicacionEstacion` guarda la latitud y longitud (por GPS o por internet). |
| Conexiones entre líneas | `conexiones` | Se cargan desde `assets/conexiones.csv`. `obtenerConexiones` alimenta el grafo con el que se calcula la ruta. |
| Tarjeta en uso y tarifas | `SharedPreferences` (`saldoruta_prefs`) | Claves `tarjeta_activa`, `tarifa_123` y `tarifa_4`. Las tarifas inician en $7.50 (Líneas 1, 2 y 3) y $20.00 (Línea 4) y el usuario puede cambiarlas. |

- **Saldo:** inicia con lo que el usuario captura; después sube con las recargas y baja con los viajes. Si el usuario ve otro saldo en la máquina, usa **Ajustar saldo** y queda un movimiento de tipo `ajuste`.
- **Ubicación de estaciones:** `origen` indica de dónde viene el dato (`''` sin dato, `registrada` cargada desde el CSV, `gps` tomada por el usuario en la estación, `internet` aproximada por el Geocoder). Latitud y longitud en 0 significan "sin ubicación".
- **Conexiones:** `transbordo` es un cambio de línea sin salir de la estación (no se paga); `caminando` obliga a salir y entrar a otra estación (se paga otra tarifa); `mismo_servicio` es el cambio entre troncal y ramal (por ejemplo, Línea 3 hacia Alpha).
- **Borrado:** al borrar una tarjeta se borran sus movimientos (`ON DELETE CASCADE`).
- **Persistencia:** los datos permanecen en el teléfono aunque se cierre la app.
- **Versión:** `DB_VERSION = 2`. Al subir la versión, onUpgrade vuelve a cargar estaciones y conexiones desde los CSV y conserva las tarjetas y los movimientos.
