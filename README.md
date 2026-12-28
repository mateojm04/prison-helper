# Prison Helper

[English](#english) · [Español](#español)

![Prison Helper panel / Panel de Prison Helper](docs/panel.png)

## English

A client-side Fabric mod for Minecraft 26.1.2 that reads the scoreboard of the Prison mode on Advancius and works out your rates and rank costs.

It only reads what is already on your screen. It does not automate anything, click, or send commands to the server.

> This is an unofficial project, not affiliated with Advancius. The mod is not on the server's [list of approved mods](https://www.advancius.net/approvedmods/), so check with the staff before using it there.

### Features

- Money, Tokens and Gems per minute and per hour.
- The rank you can reach now, the money needed for a target rank, and the time left.
- Live data: what you have earned since you turned it on, going up as soon as the scoreboard changes.
- A separate panel with the best rate you have kept up for five minutes, and how long the target rank would take at that rate.
- Panels you can move, resize and recolor, with values you can hide and five extra fonts.
- A session comparison: measure five minutes, save the result and compare it with another session.
- English and Spanish.

### Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.1.2.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for 26.1.2 and the Prison Helper `.jar` from [Releases](https://github.com/mateojm04/prison-helper/releases) in your `mods` folder.

### Use

Press **K** to open the settings. Drag a panel to move it, and use the mouse wheel over it to resize it.

| Command | What it does |
| --- | --- |
| `/prisonhelper` | Opens the settings |
| `/prisonhelper target <rank>` | Sets the target rank |
| `/prisonhelper target clear` | Removes the target rank |
| `/prisonhelper live` | Turns the live data on or off |
| `/prisonhelper reset` | Restarts the rates |
| `/prisonhelper sessions` | Opens the session comparison |
| `/prisonhelper debug` | Copies the scoreboard text and the values read from it, for bug reports |

### Build

You need JDK 25.

```sh
./gradlew build
```

The mod is written to `build/libs/`. `./gradlew runClientGameTest` runs the in-game tests.

## Español

Mod de cliente para Fabric y Minecraft 26.1.2 que lee el scoreboard del modo Prison de Advancius y calcula tus ritmos y los costes de rango.

Solo lee lo que ya aparece en tu pantalla. No automatiza nada, no hace clics y no envía comandos al servidor.

> Es un proyecto no oficial, sin relación con Advancius. El mod no figura en la [lista de mods aprobados](https://www.advancius.net/approvedmods/) del servidor, así que consulta con el staff antes de usarlo allí.

### Funciones

- Money, Tokens y Gems por minuto y por hora.
- El rango que puedes alcanzar ahora, el dinero que falta para un rango objetivo y el tiempo restante.
- Datos en vivo: lo que has ganado desde que los activas, que sube en cuanto cambia el scoreboard.
- Un panel aparte con el mejor ritmo que has mantenido durante cinco minutos y cuánto tardarías en llegar al rango objetivo con ese ritmo.
- Paneles que puedes mover, cambiar de tamaño y de color, con valores que puedes ocultar y cinco fuentes adicionales.
- Un comparador de sesiones: mide cinco minutos, guarda el resultado y compáralo con otra sesión.
- Español e inglés.

### Instalación

1. Instala [Fabric Loader](https://fabricmc.net/use/) para Minecraft 26.1.2.
2. Pon [Fabric API](https://modrinth.com/mod/fabric-api) para 26.1.2 y el `.jar` de Prison Helper, que está en [Releases](https://github.com/mateojm04/prison-helper/releases), en tu carpeta `mods`.

### Uso

Pulsa **K** para abrir los ajustes. Arrastra un panel para moverlo y gira la rueda del ratón sobre él para cambiar su tamaño.

| Comando | Qué hace |
| --- | --- |
| `/prisonhelper` | Abre los ajustes |
| `/prisonhelper target <rango>` | Fija el rango objetivo |
| `/prisonhelper target clear` | Quita el rango objetivo |
| `/prisonhelper live` | Activa o desactiva los datos en vivo |
| `/prisonhelper reset` | Reinicia los ritmos |
| `/prisonhelper sessions` | Abre el comparador de sesiones |
| `/prisonhelper debug` | Copia el texto del scoreboard y los valores leídos, para informar de errores |

### Compilar

Necesitas el JDK 25.

```sh
./gradlew build
```

El mod queda en `build/libs/`. `./gradlew runClientGameTest` ejecuta las pruebas dentro del juego.

## License / Licencia

The code is under the [MIT license](LICENSE). The bundled fonts (Poppins, Comic Neue, Share Tech Mono, Fjalla One and VT323) belong to their authors and are under the SIL Open Font License 1.1; see [their license texts](src/main/resources/META-INF/licenses).

El código tiene [licencia MIT](LICENSE). Las fuentes incluidas (Poppins, Comic Neue, Share Tech Mono, Fjalla One y VT323) son de sus autores y tienen la SIL Open Font License 1.1; consulta [sus textos de licencia](src/main/resources/META-INF/licenses).
