# Documento de requerimientos - SaldoRUTA

**Materia:** ISW211 - Programación de Dispositivos Móviles
**Equipo:** Gabriel Neri García, Jessica Reyes Hernández, Andrea Lizeth Cerón López

## 1. Problema o necesidad
Quien usa RUTA en Puebla paga con una tarjeta de prepago, pero no siempre sabe cuánto saldo le queda ni cuántos viajes le alcanzan. Según las fuentes consultadas, la recarga se hace en máquinas de las estaciones, y el saldo se consulta en las máquinas de cobro, así que muchas veces el usuario se entera de que no le alcanza hasta que está en la estación. Además, quien sale de un lugar poco conocido no sabe qué línea tomar ni dónde transbordar para llegar a su destino.

## 2. Objetivo general
Desarrollar una aplicación Android que lleve el control del saldo de la tarjeta RUTA del usuario (viajes y recargas), le diga dónde están las estaciones más cercanas para recargar y le sugiera qué líneas tomar, con sus transbordos y costo, para llegar a su destino a partir de su ubicación.

## 3. Usuarios
- Estudiantes y trabajadores de la zona metropolitana de Puebla que usan RUTA con frecuencia.
- Personas que usan RUTA ocasionalmente y no conocen bien las líneas ni los transbordos.

## 4. Funcionalidades principales
1. Registrar una o varias tarjetas con el saldo que muestra la máquina.
2. Registrar viajes (descuentan saldo) y recargas (suman saldo) y ver el historial.
3. Avisar cuántos viajes alcanzan y cuándo el saldo es bajo.
4. Ajustar el saldo con el valor real de la máquina.
5. Listar las estaciones, ordenarlas por cercanía con el GPS y abrirlas en el mapa.
6. Ubicar las estaciones con internet o guardar la ubicación real estando en la estación.
7. Planear una ruta entre dos estaciones (o desde la estación más cercana a la ubicación del usuario) con líneas, transbordos, número de paradas y costo estimado.
8. Comparar el costo del viaje con el saldo de la tarjeta y registrar el viaje.

## 5. Requerimientos funcionales
| ID | Requerimiento |
|---|---|
| RF-01 | La app debe permitir registrar tarjetas con nombre, número (opcional) y saldo inicial, y elegir cuál está en uso. |
| RF-02 | La app debe permitir registrar viajes y recargas, actualizando el saldo; no debe registrar un viaje si el saldo no alcanza. |
| RF-03 | La app debe mostrar el saldo, los últimos movimientos y cuántos viajes alcanzan con las tarifas configuradas. |
| RF-04 | La app debe traer las tarifas vigentes ($7.50 Líneas 1, 2 y 3; $20.00 Línea 4) y permitir al usuario cambiarlas. |
| RF-05 | La app debe permitir ajustar el saldo con el valor que muestra la máquina. |
| RF-06 | La app debe listar las estaciones de las Líneas 1, 2, 3 (con ramal Alpha) y 4. |
| RF-07 | La app debe solicitar el permiso de ubicación y ordenar las estaciones de la más cercana a la más lejana. |
| RF-08 | La app debe poder ubicar estaciones con el servicio de direcciones del teléfono (Geocoder) limitando la búsqueda a la zona de Puebla, y marcarlas como aproximadas. |
| RF-09 | La app debe permitir guardar la ubicación GPS del usuario como ubicación de una estación. |
| RF-10 | La app debe abrir una estación en la app de mapas. |
| RF-11 | La app debe calcular la ruta con menos paradas y transbordos entre dos estaciones, indicando línea, estación de subida y bajada, paradas y transbordos. |
| RF-12 | La app debe estimar el costo y compararlo con el saldo de la tarjeta en uso. Los transbordos dentro de la estación no se pagan; se paga de nuevo solo al salir y entrar a otra estación. En cada pago se cobra la tarifa más alta de las líneas usadas ($7.50 L1-L3, $20.00 L4). |
| RF-13 | La app debe permitir elegir como origen la estación más cercana a la ubicación del usuario. |
| RF-14 | La app debe permitir registrar el viaje calculado en la tarjeta. |
| RF-15 | La app debe ofrecer un acceso al sitio oficial de RUTA. |
| RF-16 | La app debe permitir compartir la ubicación del usuario (enlace a Google Maps y estación de RUTA más cercana) con otras apps como WhatsApp o mensajes. |
| RF-17 | La app debe permitir compartir la ubicación de una estación. |
| RF-18 | La app debe mostrar una pantalla de inicio con el logo del equipo TRITECH. |

## 6. Requerimientos no funcionales
| ID | Requerimiento |
|---|---|
| RNF-01 | **Compatibilidad:** Android 7.0 (API 24) o superior. |
| RNF-02 | **Privacidad:** los datos de tarjetas y movimientos se guardan solo en el teléfono. El internet se usa únicamente, y de forma opcional, para ubicar estaciones con el Geocoder. |
| RNF-03 | **Uso sin conexión:** saldo, historial y cálculo de rutas funcionan sin internet. |
| RNF-04 | **Permisos mínimos:** solo ubicación, y se solicita cuando el usuario la necesita. |
| RNF-05 | **Honestidad de los datos:** las estaciones y transbordos provienen de fuentes públicas y la app avisa que la ruta debe confirmarse con el mapa oficial; las ubicaciones obtenidas por internet se marcan como aproximadas. |
| RNF-06 | **Mantenibilidad:** las estaciones y conexiones están en archivos CSV, por lo que se pueden corregir sin cambiar el código. |
| RNF-07 | **Código:** Java sencillo, con una clase por pantalla, una clase de base de datos y una clase de cálculos (rutas y dinero) sin dependencias de Android, cubierta con pruebas unitarias. El dinero se redondea a centavos. |

## 7. Alcance y limitaciones
- **La app no lee el saldo real de la tarjeta ni hace recargas en línea.** No se encontró una consulta de saldo ni una recarga en línea oficial. El saldo es el que el usuario captura y va actualizando con sus viajes y recargas, y se corrige con "Ajustar saldo". La recarga se hace en las máquinas de las estaciones; la app ayuda a ubicar las más cercanas.
- El cálculo de ruta no cobra los transbordos dentro de la estación; cobra otra vez solo al salir y entrar a otra estación. Si en un mismo pago se usa la Línea 4, se cobra su tarifa ($20.00). No considera horarios ni alimentadoras.
- Los transbordos modelados son los que mencionan las fuentes: China Poblana (L1-L3), Constitución de 1917 - 11 Norte con Diagonal Oriente y Poniente (L1-L2), Alpha (L2-L3 ramal), Terminal Valsequillo (L3-L4) y Atlixco con Emiliano Zapata (L4-L1). Además, el paradero Periplaza (L4) se conecta caminando con la estación Periférico (L2); como son estaciones distintas, ahí se paga de nuevo.
- Las fuentes no coinciden en algunos nombres y la red cambia (por ejemplo, el ramal de la Línea 3 hacia Alpha sustituyó al servicio Valsequillo-Diagonal en septiembre de 2024). 
