QuestBook – Manual de creación de misiones
1. ¿Cómo funciona el sistema de reglas?
QuestBook utiliza archivos .properties para definir las misiones del mod.
Cada archivo representa una misión y contiene su información, objetivo y cantidad requerida.
El QuestRuleController lee los archivos registrados en lista.txt, interpreta sus propiedades y crea automáticamente las misiones dentro del QuestManager.
Importante: Para agregar una misión nueva no es necesario modificar las clases Java. Solamente se debe crear un archivo siguiendo este formato y registrarlo en lista.txt.

2. Estructura de archivos
Las misiones deben estar dentro de:
src/main/resources/reglas/
Ejemplo:
reglas/
├── lista.txt
├── Objetivo1.properties
├── Objetivo2.properties
└── Objetivo3.properties
Cada archivo debe tener un nombre diferente.
El archivo lista.txt contiene los nombres de los archivos que el controlador debe cargar:
Objetivo1.properties
Objetivo2.properties
Objetivo3.properties
Cuando se agregue una misión, también se debe agregar su nombre a lista.txt.

3. Formato obligatorio de una misión
Todos los archivos .properties deben seguir esta estructura:
id=identificador_unico
title=Nombre de la mision
description=Descripcion general de la mision

objective.type=TIPO_DE_OBJETIVO
objective.target=IDENTIFICADOR_DEL_OBJETIVO
objective.description=Instruccion para el jugador
objective.amount=CANTIDAD_REQUERIDA

reward.type=none
Descripción de las variables
Variable
Función
id
Identificador único de la misión. No debe repetirse.
title
Nombre que tendrá la misión.
description
Explicación general de la misión.
objective.type
Tipo de acción que debe realizar el jugador.
objective.target
ID del bloque, entidad u objetivo correspondiente.
objective.description
Instrucción que verá el jugador.
objective.amount
Cantidad de veces que debe realizar la acción.
reward.type
Tipo de recompensa. Actualmente se utiliza none.


4. Tipos de objetivos
BREAK_BLOCK – Romper bloques
Detecta cuando el jugador rompe un bloque específico.
Permite establecer cantidades.
En objective.target se debe colocar el ID del bloque.
El ID debe corresponder al registro de Minecraft.
Ejemplo:
objective.type=BREAK_BLOCK
objective.target=minecraft:oak_log
objective.description=Tala 5 troncos de roble.
objective.amount=5
Otros ejemplos de identificadores:
minecraft:stone
minecraft:diamond_ore
minecraft:oak_log
minecraft:iron_ore
KILL_ENTITY – Eliminar entidades
Detecta cuando el jugador elimina una entidad específica.
Permite establecer cantidades.
En objective.target se debe colocar el ID de la entidad, no el ID de un bloque.
Ejemplo:
objective.type=KILL_ENTITY
objective.target=minecraft:zombie
objective.description=Derrota 10 zombis.
objective.amount=10
Otros ejemplos:
minecraft:skeleton
minecraft:creeper
minecraft:spider
minecraft:enderman
JUMP – Saltar
Representa un objetivo basado en la cantidad de saltos realizados por el jugador.
Permite establecer cantidades.
No requiere un bloque ni una entidad como objetivo.
Se utilizará el identificador minecraft:player como valor de referencia.
Ejemplo previsto:
objective.type=JUMP
objective.target=minecraft:player
objective.description=Realiza 100 saltos.
objective.amount=100
Estado: pendiente de integración del evento de salto en Minecraft. El tipo está contemplado en el diseño, pero todavía no debe considerarse funcional hasta que se implemente y pruebe.
Otros tipos contemplados
El enum ObjectiveType también contempla:
COLLECT_ITEM: recolectar objetos.
CRAFT_ITEM: fabricar objetos.
EXPLORE_BIOME: explorar biomas.
Estos tipos todavía requieren implementar sus respectivos eventos y lógica de progreso.

5. Ejemplos completos
Ejemplo 1: Minería básica
Archivo: Mineria.properties
id=mineria_basica
title=Primeros minerales
description=Comienza a explorar las profundidades.

objective.type=BREAK_BLOCK
objective.target=minecraft:iron_ore
objective.description=Extrae 10 minerales de hierro.
objective.amount=10

reward.type=none
Ejemplo 2: Cazador de criaturas
Archivo: Cazador.properties
id=cazador
title=Cazador de criaturas
description=Demuestra tu habilidad en combate.

objective.type=KILL_ENTITY
objective.target=minecraft:skeleton
objective.description=Derrota 5 esqueletos.
objective.amount=5

reward.type=none
Ejemplo 3: Desafío de saltos
Archivo: Saltarin.properties
id=saltarin
title=El saltarin
description=Demuestra tu habilidad para saltar.

objective.type=JUMP
objective.target=minecraft:player
objective.description=Realiza 100 saltos.
objective.amount=100

reward.type=none

6. Reglas para crear misiones
Cada misión debe tener su propio archivo .properties.
Cada archivo debe tener un nombre único.
El identificador id no puede repetirse.
Todos los campos obligatorios deben estar presentes.
Los tipos de objetivo deben escribirse correctamente y en mayúsculas.
Las cantidades deben ser números enteros positivos.
Los identificadores de bloques y entidades deben incluir su namespace, por ejemplo minecraft:zombie.
Cada archivo debe agregarse a lista.txt.
Por el momento, cada misión admite un solo objetivo.
No se deben modificar QuestManager.java ni QuestRuleController.java para agregar misiones normales.
7. Sistema de recompensas
Actualmente, el formato contempla:
reward.type=none
El sistema de recompensas todavía no está implementado.
En futuras versiones se podrán agregar recompensas como:
Entrega de objetos.
Efectos de pociones.
Mejoras especiales.
Elecciones entre recompensas excluyentes.
No se deben agregar comandos ejecutables ni asumir que una recompensa funcionará hasta que exista su implementación en Java.

8. Recomendaciones para trabajar en equipo
Cada integrante debe crear sus propias misiones en archivos separados.
Antes de agregar archivos a lista.txt, revisar que no estén registrados previamente.
No reutilizar identificadores de misiones.
No modificar las clases principales del sistema sin coordinarlo con el otro integrante.
Probar las misiones dentro de Minecraft antes de integrarlas a la rama principal.
Utilizar commits con mensajes descriptivos.
Objetivo del sistema: permitir que las misiones de QuestBook se agreguen y administren mediante archivos de configuración, evitando modificar el código Java cada vez que se crea un nuevo objetivo.

