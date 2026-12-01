# HUDForge – optimización (rev3)

Objetivo: menos trabajo de CPU y menos llamadas de dibujo por frame, sin cambiar el aspecto.
Todo usa solo métodos que el proyecto ya usaba (`fill`, `fillGradient`): no se añadió ninguna API nueva de Minecraft.

| Cambio | Archivo | Resultado medido (DrawContext de prueba) |
|---|---|---|
| Círculos y anillos con tablas por radio (antes: una raíz cuadrada por fila y por frame) | `Gfx.circle/ring` | Píxeles **idénticos** a la versión anterior, mismas llamadas, sin cálculo por frame |
| Degradado redondeado: solo las filas de las esquinas van una a una; el centro es UN `fillGradient` | `Gfx.rrectGrad` | Panel 176x166: 166 -> 9 llamadas. Ventana de menú 158x120: 120 -> 23. Diferencia de color <= 2/255 |
| Formas de la mira en rectángulos y guardadas por radio (el "Doble anillo" las recalculaba cada frame) | `ShapeCache`, `CrosshairRenderer` | Círculo r=7: 40 -> 16 fills por pasada. Diamante sin cambio. Misma cobertura de píxeles |
| Burbuja vacía ya no se dibuja debajo de la llena | `BarsRenderer` (estilo Burbujas) | ~1/3 menos de relleno en burbujas llenas. Diferencia visual mínima (aro un poco menos blanquecino) |
| El texto del valor de un slider se formatea solo cuando cambia (antes `String.format` cada frame, 2 veces en modo compacto) | `ui/Widgets.Slider` | Menos basura y CPU en el menú |

## No comprobado
- Compilación real con Gradle/Fabric Loom contra Minecraft 1.21.4 (igual que antes: no hay acceso a Mojang/Fabric aquí). Se comprobó que todo el proyecto no tiene errores de sintaxis.
- FPS reales en el juego o en Zalith: las cifras son de llamadas de dibujo, no de fotogramas por segundo.

## Siguiente paso posible (no hecho)
Los diseños con círculos (Burbujas) siguen dibujando una fila por llamada. Lo ideal sería pintarlos una vez en una textura y reutilizarla,
pero eso usa APIs de texturas de Minecraft que hay que probar con una compilación real antes.
