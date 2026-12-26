# Notas de la bola (firmware EPD106)

Reemplazo de la bola flotante `com.moan.moanwm` del lector EPD106 (Allwinner, Android 8.1).

## Dos ventanas

La bola y el menú son ventanas separadas. La de la bola no se mueve ni cambia de tamaño al abrir
el menú, así que en tinta electrónica no parpadea ni se desplaza.

## Lo que depende del firmware

- **Atrás**: broadcast `com.mogu.back_key`, que atiende SystemUI.
- **Refrescar**: broadcast `android.eink.force.refresh`, el mismo que envía el panel de SystemUI.
  Visto con `dumpsys activity broadcasts` (26-12-2026, bola 0.2): su único receptor registrado
  está en el proceso de Squid Launcher (compilación de sistema, uid 1000), no en SystemUI. El
  código de Squid Launcher no registra ninguno, así que lo pone el firmware. Sin comprobar: si el
  botón funciona en un lector sin Squid Launcher de sistema.
- **Limpiar** no usa el broadcast `com.mogu.clear_mem` de la original: ese hace que SystemUI fuerce
  la detención de todas las apps salvo una lista fija (teclado y lanzador incluidos), y mataría
  también a esta bola. Se llama a `killBackgroundProcesses` para cada app instalada.
- **Inicio automático**: el gestor de segundo plano de Allwinner (`awbms`) descarta en silencio los
  servicios de las apps no permitidas. El interruptor está en `com.softwinner.awmanager/.AwManager`.
- `targetSdkVersion` es 25 para que el receptor de arranque pueda iniciar un servicio normal, sin
  notificación de primer plano.

## Medidas

- Círculos de 44, 52 o 64 dp, separados 8 dp. El trazo es el 7 % del diámetro.
- Solo negro y blanco puros: en tinta electrónica los grises y las transparencias se traman.
- La casa y la brocha son siluetas rellenas: con ese grosor de trazo sus detalles se empastaban.

## Arrastre

- El sistema de ventanas mueve la bola al ritmo del dedo, pero el panel no repinta tan rápido. Por
  eso la ventana se mueve como mucho cada 120 ms (`MOVE_INTERVAL_MS`) y al soltar va al punto final.
  El valor es una estimación para este panel.
- La zona útil no coincide con `displayMetrics` (960 px de alto frente a 1024 reales, menos la
  barra de estado). La bola lee su posición y su área reales al empezar cada arrastre.

## Autocomprobación

`test/GeometryTest.kt` comprueba los cálculos de tamaño y de posición del menú en una JVM normal.
Lo ejecuta `build.sh` antes de empaquetar.
