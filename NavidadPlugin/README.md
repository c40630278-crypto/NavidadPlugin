# NavidadPlugin 🎄 (Paper 26.x + Geyser/Floodgate)

Plugin navideño completo para servidores Paper (incluye TaroHosting). Funciona igual para jugadores
de Java y de Bedrock: solo usa bloques, partículas, sonidos y menús de cofre de vanilla (sin resource pack).

## Qué hace
- **Árboles adornados automáticamente**: bolas de colores, luces, nieve en las hojas, **estrella** en la punta de los abetos y **regalos** (cajas de shulker con botín) junto al tronco.
  - Decora los chunks que ya existen al cargarse (una sola vez por chunk), los chunks nuevos y los árboles que crecen de un sapling.
  - Respeta tus construcciones (no toca hojas puestas por jugadores).
  - Trabaja con un presupuesto de ms por tick: sin lag.
  - Todo se puede **quitar** con `/navidad quitar` (se guarda el bloque original).
- **Nieve ambiental** (partículas) por jugador, más ligera para Bedrock.
- **Regalo diario** `/navidad regalo` (con bonus el 24 y 25 de diciembre).
- **Calendario de adviento** `/navidad calendario` (menú de 24 días, premios especiales el 24 y 25).
- **Gorro de Papá Noel** `/navidad gorro`.
- **Villancicos** con campanas `/navidad musica` (solo los oye quien los activa).
- **Barra de cuenta regresiva** hasta Navidad / Año Nuevo, título de bienvenida y fuegos artificiales en Nochebuena y Navidad.
- Todo configurable en `plugins/Navidad/config.yml` (textos en español, probabilidades, premios, temporada).

## Comandos
| Comando | Permiso | Descripción |
|---|---|---|
| `/navidad regalo` | navidad.use | Regalo del día |
| `/navidad calendario` | navidad.use | Calendario de adviento |
| `/navidad gorro` | navidad.use | Gorro de Papá Noel |
| `/navidad musica` | navidad.use | Villancicos on/off |
| `/navidad nieve` | navidad.use | Nieve on/off |
| `/navidad cuenta` | navidad.use | Días para Navidad |
| `/navidad decorar [radio]` | navidad.admin | Decora árboles cerca de ti |
| `/navidad quitar [radio\|todo]` | navidad.admin | Restaura los bloques originales |
| `/navidad recargar` | navidad.admin | Recarga config.yml |

Alias: `/xmas`, `/navidades`.

## Cómo obtener el .jar (elige UNA opción)

Necesita **Java 25** (es el que usa Paper 26.x).

### Opción A: GitHub (sin instalar nada)
1. Crea un repositorio en GitHub y sube TODO el contenido de esta carpeta (incluida `.github`).
2. Entra en la pestaña **Actions** → "Compilar plugin" → espera ~1 minuto.
3. Abre la ejecución y descarga el artefacto **NavidadPlugin** (contiene `NavidadPlugin.jar`).

### Opción B: en tu PC
1. Instala JDK 25 y Maven 3.9+.
2. En esta carpeta ejecuta: `mvn package`
3. El jar queda en `target/NavidadPlugin.jar`.

### Opción C: IntelliJ IDEA
Abre la carpeta como proyecto Maven → Maven → Lifecycle → `package`.

## Instalación en TaroHosting
1. Sube `NavidadPlugin.jar` a la carpeta `plugins/` (por el administrador de archivos o FTP).
2. Reinicia el servidor.
3. Edita `plugins/Navidad/config.yml` si quieres y usa `/navidad recargar`.

## Notas
- Requiere **Paper** (o fork: Purpur, Pufferfish…). No funciona en Spigot puro (usa Adventure/MiniMessage).
- Si la compilación falla porque no encuentra `paper-api`, en `pom.xml` cambia la versión por una fija, p. ej. `26.1.2.build.74-stable`.
- Temporada: por defecto 1 dic – 6 ene (`season` en config). Para probar fuera de fecha pon `season.always: true`; para probar el calendario pon `advent.test-day: N`.
- Para terminar la temporada: `/navidad quitar todo`. Las cajas de regalo restauradas se eliminan junto con su contenido.
- Si ejecutas `quitar todo` dentro de temporada, los chunks se volverán a decorar al cargarse.
