# Prison Helper

[English](#english) · [Español](#español)

[![Latest release / Última versión](https://img.shields.io/github/v/release/mateojm04/prison-helper)](https://github.com/mateojm04/prison-helper/releases/latest)

## English

A client-side Fabric mod for Minecraft 26.1.2 or 1.21.11 that reads the scoreboard of the Prison mode on Advancius and works out your rates and rank costs.

It only reads what is already on your screen. It does not automate anything, click, or send commands to the server.

> This is an unofficial project, not affiliated with Advancius. The mod is not on the server's [list of approved mods](https://www.advancius.net/approvedmods/), so check with the staff before using it there.

![The main panel, the best rate panel and the event counter](docs/en/panel.png)

*The pictures were taken in a local world with example values.*

### Features

**Rates and ranks**

- Money, Tokens and Gems per minute and per hour.
- The rank you can reach now, the money needed for a target rank, and the time left, with an alert when you have the money.
- From 1Q of money on, the scoreboard only moves every 100T. Type the server's `/bal` command yourself and the panel uses your exact money. Money per minute and the time left come from your last two `/bal`, at least 30 seconds apart.
- Live data: your rates of the last few seconds, updated as soon as the scoreboard changes.
- A separate panel with the rate of your best minute, and how long the target rank would take at that rate.

**Events**

![The alert that appears when an event starts](docs/en/event.png)

- A counter appears when the chat announces a Mines, Dungeon Slaying, Farm, Forest, Fishing or Archaeology event, and shows its icon and the time left until it ends.
- An alert with sound and text when the event starts and when 2 minutes are left. You choose the sound, the volume and where the text goes, or turn the text off.
- Alerts can play your own mp3, ogg or wav file. In the menu, drag it onto **Events** or, for the rank alert, onto **General**. You can also press **+** and put it in the folder that opens, then click the sound button until it appears. Only the first 15 seconds play.
- You can turn each of the six events on or off.
- If you join during an event, the time is read from the server's boss bar while it is on screen.
- For the next event, type the server's `/evt` command yourself and the panel counts down to it. An alert goes off before it starts, 2 minutes by default. A reminder to type `/evt` appears when you enter Prison and when an event ends.

**Menu**

![The event section of the menu](docs/en/menu.png)

- Everything is in one window, with sections for General, Main panel, Best rate, Events, Summary, Sessions and Appearance.
- You can move and resize every panel directly over the game, and hide the values you do not need.
- You can change the colors of the panels and choose between five extra fonts.
- English and Spanish.

![The appearance section, with colors, fonts and a preview](docs/en/style.png)

**Summary and sessions**

![The summary, with a chart of what was gained each day](docs/en/summary.png)

- A summary with the time played and the ranks, Money, Tokens and Gems gained since you entered Prison, and a chart of what you gained each day. It keeps one total per day for the last 365 days played, in a file of less than 100 KB.
- Measure five minutes, save the result and compare it with another session, for example to see whether a new pickaxe or enchantment pays off.

![Two sessions compared](docs/en/sessions.png)

### Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for your version of Minecraft.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for that version and the Prison Helper `.jar` from [Releases](https://github.com/mateojm04/prison-helper/releases) that ends in it, such as `+1.21.11.jar`, in your `mods` folder.

To update, replace the old `.jar` with the new one. Your settings are kept.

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

![El panel principal, el panel de mejor ritmo y el contador de eventos](docs/es/panel.png)

*Las capturas son de un mundo local con valores de ejemplo.*

### Funciones

**Ritmos y rangos**

- Money, Tokens y Gems por minuto y por hora.
- El rango que puedes alcanzar ahora, el dinero que falta para un rango objetivo y el tiempo restante, con un aviso cuando ya tienes el dinero.
- Desde 1Q de dinero, el scoreboard solo cambia cada 100T. Escribe tú el comando `/bal` del servidor y el panel usa tu dinero exacto. Money por minuto y el tiempo restante salen de tus dos últimos `/bal`, con al menos 30 segundos entre ellos.
- Datos en vivo: tus ritmos de los últimos segundos, que se actualizan en cuanto cambia el scoreboard.
- Un panel aparte con el ritmo de tu mejor minuto y cuánto tardarías en llegar al rango objetivo con ese ritmo.

**Eventos**

![El aviso que aparece cuando empieza un evento](docs/es/event.png)

- Un contador aparece cuando el chat anuncia un evento de Mines, Dungeon Slaying, Farm, Forest, Fishing o Archaeology, y muestra su icono y el tiempo que le queda.
- Un aviso con sonido y texto cuando empieza el evento y cuando quedan 2 minutos. Tú eliges el sonido, el volumen y dónde va el texto, o lo quitas.
- Los avisos pueden usar tu propio archivo mp3, ogg o wav. En el menú, arrástralo a **Eventos** o, para el aviso de rango, a **General**. También puedes pulsar **+**, ponerlo en la carpeta que se abre y pulsar el botón del sonido hasta que salga. Solo suenan los primeros 15 segundos.
- Puedes activar o desactivar cada uno de los seis eventos.
- Si entras con un evento ya empezado, el tiempo se lee de la barra del servidor mientras esté en pantalla.
- Para el próximo evento, escribe tú el comando `/evt` del servidor y el panel muestra la cuenta atrás. Un aviso suena antes de que empiece, por defecto 2 minutos. Un recordatorio para escribir `/evt` aparece al entrar en Prison y cuando termina un evento.

**Menú**

![La sección de eventos del menú](docs/es/menu.png)

- Todo está en una sola ventana, con secciones para General, Panel principal, Mejor ritmo, Eventos, Resumen, Sesiones y Apariencia.
- Puedes mover y cambiar de tamaño cada panel directamente sobre el juego, y ocultar los valores que no necesites.
- Puedes cambiar los colores de los paneles y elegir entre cinco fuentes adicionales.
- Español e inglés.

![La sección de apariencia, con colores, fuentes y vista previa](docs/es/style.png)

**Resumen y sesiones**

![El resumen, con una gráfica de lo ganado cada día](docs/es/summary.png)

- Un resumen con el tiempo jugado y los rangos, Money, Tokens y Gems que has ganado desde que entraste a Prison, y una gráfica con lo que ganas cada día. Guarda un total por día de los últimos 365 días jugados, en un archivo de menos de 100 KB.
- Mide cinco minutos, guarda el resultado y compáralo con otra sesión, por ejemplo para saber si un pico o un encantamiento nuevo rinde más.

![Dos sesiones comparadas](docs/es/sessions.png)

### Instalación

1. Instala [Fabric Loader](https://fabricmc.net/use/) para tu versión de Minecraft.
2. Pon [Fabric API](https://modrinth.com/mod/fabric-api) para esa versión y el `.jar` de Prison Helper que termina en ella, como `+1.21.11.jar`, en tu carpeta `mods`. Los `.jar` están en [Releases](https://github.com/mateojm04/prison-helper/releases).

Para actualizar, cambia el `.jar` anterior por el nuevo. Tus ajustes se conservan.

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

The code is under the [MIT license](LICENSE). The bundled fonts (Poppins, Comic Neue, Share Tech Mono, Fjalla One and VT323) belong to their authors and are under the SIL Open Font License 1.1; see [their license texts](src/main/resources/META-INF/licenses). The mod includes [JLayer](https://central.sonatype.com/artifact/javazoom/jlayer) 1.0.1, unmodified, to read mp3 files, under the [GNU LGPL](src/main/resources/META-INF/licenses/jlayer-LGPL.txt).

El código tiene [licencia MIT](LICENSE). Las fuentes incluidas (Poppins, Comic Neue, Share Tech Mono, Fjalla One y VT323) son de sus autores y tienen la SIL Open Font License 1.1; consulta [sus textos de licencia](src/main/resources/META-INF/licenses). El mod incluye [JLayer](https://central.sonatype.com/artifact/javazoom/jlayer) 1.0.1, sin cambios, para leer los mp3, con licencia [GNU LGPL](src/main/resources/META-INF/licenses/jlayer-LGPL.txt).
