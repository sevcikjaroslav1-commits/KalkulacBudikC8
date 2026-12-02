# Vydanie KalkBudC8 na Google Play (účet VESPAL s. r. o.)

Balík: **sk.vespal.kalkulacbudikc8** · Kategória: **Nástroje (Tools)** · Zadarmo · Bez reklám

## 1. Podpisový kľúč a GitHub Secrets

Kľúč `kalkbudc8-upload.jks` (alias `kalkbudc8`) si drž na bezpečnom mieste, nie v repozitári.
Do *Settings → Secrets and variables → Actions* pridaj
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` (= `kalkbudc8`) a `KEY_PASSWORD`.
Každý ďalší push potom vytvorí aj súbor `KalkulacBudikC8-N.aab` (v Releases).

## 2. Vytvorenie aplikácie v Play Console

*Všetky aplikácie → Vytvoriť aplikáciu*
- Názov: **KalkBudC8**
- Predvolený jazyk: slovenčina (sk-SK)
- Aplikácia / Zadarmo, a potvrdiť vyhlásenia

## 3. Obsah aplikácie (App content) – formuláre

| Formulár | Odpoveď |
|---|---|
| Zásady ochrany súkromia | `https://github.com/sevcikjaroslav1-commits/KalkulacBudikC8/blob/main/PRIVACY.md` |
| Reklamy | Nie |
| Prístup k aplikácii | Všetky funkcie sú dostupné bez prihlásenia |
| Hodnotenie obsahu | Kategória *Všetky ostatné typy aplikácií / Nástroje*, na všetky otázky **Nie** |
| Cieľová skupina | 13+ (13–15, 16–17, 18+), nie je určená deťom |
| Bezpečnosť údajov | Zhromažďuje alebo zdieľa údaje? **Nie** |
| Vládna / finančná / zdravotná aplikácia | Nie |

### ⚠️ Celoobrazovkové oznámenia (USE_FULL_SCREEN_INTENT)

*App content → Full-screen intent*: povinné.
- Odpoveď: aplikácia **má hlavnú funkciu budíka** (*Alarm clock*), povolenie sa má udeliť automaticky.

### ⚠️ Služby v popredí (Foreground service)

*App content → Foreground service permissions* (ak ho Play Console ponúkne):
- Typ: **systemExempted** / použitie: *Alarm clock – ringing alarm*
- Popis (EN):
  > KalkBudC8 is an alarm clock. When an alarm goes off, a foreground service plays the alarm sound,
  > vibrates and shows the ringing alarm screen until the user taps Dismiss or Snooze (max. 10 minutes).
  > The service starts only from an exact alarm set by the user and stops immediately afterwards.
- Video (ak ho chcú): nastaviť budík na o 1 minútu → zamknúť telefón → budík zazvoní na zamknutej obrazovke → Vypnúť.
  Nahraj ho cez RecShotC8 a daj na YouTube ako *Nezaradené*.

### Presné budíky (USE_EXACT_ALARM)

Povolené len pre aplikácie budíka a kalendára, čo KalkBudC8 spĺňa (budík je hlavná funkcia).
Ak sa Google opýta, odpoveď (EN):
> The app is an alarm clock. Exact alarms are used only to ring user-set wake-up alarms at the exact chosen time.

## 4. Záznam v obchode (Store listing)

**Názov:** KalkBudC8

**Krátky popis (SK, max. 80 znakov):**
Kalkulačka, budík, hodiny a stopky v jednej prehľadnej aplikácii.

**Dlhý popis (SK):**
KalkBudC8 spája štyri každodenné nástroje do jednej farebnej a prehľadnej aplikácie.

• Kalkulačka: veľké tlačidlá, zátvorky, percentá ako na telefóne (200 + 10 % = 220), história výpočtov
• Budík: zvoní presne, aj keď telefón leží nečinne na stolíku, aj pri stíšenom telefóne
• Budík sa ukáže na zamknutej obrazovke, hlasitosť postupne stúpa
• Opakovanie podľa dní, vlastný tón, vibrácie, odloženie 5 – 20 minút a štítok
• Po reštarte telefónu sa budíky samy znova nastavia
• Hodiny: analógové a digitálne hodiny a svetový čas pre desiatky miest
• Stopky: kolá s najrýchlejším a najpomalším kolom, bežia aj po zatvorení aplikácie
• Slovenčina aj angličtina, prepínanie vlajkou
• Bez reklám, bez registrácie, nič sa neodosiela na internet

**Short description (EN):**
Calculator, alarm, clock and stopwatch in one clean app.

**Full description (EN):**
KalkBudC8 brings four everyday tools together in one colourful, easy-to-use app.

• Calculator: big keys, brackets, phone-style percentages (200 + 10% = 220), calculation history
• Alarm: rings exactly on time even when the phone sits idle, and even when the phone is silenced
• Shows on the lock screen, volume rises gradually
• Repeat by weekday, custom sound, vibration, snooze 5–20 minutes and labels
• Alarms are restored automatically after a reboot
• Clock: analogue and digital clock plus world clock for dozens of cities
• Stopwatch: laps with fastest and slowest lap, keeps running after you close the app
• Slovak and English
• No ads, no sign-up, nothing is uploaded

**Grafika** (priečinok `store/`):
- Ikona 512×512: `store/KalkBudC8_ikona_512.png`
- Hlavný obrázok 1024×500: `store/KalkBudC8_titulny_1024x500.png`
- Snímky obrazovky telefónu (min. 2, odporúčané 4–8). Sprav ich priamo v telefóne:
  Kalkulačka s výpočtom, Budík s rozbalenou kartou, Hodiny so svetovým časom, Stopky s kolami, obrazovka zvoniaceho budíka.

**Kontakt:** e-mail vývojára (povinný), web voliteľne.

## 5. Vydanie

*Produkcia → Vytvoriť nové vydanie* → nahraj `KalkulacBudikC8-N.aab` → poznámky k vydaniu:
`Prvé vydanie KalkBudC8 – kalkulačka, budík, hodiny a stopky v jednej aplikácii.` → *Skontrolovať* → *Spustiť zavádzanie*.

Posúdenie zvyčajne trvá 1–7 dní.

Každý ďalší push do `main` vytvorí nový build s vyšším číslom verzie (versionCode = číslo behu GitHub Actions).
