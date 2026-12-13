# Legendary Super Saiyan (Fabric 1.21.1)

Pulsa **V** para transformarte en Super Saiyajin Legendario.

## Qué hace
- **Cinemática de 7.5 s** (solo para ti): vista de frente, zoom hacia dentro, temblor de cámara creciente,
  barras de cine, viñeta verde, rayos de energía, relámpagos, latidos, GRAN FLASH blanco, golpe de FOV,
  título "SUPER SAIYAJIN LEGENDARIO" con efecto slam.
- Flotas en el aire durante la carga; relámpagos cosméticos (sin daño) y onda expansiva.
- **Transformación**: más grande (+40 % de escala), +20 vida, +10 daño, +40 % velocidad,
  Fuerza IV, Velocidad II, Resistencia III, Salto II, Regeneración II.
- **Visual**: pelo verde puntiagudo con melena, aura verde animada, contorno verde brillante y partículas.
- Pulsa **V** otra vez para volver a la normalidad. Se revierte sola al morir.
- Funciona en multijugador: los demás te ven transformado (requiere el mod en servidor y clientes).

## Cómo obtener el .jar

### Opción A – sin instalar nada (GitHub)
1. Crea un repositorio en github.com y sube TODO el contenido de esta carpeta.
2. Pestaña **Actions** → workflow **build** (se ejecuta solo al subir).
3. Cuando termine, abre la ejecución y descarga el artefacto **legendary-ssj-jar**.
4. Dentro del zip está `legendary-ssj-1.0.0.jar` (el otro, `-sources`, no lo necesitas).

### Opción B – en tu PC
1. Instala **JDK 21** y **Gradle 8.10+** (o copia `gradlew`/`gradle-wrapper.jar` de cualquier proyecto Fabric).
2. En esta carpeta: `gradle build`
3. El .jar queda en `build/libs/legendary-ssj-1.0.0.jar`.

## Instalar
Copia el .jar a `.minecraft/mods/` junto con **Fabric API** (para 1.21.1) y Fabric Loader 0.16+.
