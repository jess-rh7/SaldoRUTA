# SaldoRUTA

Aplicación Android para llevar el saldo de tu tarjeta RUTA de Puebla, ubicar las estaciones donde recargarla y planear qué líneas tomar para llegar a tu destino.

> **ISW211 - Programación de Dispositivos Móviles - Evaluación final (UPAEP)**
>
> Repositorio: https://github.com/jess-rh7/SaldoRUTA

## Integrantes
- Gabriel Neri García
- Jessica Reyes Hernández
- Andrea Lizeth Cerón López

## Descripción general
SaldoRUTA registra tus tarjetas RUTA, los viajes que haces (que descuentan saldo) y las recargas (que lo suman), y te avisa cuántos viajes te alcanzan. Con tu ubicación te muestra las estaciones más cercanas, que es donde están las máquinas de recarga, y calcula la ruta entre dos estaciones con las líneas, transbordos, paradas y el costo, comparado con tu saldo.

## Problema o necesidad que atiende
Muchas personas se enteran de que no les alcanza el saldo hasta que están en la estación, y quien sale de un lugar poco conocido no sabe qué línea tomar ni dónde transbordar. Más detalle en [`docs/requerimientos.md`](docs/requerimientos.md).

> **Importante:** la app **no lee el saldo real de la tarjeta ni hace recargas en línea** (no se encontró una consulta de saldo ni una recarga en línea oficial). El saldo lo captura el usuario, se actualiza con los viajes y recargas que registra y se corrige con "Ajustar saldo". La recarga se hace en las máquinas de las estaciones.

## Funcionalidades principales
- Varias tarjetas, con saldo, historial y aviso de saldo bajo.
- Registro de viajes y recargas. Tarifas iniciales: **$7.50** en Líneas 1, 2 y 3 y **$20.00** en la Línea 4 (se pueden cambiar en la app).
- **GPS:** estaciones ordenadas por cercanía, estación de origen automática y guardado de la ubicación real de una estación.
- **Geocoder (internet, opcional):** ubicación aproximada de las estaciones.
- Planeador de rutas entre las Líneas 1, 2, 3 (con ramal Alpha) y 4, con transbordos y costo estimado. Los transbordos dentro de la estación no se pagan; solo se paga de nuevo al salir y entrar a otra estación (por ejemplo, Periférico L2 ↔ Periplaza L4).
- Datos de estaciones en archivos CSV fáciles de corregir.
- **Compartir ubicación:** envía por WhatsApp, mensajes o correo un enlace a Google Maps con tu ubicación y la estación de RUTA más cercana. También se puede compartir la ubicación de cualquier estación.
- Acceso al sitio oficial de RUTA.
- Pantalla de inicio y diseño con la identidad visual del equipo **TRITECH** (colores arena y grafito).

## Tecnologías utilizadas
- Android Studio, **Java 11**, `minSdk 24`.
- AndroidX AppCompat y Material Components (tema propio con los colores de TRITECH).
- SQLite con `SQLiteOpenHelper` (y datos iniciales desde `assets`).
- `LocationManager` (GPS y red) y `Geocoder`.
- `Intent.ACTION_SEND` para compartir la ubicación con otras apps.
- Algoritmo de Dijkstra para calcular la ruta con menos paradas y transbordos.
- `SharedPreferences` para la tarjeta en uso y las tarifas.

## Instrucciones para clonar, abrir, compilar y ejecutar
1. Clonar: `git clone https://github.com/jess-rh7/SaldoRUTA.git` (o descargar el ZIP desde la página del repositorio: botón **Code > Download ZIP**).
2. Abrir la carpeta en **Android Studio** y esperar a que termine la sincronización de Gradle (Android Studio crea `local.properties` con la ruta de tu SDK; ese archivo no se sube al repositorio).
3. Compilar con **Build > Make Project**.
4. Conectar un teléfono Android con **depuración USB** activada y pulsar **Run**.
5. En la app: registra tu tarjeta en **Mis tarjetas**, revisa las **Tarifas** y, en **Estaciones y recarga**, pulsa **Ubicar estaciones con internet** para las estaciones que aún no tienen coordenadas.
6. Para probar el GPS, activa la ubicación del teléfono y acepta el permiso.

> En un emulador la ubicación es simulada; para probar el GPS y la estación más cercana se usa un teléfono físico.

