# The adventurer's book

Mod de Minecraft **Java Edition 1.21.11** (Fabric) que añade un **libro de misiones
interactivo**: misiones con objetivos, progreso automático, mejoras permanentes,
guardado en disco y una habilidad especial ("Proyectarse") que dispara un rayo.

- **Loader:** Fabric Loader 0.20.1 · **API:** Fabric API 0.141.7
- **Java:** 21 (el proyecto compila con `release 21`)
- **Build:** Gradle 9.8.2 + Fabric Loom 1.19.7

---

## 1. Cómo ejecutar

```bash
./gradlew runClient     # cliente con el mod
./gradlew runServer     # servidor dedicado
./gradlew build         # genera el .jar en build/libs
./gradlew studio        # abre el editor Swing (en paralelo al juego)
```

En IntelliJ: configuración **Minecraft Client** (la genera Loom) o `./gradlew runClient`.

> **Sin internet:** `./gradlew runClient` funciona igual. La tarea `downloadAssets`
> se omite (ver `build.gradle`) y se usan los assets ya descargados. Además, el
> juego abre el Studio automáticamente, así que tanto desde IntelliJ como desde
> Gradle se abren las dos ventanas.

---

## 2. Controles

| Acción | Tecla | Categoría |
|---|---|---|
| Abrir libro | **K** | The adventurer's book |
| Proyectarse (rayo) | **X** (mantener) | The adventurer's book |

También hay un botón **"Libro"** al lado derecho del inventario del jugador.

---

## 3. Comandos

| Comando | Efecto |
|---|---|
| `/adventurer reset` (alias `/adventurer reiniciar`) | Reinicia todo el progreso a cero, manteniendo las misiones cargadas y activas |
| `/adventurer reload` (alias `/adventurer recargar`) | Vuelve a leer las misiones desde `config/reglas` (o el jar) y reinicia el progreso |

---

## 4. Sistema de misiones

Cada misión es un archivo `.properties` en:

```
src/main/resources/reglas/        (valores por defecto dentro del mod)
run/config/reglas/                (carpeta externa, tiene prioridad si existe)
```

y se registra en `reglas/lista.txt` (un archivo por línea).

### 4.1 Atributos de la misión

| Propiedad | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `id` | texto | sí | Identificador único (sin espacios), ej. `zombie_hunter` |
| `title` | texto | sí | Título que se muestra en el libro |
| `description` | texto | sí | Descripción de la misión |

### 4.2 Atributos de un objetivo

Se pueden definir **varios objetivos por misión** usando el prefijo `objective.N.`,
donde `N` empieza en `1` y se incrementa (1, 2, 3, ...). La misión se completa
cuando **todos** sus objetivos están completos.

| Propiedad | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `objective.N.type` | enum | sí | Tipo de objetivo (ver tabla) |
| `objective.N.target` | texto | sí | Identificador del objetivo (`minecraft:zombie`, `minecraft:iron_ingot`, ...) |
| `objective.N.description` | texto | sí | Texto del objetivo |
| `objective.N.amount` | entero > 0 | sí | Cantidad necesaria |

#### Tipos de objetivo disponibles

| `type` | `target` esperado | Cómo se detecta |
|---|---|---|
| `BREAK_BLOCK` | id de bloque (`minecraft:oak_log`) | Evento de romper bloque |
| `KILL_ENTITY` | id de entidad (`minecraft:zombie`) | Muerte de entidad por el jugador |
| `COLLECT_ITEM` | id de objeto (`minecraft:iron_ingot`) | Escaneo del inventario cada segundo |
| `CRAFT_ITEM` | id de objeto | (definido, pendiente de enganchar) |
| `EXPLORE_BIOME` | id de bioma | (definido, pendiente de enganchar) |
| `JUMP` | `minecraft:player` | Salto detectado en el tick del jugador |
| `TRAVEL_DISTANCE` | `minecraft:overworld` | Distancia recorrida por tick |
| `SHOOT_ENTITY` | id de entidad (`minecraft:skeleton`) | Impacto de flecha del jugador |

> Para añadir un tipo nuevo: agregarlo al enum `ObjectiveType` y registrar su
> detección en `QuestEvents` llamando a `QuestManager.addProgress(...)` o
> `QuestManager.setProgress(...)`.

### 4.3 Recompensas / mejoras

Al completar una misión se desbloquea una **mejora** permanente. Se definen con
propiedades `reward.*` (todas opcionales; si no hay ninguna, la misión no da mejora).

