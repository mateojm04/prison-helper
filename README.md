# Prison Helper

[English](#english) · [Español](#español)

![Prison Helper panel / Panel de Prison Helper](docs/panel.png)

## English

A client-side Fabric mod for Minecraft 26.1.2 or 1.21.11 that reads the scoreboard of the Prison mode on Advancius and works out your rates and rank costs.

It only reads what is already on your screen. It does not automate anything, click, or send commands to the server.

> This is an unofficial project, not affiliated with Advancius. The mod is not on the server's [list of approved mods](https://www.advancius.net/approvedmods/), so check with the staff before using it there.

### Features

- Money, Tokens and Gems per minute and per hour.
- The rank you can reach now, the money needed for a target rank, and the time left.
- Live data: your rates of the last few seconds, updated as soon as the scoreboard changes.
- A separate panel with the best rate you have kept up for five minutes, and how long the target rank would take at that rate.
- Panels you can move, resize and recolor, with values you can hide and five extra fonts.
- An event counter: a panel that appears when the chat announces a Mines, Dungeon Slaying, Farm, Forest, Fishing or Archaeology event, with an alert when it starts and when 2 minutes are left. You can turn each event off. You choose the sound, the volume and where the text goes.
- The next event: type the server's `/evt` command yourself, and the panel counts down to the next event or shows the time left of the current one.
- A summary: the time played, ranks, Money, Tokens and Gems gained since you entered Prison, and a chart of what you gained each day. It keeps one total per day for the last 365 days played, in a file of less than 100 KB.
- A session comparison: measure five minutes, save the result and compare it with another session.
- English and Spanish.

### Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for your version of Minecraft.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for that version and the Prison Helper `.jar` from [Releases](https://github.com/mateojm04/prison-helper/releases) that ends in it, such as `+1.21.11.jar`, in your `mods` folder.

### Use

Press **K** to open the menu. The list on the left has a section for each part of the mod. In **Move panels**, drag a panel to move it, and use the mouse wheel over it to resize it. Press **J** to hide the current event, or to show it again.

| Command | What it does |
| --- | --- |
| `/prisonhelper` | Opens the menu |
| `/prisonhelper target <rank>` | Sets the target rank |
| `/prisonhelper target clear` | Removes the target rank |
| `/prisonhelper live` | Turns the live data on or off |
| `/prisonhelper events` | Opens the event settings |
| `/prisonhelper reset` | Restarts the rates |
| `/prisonhelper summary` | Opens the summary and the history by day |
| `/prisonhelper sessions` | Opens the session comparison |
| `/prisonhelper debug` | Copies the scoreboard text and the values read from it, for bug reports |

### Build

You need JDK 25.

```sh
./gradlew build
```

There is one `.jar` per Minecraft version, in `versions/<version>/build/libs/`. `./gradlew :1.21.11:runClientGameTest` runs the in-game tests of a version.

The code in `src/` is written for Minecraft 26.1.2. [Stonecutter](https://stonecutter.kikugie.dev/) adapts it to the other versions with the renames in `stonecutter.gradle` and the `//? if` comments. To add a version, list it in `settings.gradle` and give it a `versions/<version>/gradle.properties`.

## Español

Mod de cliente para Fabric y Minecraft 26.1.2 o 1.21.11 que lee el scoreboard del modo Prison de Advancius y calcula tus ritmos y los costes de rango.

Solo lee lo que ya aparece en tu pantalla. No automatiza nada, no hace clics y no envía comandos al servidor.

> Es un proyecto no oficial, sin relación con Advancius. El mod no figura en la [lista de mods aprobados](https://www.advancius.net/approvedmods/) del servidor, así que consulta con el staff antes de usarlo allí.

### Funciones

- Money, Tokens y Gems por minuto y por hora.
- El rango que puedes alcanzar ahora, el dinero que falta para un rango objetivo y el tiempo restante.
- Datos en vivo: tus ritmos de los últimos segundos, que se actualizan en cuanto cambia el scoreboard.
- Un panel aparte con el mejor ritmo que has mantenido durante cinco minutos y cuánto tardarías en llegar al rango objetivo con ese ritmo.
- Paneles que puedes mover, cambiar de tamaño y de color, con valores que puedes ocultar y cinco fuentes adicionales.
- Un contador de eventos: un panel que aparece cuando el chat anuncia un evento de Mines, Dungeon Slaying, Farm, Forest, Fishing o Archaeology, con un aviso cuando empieza y cuando quedan 2 minutos. Puedes desactivar cada evento. Tú eliges el sonido, el volumen y dónde va el texto.
- El próximo evento: escribe tú el comando `/evt` del servidor, y el panel muestra la cuenta atrás hasta el próximo evento o el tiempo que le queda al actual.
- Un resumen: el tiempo jugado y los rangos, Money, Tokens y Gems que has ganado desde que entraste a Prison, y una gráfica con lo que ganas cada día. Guarda un total por día de los últimos 365 días jugados, en un archivo de menos de 100 KB.
- Un comparador de sesiones: mide cinco minutos, guarda el resultado y compáralo con otra sesión.
- Español e inglés.

### Instalación

1. Instala [Fabric Loader](https://fabricmc.net/use/) para tu versión de Minecraft.
2. Pon [Fabric API](https://modrinth.com/mod/fabric-api) para esa versión y el `.jar` de Prison Helper que termina en ella, como `+1.21.11.jar`, en tu carpeta `mods`. Los `.jar` están en [Releases](https://github.com/mateojm04/prison-helper/releases).

### Uso

Pulsa **K** para abrir el menú. La lista de la izquierda tiene una sección para cada parte del mod. En **Mover paneles**, arrastra un panel para moverlo y gira la rueda del ratón sobre él para cambiar su tamaño. Pulsa **J** para ocultar el evento actual o volver a mostrarlo.

| Comando | Qué hace |
| --- | --- |
| `/prisonhelper` | Abre el menú |
| `/prisonhelper target <rango>` | Fija el rango objetivo |
| `/prisonhelper target clear` | Quita el rango objetivo |
| `/prisonhelper live` | Activa o desactiva los datos en vivo |
| `/prisonhelper events` | Abre los ajustes de eventos |
| `/prisonhelper reset` | Reinicia los ritmos |
| `/prisonhelper summary` | Abre el resumen y el historial por días |
| `/prisonhelper sessions` | Abre el comparador de sesiones |
| `/prisonhelper debug` | Copia el texto del scoreboard y los valores leídos, para informar de errores |

### Compilar

Necesitas el JDK 25.

```sh
./gradlew build
```

Hay un `.jar` por versión de Minecraft, en `versions/<versión>/build/libs/`. `./gradlew :1.21.11:runClientGameTest` ejecuta las pruebas dentro del juego de una versión.

El código de `src/` está escrito para Minecraft 26.1.2. [Stonecutter](https://stonecutter.kikugie.dev/) lo adapta a las demás versiones con los cambios de nombre de `stonecutter.gradle` y los comentarios `//? if`. Para añadir una versión, ponla en `settings.gradle` y crea su `versions/<versión>/gradle.properties`.

## License / Licencia

The code is under the [MIT license](LICENSE). The bundled fonts (Poppins, Comic Neue, Share Tech Mono, Fjalla One and VT323) belong to their authors and are under the SIL Open Font License 1.1; see [their license texts](src/main/resources/META-INF/licenses).

El código tiene [licencia MIT](LICENSE). Las fuentes incluidas (Poppins, Comic Neue, Share Tech Mono, Fjalla One y VT323) son de sus autores y tienen la SIL Open Font License 1.1; consulta [sus textos de licencia](src/main/resources/META-INF/licenses).
