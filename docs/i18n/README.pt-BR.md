# ShelfMind: Despensa e Validade

**Gerenciador offline de despensa, geladeira e freezer com leitor de código e validade — zero anúncios, zero limites, sem login obrigatório.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-ShelfMind-2D6A4F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.shelfmind)
[![F-Droid](https://img.shields.io/badge/F--Droid-ShelfMind-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.shelfmind/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-ShelfMind-2D6A4F?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.shelfmind)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1E2A22?logo=github&logoColor=white)](https://github.com/maansinghsidhu/shelf-mind/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-C85A32.svg)](../../LICENSE)

O ShelfMind é um app Android nativo em Kotlin + Jetpack Compose criado com a identidade visual **Organic Calm** (`io.appfactory.shelfmind`). Ele abre direto no inventário local privado da sua cozinha para organizar Geladeira, Freezer e Despensa em ordem de urgência PEPS/FIFO, ler códigos de barras offline e resgatar ingredientes antes que estraguem.

---

## Recursos principais: Grátis para Sempre vs. Pro

O ShelfMind armazena **itens ilimitados** no plano gratuito e nunca exige conta ou assinatura para organizar sua cozinha. Você pode comparar os planos na tela **Planos e ShelfMind Pro** ou testar recursos Pro a qualquer momento em **Ajustes → Desenvolvedor e prévia**.

| Recurso | Plano Gratuito | ShelfMind Pro |
| :--- | :--- | :--- |
| **Controle de Despensa, Geladeira e Freezer** | Itens e zonas ilimitados, totalmente offline | Itens e zonas ilimitados, totalmente offline |
| **Código de barras offline e memória local** | Leia EAN/UPC com memória local + base de 144 itens | Incluído |
| **Linha do tempo FIFO e lista de compras** | Prioridades Usar hoje, 48h e Esta semana + reposição | Incluído |
| **Backups do inventário** | Exportação/importação portátil em **JSON** e **CSV** | Incluído |
| **HUD de visão dupla ao vivo** | Leitor offline de código em passagem única | Leitura simultânea de código + validade (`BEST BY`, `EXP`, `MHD`, `BB`) com destaques em AR |
| **Scanner de foto e lote rápido** | Entrada manual e câmera individual | Extração de validade em foto + **Lote rápido** |
| **Chef de Resgate no dispositivo** | Linha de urgência padrão | Sugestões locais de receitas focadas nos itens que vencem em **48h** |
| **Importador de cupom fiscal** | Entrada manual / CSV | Leitor local de notas fiscais para abastecer a despensa em segundos |

---

## Garantia de privacidade, isolamento de variantes e nuvem opcional

O ShelfMind impõe separação estrita em tempo de compilação entre as variantes `foss` e `play`:

| Garantia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Internet / Rede** | Zero permissão `INTERNET`; 100% offline | Opcional apenas para login e backup em nuvem iniciados nos Ajustes |
| **Análises, anúncios e rastreadores** | Zero anúncios, zero análises, zero telemetria | Zero anúncios, zero SDKs de propaganda de terceiros |
| **Nuvem e conta opcionais** | Substituído por exportação local JSON/CSV | Login opcional com Google ou e-mail/senha, com **Sair** e **Excluir conta** em duas etapas |
| **Binários proprietários / GMS** | Sem Play Services, sem Firebase, sem ML Kit (apenas `tesseract4android` + `zxing`) | Credential Manager, Firebase Auth, Firestore dedicado e ML Kit Vision isolados em `src/play/` |
| **Compilações reproduzíveis** | `dependenciesInfo` excluído; apenas Maven Central e Google Maven | Plugin `google-services` condicional com fallback automático para Prévia Local |

---

## Recursos nativos do Android

- **Widget Glance redimensionável (`UseTodayWidget`)**: Exibe itens de *Usar hoje* e *48h* direto na tela inicial pelo `UseTodayWidgetReceiver`.
- **Ações interativas nas notificações (`NotificationActionReceiver`)**: Alertas offline via WorkManager permitem tocar em `Marcar consumido`, `Mover para o freezer (+30d)` ou `Readicionar à lista` direto da notificação.
- **Atalhos estáticos (`shortcuts.xml`)**: Segure o ícone do app para ir direto a `Escanear comida` ou `Chef de Resgate`.
- **Destino de compartilhamento (`ACTION_SEND`)**: Compartilhe fotos (`image/*`) ou textos de compras/receitas (`text/plain`) direto no ShelfMind.

---

## Compilar a partir do código-fonte

Requer **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100% aberto (sem Play Services / Firebase)
./gradlew assembleFossDebug

# Executar testes unitários JVM e Robolectric/Compose (FOSS e Play)
./gradlew testFossDebugUnitTest testPlayDebugUnitTest

# Compilar APK debug Google Play (usa Prévia Local sem google-services.json)
./gradlew assemblePlayDebug
```

Para executar a verificação completa de análise estática e testes:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licença

O ShelfMind é licenciado sob a [Apache License, Version 2.0](../../LICENSE).
