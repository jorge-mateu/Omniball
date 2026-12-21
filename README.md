# Bola flotante

Reemplazo libre (MIT) de la bola flotante `com.moan.moanwm` de la tablet de tinta
electrónica EPD106 (Allwinner, Android 8.1). Escrito desde cero: no contiene código
ni iconos de la original.

Una bola arrastrable que se queda donde la sueltes. Al tocarla aparece
un dock vertical de iconos en el lado con más sitio (debajo si la bola está en la mitad
superior, encima si está en la inferior). El dock es una ventana aparte: la de la bola no se
mueve ni cambia de tamaño al abrir, así que en tinta electrónica no parpadea.

| Icono       | Qué hace                                                         |
|-------------|------------------------------------------------------------------|
| Flecha      | atrás: envía el broadcast `com.mogu.back_key` (lo atiende SystemUI) |
| Casa        | abre el lanzador                                                 |
| Tres rayas  | la bola: abre y cierra el dock; arrastrándola se mueve           |
| Brocha      | cierra los procesos en segundo plano (`killBackgroundProcesses`) |

Doble toque en la bola va directo al inicio. Abrir la app "Bola flotante" con la bola ya
en pantalla cambia su tamaño: pequeña (44 dp), mediana (52 dp) o grande (64 dp).

El dock también se pliega al tocar fuera, y la posición se recuerda entre reinicios.
"Atrás" depende de este firmware; en otros dispositivos no hace nada.

Medidas: círculos separados 8 dp, trazo de 2 dp, solo negro y blanco puros (en
tinta electrónica los grises y las transparencias se traman).

"Limpiar" no usa el broadcast `com.mogu.clear_mem` de la original: ese hace que SystemUI
fuerce la detención de todas las apps salvo una lista fija (teclado y lanzador incluidos),
y mataría también a esta bola.

## Compilar e instalar

Hace falta el SDK de Android (build-tools y una plataforma), un JDK y un compilador de
Kotlin. `build.sh` usa el que trae un Gradle local (`~/.gradle/wrapper/dists`); para usar otro,
apunta `KOTLIN_LIB` a la carpeta con `kotlin-compiler-embeddable` y `kotlin-stdlib`. Antes de
empaquetar ejecuta `test/GeometryTest.kt`, que comprueba los cálculos de posición.

```sh
sh build.sh
adb install -r build/bolaflotante.apk
adb shell appops set org.bolaflotante SYSTEM_ALERT_WINDOW allow
adb shell am start -n org.bolaflotante/.MainActivity
```

## Inicio automático (obligatorio en este firmware)

El gestor de segundo plano de Allwinner (`awbms`) descarta en silencio los servicios
de las apps no permitidas: sin este paso la bola no aparece y no hay ningún error.
Abre **Inicio automático** (`com.softwinner.awmanager/.AwManager`) y activa el
interruptor de "Bola flotante".