| Propiedad | Tipo | Por defecto | Descripción |
|---|---|---|---|
| `reward.title` | texto | título de la misión | Nombre que aparece en la pestaña **Mejoras** |
| `reward.group` | texto | `id` de la misión | **Grupo de exclusividad**: dos mejoras del mismo grupo no pueden estar activas a la vez (comportamiento *radio button*) |
| `reward.health` | decimal | 0 | **Corazones** extra de vida máxima (se aplica x2 como salud) |
| `reward.damage` | decimal | 0 | Daño extra **cuerpo a cuerpo** |
| `reward.arrow_damage` | decimal | 0 | Daño extra **con flechas** |
| `reward.jump` | decimal | 0 | Multiplicador de salto (`2` = Salto x2, `6` = Salto x6) |
| `reward.speed` | decimal | 0 | Velocidad extra como fracción (`0.2` = +20 %) |

El subtítulo de cada mejora se genera solo, por ejemplo:
`salud +2  daño +2` o `daño flecha +3` o `salto x6`.

### 4.4 Ejemplo completo

`reglas/Objetivo1.properties`

```properties
id=zombie_hunter
title=Matar a 3 Zombies
description=El pueblo necesita que limpies la zona de zombis.

objective.1.type=KILL_ENTITY
objective.1.target=minecraft:zombie
objective.1.description=Derrota 3 zombis.
objective.1.amount=3

reward.title=Cazador de zombis
reward.group=combate
reward.health=2
reward.damage=2
```

### 4.5 Cómo añadir una misión nueva

1. Crear `reglas/Objetivo7.properties` con el formato anterior.
2. Agregarlo a `reglas/lista.txt` (una línea con el nombre del archivo).
3. Listo: no hay que tocar Java. El `QuestRuleController` lo lee al iniciar
   (o al ejecutar `/adventurer reload`).

### 4.6 Varios objetivos en una misma misión

```properties
id=explorador_total
title=Explorador total
description=Explora y recolecta.

objective.1.type=TRAVEL_DISTANCE
objective.1.target=minecraft:overworld
objective.1.description=Camina 5,000 bloques.
objective.1.amount=5000

objective.2.type=COLLECT_ITEM
objective.2.target=minecraft:diamond
objective.2.description=Consigue 5 diamantes.
objective.2.amount=5

reward.title=Explorador legendario
reward.group=movimiento
reward.speed=0.3
```

### 4.7 Grupos de mejoras (radio button)

Si dos mejoras comparten `reward.group`, solo puede estar activa una. Al activar
una, la otra se desactiva automáticamente. Ejemplo del proyecto: `jumper`
(Salto x2) y `diamond_collector` (Salto x6) usan el grupo `salto`.

---

## 5. Persistencia

| Archivo | Contenido |
|---|---|
| `run/config/questbook-progress.txt` | Progreso de misiones, objetivos y mejoras activas |
| `run/config/questbook-client.txt` | Volumen de la música (0-100, base 50) |
| `run/config/questbook-report.txt` | Reporte legible generado por un **hilo en segundo plano** cada 60 s |
| `run/config/reglas/` | Misiones editables desde el Studio (tiene prioridad sobre el jar) |

Formato de `questbook-progress.txt`:

```
quest|<id>|<activa>|<completada>
objective|<id>|<índice>|<cantidad>
upgrade|<grupo>|<id>
```

---

## 6. Conceptos de Java usados

| Concepto | Dónde |
|---|---|
| **Collections Framework** | `HashMap`, `LinkedHashMap`, `ArrayList`, `ConcurrentLinkedQueue`, `Map`, `Set` en `QuestManager`, `QuestEvents`, `UpgradeApplier`, `CyclopsRay` |
| **Swing/AWT** | `StudioApp` y `QuestStore` (editor de misiones con `JFrame`, `JTable`, `JList`, `JComboBox`) |
| **Java I/O** | `Files`, `Path`, `BufferedReader`, `InputStreamReader`, `Properties` en `QuestStorage`, `QuestRuleController`, `ClientSettings`, `QuestStore` |
| **Threads** | `ExecutorService` (`QuestBook-IO`) para guardar sin bloquear; `ScheduledExecutorService` (`QuestBook-Report`); hilos daemon del servidor de sockets |
| **Sockets** | `QuestSocketServer` (`ServerSocket`, puerto 25566) y el cliente TCP del Studio (`Socket`) |

---

## 7. Clases principales

