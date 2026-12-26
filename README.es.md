<p align="center"><img src=".github/icon.svg" width="96" height="96" alt=""></p>

<h1 align="center">Omniball</h1>

<p align="center">
  Atrás, inicio y refrescar la pantalla, a un toque desde cualquier app.<br>
  Una bola flotante para lectores Android de tinta electrónica, en blanco y negro puros.
</p>

<p align="center"><a href="README.md">English</a> · <b>Español</b></p>

## Funciones

- **Hecha para tinta electrónica**: negro puro sobre blanco con rebordes gruesos, sin grises, sin
  animaciones y sin estados de pulsación que costarían un repintado más.
- **Se queda donde la sueltas**: arrastra la bola a cualquier sitio; la posición se recuerda entre
  reinicios.
- **Un menú de iconos**: toca la bola y el menú se abre a su lado, debajo si la bola está en la
  mitad superior de la pantalla y encima si está en la inferior. Se cierra al tocar fuera.
- **Doble toque** en la bola para ir directo a la pantalla de inicio.
- **Mantén pulsada** la bola para ocultarla; abre Omniball desde el lanzador para que vuelva.
- **Tres tamaños**: abre la app con la bola en pantalla para pasar de pequeña a mediana y a grande.
- **Arranca con el dispositivo**, una vez concedido el permiso para mostrarse sobre otras apps.

| Botón             | Qué hace                                                   |
|-------------------|------------------------------------------------------------|
| Flecha            | Atrás. El menú sigue abierto, para pulsarla varias veces.  |
| Casa              | Abre la pantalla de inicio.                                |
| Flecha en círculo | Repinta la pantalla entera para quitar las sombras.        |
| Brocha            | Cierra las apps en segundo plano para liberar memoria.     |

La interfaz no tiene texto, solo iconos. Los nombres de los botones para lectores de pantalla
están en español.

## Descargar

Baja el APK desde la [página de versiones](https://github.com/jorge-mateu/Omniball/releases)
(en **Assets**). Necesita Android 7.0 (API 24) o superior.

## Compilar

Escrita en Kotlin, sin Gradle. Hacen falta el SDK de Android, un JDK y un compilador de Kotlin: usa
el que trae un Gradle local, o el que indiques en `KOTLIN_LIB`.

```
sh build.sh    # autocomprobación y después build/Omniball.apk
```

`ANDROID_HOME`, `BUILD_TOOLS` y `PLATFORM` cambian la ruta y las versiones del SDK
(por defecto: `~/Android/Sdk`, `36.0.0`, `android-35`).

## Instalar

```
adb install -r build/Omniball.apk
adb shell appops set org.omniball SYSTEM_ALERT_WINDOW allow
adb shell am start -n org.omniball/.MainActivity
```

Sin la segunda línea, la app abre la pantalla "Mostrar sobre otras apps" la primera vez: da el
permiso ahí y vuelve a abrir la app.

En el EPD106 hace falta un paso más: abre **Inicio automático** (el gestor de arranque del
fabricante) y activa el interruptor de "Omniball". Sin eso el firmware descarta el servicio de
la bola y no muestra ningún error.

## Notas

- Probada en un solo dispositivo: un lector EPD106 (Android 8.1). Otros modelos pueden necesitar
  cambios.
- Atrás y refrescar dependen del firmware del EPD106. En otros dispositivos esos dos botones no
  hacen nada.
- En Android 14 y posteriores la brocha no hace nada: las apps ya no pueden cerrar los procesos de
  otras.
- Es un reemplazo escrito desde cero de la bola flotante que trae el lector: no contiene código ni
  iconos de la original. En qué se diferencia y por qué está en [NOTAS.md](NOTAS.md).
- `build.sh` crea la clave de firma `debug.keystore` la primera vez. Guarda una copia en un lugar
  seguro: sin ella no se puede actualizar una app firmada con esa clave.
- Para avisar de una vulnerabilidad, consulta [SECURITY.md](SECURITY.md).

## Licencia

[GPL-3.0](LICENSE). Copyright © 2026 Jorge Mateu.
