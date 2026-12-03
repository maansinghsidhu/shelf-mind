# ShelfMind — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID del paquete:** `io.appfactory.shelfmind`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Datos de despensa locales primero
Tus artículos de despensa, fechas de caducidad, lista de reposición, códigos de barras aprendidos y preferencias se guardan localmente en tu dispositivo. Los fotogramas de cámara, el escaneo de códigos y el OCR de caducidad se ejecutan **100% en tu dispositivo** y nunca se suben a servidores de terceros.

## 2. Cero anuncios y cero rastreadores
ShelfMind contiene **cero SDK de publicidad**, **cero seguimiento entre aplicaciones** y **cero intermediarios de datos**.

## 3. Modo sin conexión de código abierto (variante `foss`)
La compilación abierta `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permisos `INTERNET`**. Los artículos guardados, listas de reposición y copias JSON/CSV permanecen exclusivamente en el almacenamiento local del dispositivo.

## 4. Sincronización en la nube opcional (variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o correo electrónico en la versión de Google Play, tu cuenta se autentica mediante el inquilino aislado de Identity Platform de ShelfMind (`shelf-mind-vovp2`) y guarda instantáneas únicamente en la base de datos Firestore dedicada de ShelfMind (`shelf-mind`). Solo tu cuenta autenticada puede leer o escribir tus registros.

## 5. Portabilidad de datos y eliminación permanente de la cuenta
Tienes control total sobre tus datos en todo momento:
- Exporta o importa tu inventario completo en formato **JSON** o **CSV** directamente desde **Ajustes**.
- Borra los archivos temporales de caché sin afectar a tus registros de despensa.
- Cierra sesión o elimina permanentemente tus copias en la nube y tu cuenta de autenticación desde **Ajustes → Cuenta y copia en la nube → Eliminar cuenta**.

## 6. Orientación de cocina y exención de seguridad alimentaria
ShelfMind ofrece estimaciones de vida útil, ordenación FIFO, extracción OCR de fechas y sugerencias locales de recetas únicamente como ayuda organizativa. Inspecciona siempre los alimentos visualmente y por el olfato, y sigue las pautas oficiales de seguridad alimentaria antes de consumir productos perecederos.