| Clase | Rol |
|---|---|
| `QuestBook` | Punto de entrada del mod (`ModInitializer`) |
| `QuestManager` | Registro de misiones, progreso y mejoras |
| `Quest` | Modelo de una misión (id, título, descripción, objetivos, mejora) |
| `QuestObjective` | Objetivo de una misión (tipo, objetivo, cantidad) |
| `QuestProgress` | Estado de una misión (activa / completada) |
| `Upgrade` | Mejora desbloqueable y sus efectos |
| `QuestRuleController` | Lector de los `.properties` (carpeta externa o jar) |
| `QuestStorage` | Guardado/carga en `.txt` y reporte en segundo plano |
| `QuestSocketServer` | Servidor TCP para el Studio (LIST, UPGRADES, RESET, SUBSCRIBE) |
| `QuestEvents` | Conexión con los eventos de Minecraft |
| `CyclopsRay` / `LaserBeam` | Habilidad "Proyectarse" y su daño/quemado |
| `UpgradeApplier` | Aplica los atributos de las mejoras al jugador |
| `AdventurerCommand` | Comandos `/adventurer reset` y `/adventurer reload` |
| `QuestBookScreen` | Interfaz del libro (pestañas Objetivos / Mejoras) |
| `LaserBeamRenderer` | Dibuja el rayo como geometría real |
| `LaserClient` / `LaserMusic` / `QuestToast` / `ClientSettings` | Estado del rayo, música, notificaciones y ajustes |
| `StudioApp` / `QuestStore` | Editor Swing y lectura/escritura de misiones |

Diagrama UML completo (sin la habilidad 'Proyectarse', que es extra):
[`docs/uml-modelo-clases.png`](docs/uml-modelo-clases.png) - fuente editable en [`docs/uml.puml`](docs/uml.puml).

---

## 8. Adventurer's Book Studio (Swing + Sockets)

### 8.1 Qué es

Aplicación de escritorio (Swing) que sirve para dos cosas:

1. **Editar las misiones** del mod (crear, modificar y borrar `.properties`).
2. **Ver el progreso del juego en vivo** conectándose por red al mod.

Se ejecuta **en un proceso aparte**, al mismo tiempo que Minecraft.

### 8.2 Cómo se abre

El Studio se abre **desde el propio juego**: al arrancar el cliente en entorno de
desarrollo, `QuestBookClient` lanza `build/libs/studio.jar`. Así funciona igual si
lanzas el juego con `./gradlew runClient` o con el botón ▶ de IntelliJ.

| Forma | Cómo | Cuándo |
|---|---|---|
| Automática | El juego lanza `build/libs/studio.jar` | Siempre que arranca el cliente (entorno de desarrollo) |
| Manual | `./gradlew studio` | Para abrirlo sin el juego |

- Requisito: que exista `build/libs/studio.jar`. Se genera con `./gradlew build`,
  `./gradlew studioJar` o `./gradlew runClient` (tarea `studioJar`).
- Solo se abre una instancia: el pid queda en `run/studio.pid` y el juego comprueba
  que ese proceso siga vivo antes de lanzar otra.
- El log del Studio está en `build/studio.log`.
- Para desactivarlo: arranca el juego con `-Dquestbook.studio.skip=1`.

### 8.3 Dónde guarda las misiones

```
run/config/reglas/*.properties
run/config/reglas/lista.txt
```

- La primera vez que abre, **copia las misiones por defecto** desde
  `src/main/resources/reglas/`.
- El mod lee **primero** `run/config/reglas/`; si esa carpeta no existe, usa las
  misiones empaquetadas en el jar.
- Los cambios **no se aplican solos**: hay que ejecutar en el juego

```
/adventurer reload
```

- `Guardar` escribe el `.properties` y regenera `lista.txt`;
  `Eliminar` borra el archivo y actualiza el índice.

### 8.4 La interfaz

| Zona | Para qué sirve |
|---|---|
| **Misiones** (izquierda) | Lista con el **título** de cada misión. Al seleccionar una se carga en el formulario |
| **Id / Título / Descripción** | Datos generales de la misión |
| **Objetivos** (tabla) | Una fila por objetivo: `Tipo` (desplegable), `Target`, `Descripción`, `Cantidad`. Botones `+ objetivo` / `- objetivo` |
| **Recompensa / mejora** | Título, grupo, salud, daño, daño de flecha, salto y velocidad |
| **Botones** | `Nueva`, `Eliminar`, `Guardar`, `Recargar` |
| **Juego en vivo (LAN)** | Host, Puerto, `Conectar`, `Actualizar` y un log de lo que manda el juego |

### 8.5 Cómo se conecta al juego (sockets)

```
Studio (Swing)  ──TCP──>  QuestSocketServer (mod)  ──>  QuestManager
     │                         puerto 25566                  │
     └──── SUBSCRIBE ──────────────┘                          │
           ^                                                  │
           └──── ACHIEVEMENT|misión|mejora ───────────────────┘
```

