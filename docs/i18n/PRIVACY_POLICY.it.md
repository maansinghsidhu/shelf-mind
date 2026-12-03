# ShelfMind — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.shelfmind`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Dati della dispensa locali prima di tutto
Gli articoli in dispensa, le date di scadenza, la lista spesa, i codici appresi e le preferenze vengono salvati localmente sul tuo dispositivo. Fotogrammi della fotocamera, scansione codici ed OCR delle date vengono eseguiti **al 100% sul dispositivo** e non vengono mai caricati su server di terze parti.

## 2. Zero pubblicità e zero tracciamento
ShelfMind non contiene **nessun SDK pubblicitario**, **nessun tracciamento tra app** e **nessun broker di dati**.

## 3. Modalità offline open-source (flavor `foss`)
La build open-source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. Articoli, liste e backup JSON/CSV restano esclusivamente nella memoria locale del dispositivo.

## 4. Sincronizzazione cloud opzionale (flavor `play`)
L'accesso con account è strettamente opzionale. Se scegli di accedere con Google o Email nella versione Google Play, il tuo account si autentica tramite il tenant isolato Identity Platform di ShelfMind (`shelf-mind-vovp2`) e salva i backup esclusivamente sul database Firestore dedicato (`shelf-mind`). Solo il tuo account autenticato può leggere o scrivere i tuoi dati.

## 5. Portabilità dei dati ed eliminazione permanente dell'account
Hai il pieno controllo sui tuoi dati in qualsiasi momento:
- Esporta o importa l'intero inventario in **JSON** o **CSV** direttamente da **Impostazioni**.
- Svuota i file di cache temporanei senza toccare i dati della dispensa.
- Disconnettiti o elimina definitivamente backup cloud e account da **Impostazioni → Account e backup cloud → Elimina account**.

## 6. Consigli in cucina e sicurezza alimentare
ShelfMind fornisce stime di conservazione, ordinamento FIFO, estrazione OCR delle date e suggerimenti locali per i pasti solo come supporto organizzativo. Controlla sempre vista e odore degli alimenti e segui le linee guida ufficiali di sicurezza alimentare prima di consumare prodotti deperibili.
