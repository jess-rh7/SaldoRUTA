# Datos de estaciones y conexiones

**Equipo:** Gabriel Neri García, Jessica Reyes Hernández, Andrea Lizeth Cerón López

Los datos están en `app/src/main/assets/estaciones.csv` y `conexiones.csv`. Se cargan una sola vez, cuando se crea la base de datos (si cambias los CSV, sube `DB_VERSION` en `BaseDatos.java`: se recargan estaciones y conexiones sin borrar las tarjetas).

## Estaciones por línea (orden de recorrido)

| Línea | Estaciones | Fuentes principales |
|---|---|---|
| 1 Tlaxcalancingo - Chachapa | 38 | Wikipedia; Moovit; Poblanerías |
| 2 Margaritas - Diagonal | 31 (incluye Diagonal Poniente) | Wikipedia; Moovit; Poblanerías |
| 3 Valsequillo - CAPU | 28 + ramal Alpha (2) | RUTA Puebla; Wikipedia; Moovit |
| 4 FINSA - Valsequillo | 26 | Wikipedia |

El número de estaciones coincide con el que reportan las fuentes para las Líneas 1, 2, 3 y 4 (Moovit: 38, 30 más Diagonal Poniente, 28 y Wikipedia/Alcance: 26).

## Conexiones (`conexiones.csv`)
| Entre | Tipo |
|---|---|
| Línea 1 China Poblana - Línea 3 China Poblana | transbordo |
| Línea 1 Constitución de 1917 - 11 Norte - Línea 2 Diagonal Oriente / Diagonal Poniente | transbordo |
| Línea 2 Alpha - Línea 3 (ramal) Alpha | transbordo |
| Línea 3 Terminal Valsequillo - Línea 4 Terminal Valsequillo | transbordo |
| Línea 1 Emiliano Zapata - Línea 4 Atlixco | transbordo |
| Línea 3 Cristal - Línea 3 ramal Prados Agua Azul | mismo servicio |
| Línea 2 Periférico - Línea 4 Periplaza | caminando (se paga otra vez) |

Tipos: `transbordo` = cambio de línea sin salir de la estación (no se paga); `caminando` = se sale y se entra a otra estación (se paga otra tarifa); `mismo_servicio` = cambio entre troncal y ramal. La estación 4 de la Línea 4 se llama ahora **Periplaza** (paradero frente a Periplaza, sobre el Periférico Ecológico).

## Coordenadas
El equipo registró las coordenadas de 14 estaciones principales (16 filas del CSV, porque China Poblana y Terminal Valsequillo están en dos líneas) (terminales, transbordos y estaciones clave) en las columnas `latitud,longitud` de `estaciones.csv`; en la app aparecen como **(registrada)**:

| Estación | Línea(s) | Latitud | Longitud |
|---|---|---|---|
| Terminal Tlaxcalancingo | 1 | 19.0185 | -98.2662 |
| Juárez - Serdán | 1 | 19.0598 | -98.2217 |
| China Poblana | 1, 3 | 19.0637 | -98.1965 |
| Terminal Chachapa | 1 | 19.0518 | -98.1185 |
| Terminal Margaritas | 2 | 18.9602 | -98.2458 |
| Periférico | 2 | 18.9765 | -98.2392 |
| Paseo Bravo | 2 | 19.0445 | -98.2066 |
| Diagonal Oriente | 2 | 19.0672 | -98.2008 |
| Diagonal Poniente | 2 | 19.0664 | -98.2036 |
| Terminal Valsequillo | 3, 4 | 18.9762 | -98.2089 |
| C.U. BUAP | 3 | 19.0041 | -98.2045 |
| Analco | 3 | 19.0416 | -98.1912 |
| Terminal CAPU | 3 | 19.0766 | -98.2041 |
| Periplaza | 4 | 18.9781 | -98.2355 |

Para las demás estaciones la app ofrece:
1. **Con internet (aproximada):** "Ubicar estaciones con internet" usa el Geocoder del teléfono, limitado a la zona de Puebla. Solo busca las que no tienen coordenadas.
2. **Con GPS (precisa):** estando en la estación, "Estoy en esta estación: guardar mi ubicación".

## Cómo corregir o ampliar los datos
- `estaciones.csv`: columnas `linea,orden,nombre,latitud,longitud` (sin comas en los nombres; las coordenadas pueden ir vacías).
- `conexiones.csv`: columnas `linea_a,nombre_a,linea_b,nombre_b,tipo`; los nombres deben coincidir exactamente con `estaciones.csv`.
