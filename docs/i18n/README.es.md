# ShelfMind: Despensa y Caducidad

**Gestor offline de despensa, nevera y congelador con escáner de códigos y fechas — sin anuncios, sin límite de artículos, sin registro obligatorio.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

ShelfMind es una aplicación Android nativa en Kotlin + Jetpack Compose diseñada en torno a una identidad visual **Organic Calm** (`io.appfactory.shelfmind`). Se abre directamente en tu inventario local privado de cocina para controlar productos de Nevera, Congelador y Despensa en orden estricto de urgencia FIFO (primero en entrar, primero en salir), escanear códigos offline y rescatar ingredientes próximos a caducar antes de que se estropeen.

---

## Capacidades principales: Gratis para siempre vs. Pro

ShelfMind almacena **artículos ilimitados** en el nivel gratuito y nunca exige cuenta ni suscripción para controlar tu cocina. Puedes comparar planes en cualquier momento en **Planes y ShelfMind Pro** o probar las herramientas Pro al instante desde **Ajustes → Desarrollador y vista previa**.

| Capacidad | Nivel gratuito | ShelfMind Pro |
| :--- | :--- | :--- |
| **Control de Despensa, Nevera y Congelador** | Artículos y zonas ilimitados, 100% offline | Artículos y zonas ilimitados, 100% offline |
| **Códigos de barras offline y memoria personal** | Escanea EAN/UPC con memoria local + base de 144 básicos | Incluido |
| **Línea FIFO y lista de reposición** | Urgencia Usar hoy, 48h y Esta semana + lista de la compra | Incluido |
| **Copias de seguridad del inventario** | Exportación/importación portátil en **JSON** y **CSV** | Incluido |
| **HUD de visión dual en vivo** | Escáner offline de código en una pasada | Escaneo simultáneo de código + fecha (`BEST BY`, `EXP`, `MHD`, `BB`) con resaltado AR |
| **Escáner por foto y lote rápido** | Entrada manual y por cámara individual | Extracción de fecha desde foto + **Lote rápido** |
| **Chef de Rescate en el dispositivo** | Línea de urgencia estándar | Recetas e ideas locales centradas en ingredientes que caducan en **48h** |
| **Importador de tickets a despensa** | Entrada manual / CSV | Analizador local de tickets de compra para llenar la despensa en segundos |

---

## Garantía de privacidad, aislamiento de variantes y sincronización opcional

ShelfMind aplica una separación estricta en tiempo de compilación entre sus variantes `foss` y `play`:

| Garantía | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a Internet / Red** | Cero permiso `INTERNET`; 100% offline | Opcional solo para inicio de sesión y copia en la nube desde Ajustes |
| **Analítica, anuncios y rastreadores** | Cero anuncios, cero analítica, cero telemetría | Cero anuncios, cero SDK publicitarios de terceros |
| **Nube y cuenta opcionales** | Sustituido limpiamente por exportación local JSON/CSV | Inicio de sesión opcional con Google o correo/contraseña, más **Cerrar sesión** y **Eliminar cuenta** en la app |
| **Binarios propietarios / GMS** | Sin Play Services, sin Firebase, sin ML Kit (solo `tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore y ML Kit Vision estrictamente en `src/play/` |
| **Compilación reproducible** | `dependenciesInfo` excluido; solo Maven Central y Google Maven | Plugin `google-services` condicional con modo Vista previa local automático |

---

## Funciones nativas de Android

- **Widget Jetpack Glance redimensionable (`UseTodayWidget`)**: Muestra tus artículos de *Usar hoy* y *48h* directamente en la pantalla de inicio mediante `UseTodayWidgetReceiver`.
- **Acciones interactivas en notificaciones (`NotificationActionReceiver`)**: Las alertas offline con WorkManager permiten pulsar `Marcar consumido`, `Mover al congelador (+30d)` o `Añadir a la lista` desde la bandeja de notificaciones.
- **Accesos rápidos estáticos (`shortcuts.xml`)**: Mantén pulsado el icono del lanzador para abrir `Escanear comida` o `Chef de Rescate`.
- **Destino de compartir de Android (`ACTION_SEND`)**: Comparte fotos de comida (`image/*`) o texto de compras/recetas (`text/plain`) directamente hacia ShelfMind.

---

## Compilar desde el código fuente

Requiere **JDK 17** y **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100% libre (sin Play Services / Firebase)
./gradlew assembleFossDebug

# Ejecutar pruebas JVM y Robolectric/Compose para FOSS y Play
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Compilar APK debug de Google Play (usa Vista previa local si falta google-services.json)
./gradlew assemblePlayDebug
```

Para ejecutar la verificación completa de análisis estático y pruebas:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licencia

ShelfMind se distribuye bajo la licencia [Apache License, Version 2.0](../../LICENSE).
