# HudForge

Mod cliente para **Minecraft 1.21.4 (Fabric)** con HUD totalmente personalizable y optimizado. Funciona en PC y en Android con Zalith Launcher.

## Qué personaliza
| Elemento | Diseños (originales + 10 nuevos) | Movible/escalable |
|---|---|---|
| Hotbar | 6 + 10 | Sí |
| Inventario | 6 + 10 | No (solo diseño) |
| Barra rápida (bajo el inventario) | 6 + 10 | No (solo diseño) |
| Mira | 8 + 10 | Sí |
| Efectos (reemplaza el vanilla, con tiempo) | 5 + 10 | Sí |
| Vida/hambre/armadura | Vanilla + 10 | Sí |
| Escudo (verde = listo, rojo = stuneado) | 2 | Sí |

Los 10 diseños nuevos de hotbar/inventario/barra rápida/efectos son los "looks" compartidos de `Look.java`:
Burbujas, Hielo, Madera, Pergamino, Piedra, Degradado, Pixel retro, Doble borde, Sombra, Arcoíris.

Escudo: icono vanilla del escudo que se pone **verde** cuando puedes cubrirte y **rojo** cuando te lo stunean/rompen (hacha). Colores y posición editables; en la misma ventana eliges uno de 5 sonidos para el stun, con volumen y tono.

Extras: mira dinámica (recarga de ataque), parpadeo de efectos por acabar, efectos dañinos en rojo, números en slots vacíos, mano secundaria.

## Menú
- Abre con **Shift derecho** (Controles -> HudForge) o `/hudforge`.
- Es **un solo panel grande, plano y sin bordes**. A la izquierda están los apartados (General, Interfaz, Audio, Apariencia) y a la derecha las opciones de la sección elegida, con scroll.
- Se **mueve** arrastrando la barra de título, se **minimiza** con el botón amarillo (-/+) o con doble clic en la barra, y se **cierra** con el botón rojo (X) o Esc. Aparece y se cierra con una animación suave de desvanecido (se puede apagar en Apariencia del menú).
- 10 temas, opacidad, color de acento (incluido arcoíris), oscurecer el fondo y los sonidos del menú se cambian en **Apariencia del menú**. La posición y el estado del panel se guardan en `config/hudforge.json`.

## Guardado
`config/hudforge.json`: elementos, menú, sonidos, y posición/estado/diseño de cada ventana. Se guarda al soltar el mouse, al cerrar el menú y al cerrar el juego (escritura atómica; si el JSON está dañado se conserva copia en `hudforge.json.bak`).

## Iconos de efectos y texture packs
Cada efecto resuelve una vez cómo dibujar su icono mirando los recursos cargados: sprite del atlas GUI (lo que usa vanilla y los packs modernos) -> textura suelta `textures/mob_effect/*.png` (packs antiguos) -> cuadro de color con la inicial (nunca el magenta).

## Compilar
- PC: `gradle build` (JDK 21, Gradle 8.12) -> `build/libs/hudforge-1.0.0.jar`.
- Sin PC: sube el proyecto a GitHub; el workflow `.github/workflows/build.yml` compila y deja el `.jar` en *Actions -> Artifacts*.
- Versiones: Minecraft 1.21.4, Fabric Loader 0.16.10, Fabric API 0.119.4+1.21.4, Yarn 1.21.4+build.8, Loom 1.9-SNAPSHOT.

## Estado de verificación
Ver `ESTADO.md`: qué está comprobado y qué **no** se ha podido comprobar todavía (compilación real contra Minecraft).
