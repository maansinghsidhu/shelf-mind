# Design Identity — ShelfMind

- **Archetype**: Organic Calm
- **Brand Mood**: A quiet kitchen garden. Soft, breathable, reassuring — food waste feels like gentle tending, never guilt. Terracotta is reserved for genuine urgency.
- **Palette**
  - Light: sage primary `#2D6A4F`, warm cream surface `#FBF8F1`, terracotta urgency `#C85A32`, moss container `#DCEBDD`, bark text `#1E2A22`.
  - Dark: deep olive-charcoal surface `#121613`, lifted sage `#8FD0A9`, terracotta glow `#F0936D`.
  - Dynamic color: opt-in toggle in Settings (off by default so the botanical identity is the first impression); freshness colors (fresh sage → amber → terracotta) are always fixed semantic tokens.
  - Shapes: generous 24–28dp cards, pill chips, 28dp sheets.
- **Typography**: Newsreader (serif, warm editorial headings, italic for hints) + Atkinson Hyperlegible (body/labels, readable at arm's length in a fridge). Both bundled OFL fonts in `res/font/`.
- **Signature Micro-Interaction & Haptics**: Animated **freshness-meter arc** on every item (spring-animated sweep, color shifts sage→amber→terracotta). **Spring swipe-to-consume**: drag an item right, it rubber-bands with a spring, a tick haptic fires at the commit threshold and a confirm haptic on release.
- **Native Android Superpowers**: Resizable Glance widget (`Use Today / 48h`); rich notification actions (`Mark Consumed`, `Move to Freezer +30d`, `Re-add to Grocery List`); WorkManager expiry alerts.
- **Accessibility / Layout**: edge-to-edge with WindowInsets, 48dp touch targets, adaptive layout (bottom bar on phones, navigation rail on wide windows), no login wall — optional account lives in Settings only.