## Estructura del proyecto
```
app/src/main/java/mx/upaep/saldoruta/
  SplashActivity.java     Pantalla de inicio con el logo de TRITECH
  MainActivity.java       Saldo, movimientos, viajes, recargas y tarifas
  TarjetasActivity.java   Alta, selección y borrado de tarjetas
  RutaActivity.java       Planeador de rutas (Dijkstra) y estación más cercana
  EstacionesActivity.java Estaciones, cercanía, GPS, Geocoder y compartir ubicación
  BaseDatos.java          SQLite (tarjetas, movimientos, estaciones, conexiones)
  Calculos.java           Dijkstra, cobro de la ruta y redondeo de dinero (sin Android)
app/src/test/java/mx/upaep/saldoruta/
  CalculosTest.java       Pruebas unitarias de rutas y dinero con los CSV reales
app/src/main/assets/
  estaciones.csv          Estaciones por línea y orden (con coordenadas cuando se conocen)
  conexiones.csv          Transbordos y cambios de ramal
docs/
  requerimientos.md       Documento de requerimientos
  modelo_datos.md         Explicación del modelo de datos
  datos_estaciones.md     Origen y límites de los datos de estaciones
  schema.sql              Script de la base de datos
  img/                    Prototipos, flujo de navegación y diagrama del modelo
```

## Documentación
- [Requerimientos](docs/requerimientos.md)
- [Modelo de datos](docs/modelo_datos.md) y [script SQL](docs/schema.sql)
- [Datos de estaciones](docs/datos_estaciones.md)
- Prototipos: [inicio](docs/img/mockup_0_inicio.png), [principal](docs/img/mockup_1_principal.png), [ruta](docs/img/mockup_2_ruta.png), [estaciones](docs/img/mockup_3_estaciones.png), [tarjetas](docs/img/mockup_4_tarjetas.png), [flujo de navegación](docs/img/flujo_navegacion.png)

## Prototipos de pantallas
<p>
<img src="docs/img/mockup_0_inicio.png" width="170">
<img src="docs/img/mockup_1_principal.png" width="170">
<img src="docs/img/mockup_2_ruta.png" width="170">
<img src="docs/img/mockup_3_estaciones.png" width="170">
<img src="docs/img/mockup_4_tarjetas.png" width="170">
</p>

## Fuentes consultadas (formato APA 7)
- Android Developers. (s. f.). *Geocoder*. Google. https://developer.android.com/reference/android/location/Geocoder
- Android Developers. (s. f.). *Location and sensors overview*. Google. https://developer.android.com/develop/sensors-and-location
- Android Developers. (s. f.). *Request runtime permissions*. Google. https://developer.android.com/training/permissions/requesting
- Android Developers. (s. f.). *Save data using SQLite*. Google. https://developer.android.com/training/data-storage/sqlite
- Moovit. (s. f.). *Línea 1 (Tlaxcalancingo - Chachapa): horarios, paradas y mapas*. https://moovitapp.com/index/es-419/transporte_p%C3%BAblico-line-l%C3%8Dnea_1-Puebla-3722-1454003-8932061-1
- Moovit. (s. f.). *Línea 2 (T. Margaritas - Diagonal): horarios, paradas y mapas*. https://moovitapp.com/index/es-419/transporte_p%C3%BAblico-line-L%C3%8DNEA_2-Puebla-3722-1454003-8932040-1
- Moovit. (s. f.). *Línea 3 (Valsequillo - CAPU): horarios, paradas y mapas*. https://moovitapp.com/index/es-419/transporte_p%C3%BAblico-line-l%C3%8Dnea_3-Puebla-3722-1454003-51131349-1
- Poblanerías. (2025, agosto). *Cómo funciona el RUTA en Puebla: recorridos de las 4 líneas*. https://www.poblanerias.com/2025/08/como-funciona-el-ruta-en-puebla/
- Red Urbana de Transporte Articulado. (s. f.). En *Wikipedia*. https://es.wikipedia.org/wiki/Red_Urbana_de_Transporte_Articulado
- RUTA Puebla. (s. f.). *Línea 3: Valsequillo-CAPU*. https://ruta.puebla.gob.mx/linea-3
- Telediario. (s. f.). *Cuánto cuesta el viaje en RUTA Puebla*. https://www.telediario.mx/comunidad/cuanto-cuesta-el-viaje-en-ruta-puebla
- Telediario. (s. f.). *Líneas de RUTA en Puebla: ¿cuántas hay?* https://www.telediario.mx/comunidad/lineas-de-ruta-en-puebla-cuantas-hay