1. Cuando **carga un mundo**, el mod abre un `ServerSocket` en `0.0.0.0:25566`
   en un hilo daemon (`ServerLifecycleEvents.SERVER_STARTED`).
2. El Studio crea un `Socket` contra `host:puerto`, envía `SUBSCRIBE` y deja un
   hilo leyendo la respuesta.
3. El protocolo es **texto UTF-8, una línea por mensaje, campos separados por `|`**.
4. Al cerrar el mundo, el servidor se detiene y los clientes se desconectan.

#### Comandos del protocolo

| Comando | Respuesta |
|---|---|
| `LIST` | Una línea por misión: `QUEST\|id\|título\|activa\|completada\|progreso`, y al final `END` |
| `UPGRADES` | Una línea por mejora: `UPGRADE\|id\|título\|activa`, y al final `END` |
| `RESET` | `OK\|reset` (reinicia el progreso) |
| `RELOAD` | `OK\|reloaded\|N` (el juego relee `config/reglas` y el libro **K** se actualiza) |
| `SUBSCRIBE` | `OK\|subscribed` y después empuja `ACHIEVEMENT\|misión\|mejora` en tiempo real |

### 8.6 Conectar la app con el juego (paso a paso)

> El Studio **no** habla con el juego por archivos: se conecta por **TCP al puerto 25566**.
> Ese puerto solo existe **mientras hay un mundo cargado**.

1. **Abre el juego y entra a un mundo** (no sirve desde el menú principal).
2. Abre el Studio (`./gradlew studio` o se abre solo con `./gradlew runClient`).
3. En el panel **Juego en vivo (LAN)**:
   - **Host**: `127.0.0.1` si es tu misma PC.
   - **Puerto**: `25566`.
4. Pulsa **Conectar**.
   - Si funciona, en el log aparece `Conectado a 127.0.0.1:25566`.
   - Si no, revisa la sección 8.8.
5. Pulsa **Actualizar** y verás una línea por misión con su progreso.

**Ojo con los dos tipos de "actualizar":**

| Botón | Qué hace | ¿Cambia el libro (K)? |
|---|---|---|
| `Actualizar` | Pide `LIST`: solo **lee** el progreso y lo muestra en el log | **No** |
| `Recargar en el juego` | Envía `RELOAD`: el juego relee `config/reglas` y reemplaza las misiones en memoria | **Sí**, al instante |
| `Guardar` | Escribe el `.properties` y, si estás conectado, manda `RELOAD` automáticamente | **Sí** |

**Crear o editar una misión**
1. En el Studio: `Nueva` (o selecciona una existente).
2. Rellena id, título, objetivos y recompensa.
3. `Guardar` → se escribe en `run/config/reglas/` y se envía `RELOAD` al juego.
4. Abre el libro con **K**: la misión ya está ahí (si no, pulsa `Recargar en el juego`).

**Ver logros en vivo**
1. Conectado al juego (paso 4).
2. Al completar una misión, el mod empuja `ACHIEVEMENT|misión|mejora` y en el Studio
   aparece `*** LOGRO: ...` automáticamente.

### 8.7 Uso en LAN

- El servidor escucha en **todas las interfaces**, así que otro PC de la misma red
  puede abrir su propio Studio y poner **la IP del host** (por ejemplo
  `192.168.1.50`) en el campo Host, puerto `25566`.
- El que corre el juego debe tener el mundo cargado y el puerto libre.
- En Windows, la primera vez el firewall pregunta: hay que **permitir Java en redes
  privadas**.

### 8.8 Problemas comunes

| Síntoma | Causa / solución |
|---|---|
| "No se pudo conectar" | El mundo no está cargado, el firewall bloquea el 25566 o el puerto está ocupado |
| Las misiones nuevas no aparecen | Guardaste en otra carpeta, o falta `/adventurer reload` |
| Cambié `src/main/resources/reglas` y no se ve | Existe `run/config/reglas`, que tiene prioridad; edita esa o bórrala |
| Se abre dos veces el Studio | Cierra el anterior o borra `run/studio.pid` |
| El juego no arranca sin internet | Ya está resuelto: `downloadAssets` se omite y se usan los assets en caché |

### 8.9 Limitación conocida

Los logros se notifican **a las apps conectadas** (Studio), no dentro del juego a
otros jugadores. Para que un jugador vea el logro de otro en pantalla harían falta
paquetes personalizados del mod (cada cliente con el mod instalado).

---

## 9. Licencia

CC0-1.0 (plantilla base de Fabric).
