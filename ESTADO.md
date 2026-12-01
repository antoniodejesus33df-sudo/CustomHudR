# HUDForge – estado (etapa 1, revisión 2)

Corrección de diseño: el menú son **ventanas redondas estilo burbuja** (categorías en fila; cada opción abre su ventana). Las burbujas flotantes de fondo quedaron como ajuste opcional, apagado por defecto.

## Comprobado (en el entorno de trabajo)
- Todas las clases de la capa de menú (`Gfx`, `Look`, `Cfg`, `Sounds`, `ui/*`, `HudMenuScreen`) **compilan** con javac 21 contra *stubs* mínimos de la API de Minecraft.
- Captura aproximada renderizada con un `DrawContext` de prueba (no es el juego real) para revisar el diseño.
- Prueba de humo en ejecución (con stubs): menú abierto, 300 fotogramas con los 10 temas, 6000 clics/arrastres/scrolls aleatorios sobre todas las ventanas -> sin excepciones.
- Los JSON de recursos (`fabric.mod.json`, mixins, lang) son válidos; las 3 clases mixin declaradas existen.

## NO comprobado
- **Compilación real con Gradle/Fabric Loom contra Minecraft 1.21.4.** El entorno no tiene acceso a maven.fabricmc.net ni a los servidores de Mojang. Los stubs solo validan tipos y lógica interna, no las firmas reales de Minecraft.
- Renderizadores (`HotbarRenderer`, `InventoryStyles`, `CrosshairRenderer`, `BarsRenderer`, `EffectsRenderer`), mixins y `ElementOptionsScreen`: revisados leyendo el código contra Yarn 1.21.4, pero **no compilados ni ejecutados**.
- Nada se ha visto dentro del juego (apariencia del menú, iconos de efectos con texture packs, sonidos de combate).
- Posibles puntos de fallo si el compilador se queja: `InGameHudMixin` (nombres de método), `InventoryScreenMixin` (firma de `drawTexture`, usa `require = 0`: si no engancha, el inventario simplemente no cambia de diseño), `SoundManagerMixin`.

## Cambios de esta etapa
- Categorías en fila (`Pages.CATS`), opciones como píldoras (`Widgets.Entry`), más redondeo en los temas redondos.
- NUEVO `ui/Theme` (10 temas), `ui/Skin`, `ui/Ctx`, `ui/Bubbles`: faltaban en el ZIP y sin ellas `Win`/`Widgets`/`Pages`/`Cfg` no podían compilar.
- `HudMenuScreen` reescrito: ahora usa las ventanas (antes seguía el menú de botones). Todas sus funciones pasan a la ventana principal.
- `Win`: marca si está desplegada para el redondeo del título.
- `EditHudScreen`: volver a "Opciones" reutiliza el menú existente (no apila menús).
- `Cfg`: guardado atómico y copia `.bak` si el JSON está dañado.
- `HudForgeClient`: guarda al cerrar el juego; `/hudforge classic <elemento>` mantiene accesible `ElementOptionsScreen`.
- No se eliminó ninguna función original.

## Pendiente para etapas siguientes
1. Que el usuario ejecute el build (GitHub Actions o Gradle) y pase los errores reales de compilación, si los hay.
2. Probar en juego y ajustar: tamaño de ventanas en pantallas pequeñas (Android), rendimiento de las burbujas.
3. Falta el wrapper de Gradle (`gradlew`); el workflow de GitHub usa Gradle 8.12 instalado.

## Optimización de rendimiento (rev3)
Ver `OPTIMIZACION.md`. Cambios en `Gfx`, `ShapeCache` (nuevo), `CrosshairRenderer`, `BarsRenderer` y `ui/Widgets.Slider`.
Comprobado con un `DrawContext` de prueba (mismo dibujo que antes, menos llamadas). **Sigue sin compilarse contra Minecraft real.**

## Corrección: "Network Protocol Error" al pelear (rev3)
`Sounds.replaceAttack` llamaba a `SoundInstance.getVolume()` antes de que el sonido eligiera su archivo -> NullPointerException
dentro del manejo de paquetes -> el servidor te desconecta con "Network Protocol Error" cuando tú (o alguien cerca) golpea.
Ahora se parte de volumen 1 y todo `replaceAttack` está envuelto en try/catch (ante un fallo se deja el sonido original).

## Escudo (rev4, sobre rev3)
Nuevo elemento **Escudo** (`ShieldRenderer`, ventana "Escudo" en el menú, `/hudforge classic shield`, movible en "Mover HUD"):
- Icono vanilla del escudo teñido: **verde** = puedes cubrirte, **rojo** = stuneado (cooldown). Colores, opacidad, escala y posición editables; 2 diseños (teñido / con halo); opción "solo con escudo en mano".
- En la misma ventana: **sonido al stun/rotura** (5 sonidos simples + volumen + tono + probar + activar/desactivar). Config en `shield` y `shieldSound`.
- Detección: `ItemCooldownManager.isCoolingDown(escudo)`; el sonido suena al pasar de listo a stuneado (no al entrar al mundo).
- Se dibuja con `HudRenderCallback` (Fabric API), sin tocar los mixins existentes.
- **No compilado contra Minecraft real** (solo se verificó que no haya errores de sintaxis). Puntos a vigilar: `isCoolingDown(ItemStack)`, `RenderSystem.setShaderColor` + `drawItem` (el tinte; la opacidad puede no afectar al icono, sí al halo), firma de `HudRenderCallback`.

## Menú (rev6)
- Límite de 6 ventanas de ajustes abiertas (`HudMenuScreen.MAX_WINDOWS`); al pasarlo se cierra la más antigua. Las 3 categorías no cuentan, no tienen X y siempre están abiertas.
- Nombres renombrados (los ids internos y la config no cambian): Interfaz / Audio / Apariencia; Barra de objetos, Acceso rápido, Retícula, Efectos de estado, Estado del jugador, Audio de combate, Apariencia del menú.
- Burbujas del título: amarilla -/+ (minimizar), roja X (ocultar); se quitó la morada (color/diseño en la sección "Ventana").

## Menú de panel único (rev7)
Se reemplazaron las ventanas-burbuja por un solo panel plano sin bordes (`HudMenuScreen` + `ui/Win` como página con scroll). Apartados en barra lateral, animación de desvanecido al abrir/cerrar/minimizar, arrastre por la barra de título, botones -/+ y X. Se quitaron las burbujas de fondo y el límite de 6 ventanas (ya no hay ventanas). `Pages.GROUPS/GROUP_IDS` definen los apartados.
