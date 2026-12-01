# KalkulačBudikC8

Kalkulačka, budík, hodiny a stopky v jednej Android aplikácii (Kotlin + Jetpack Compose). Aplikácia je dvojjazyčná, prepína sa vlajkami SK / EN.

## Funkcie
- **Kalkulačka**: základné počty, zátvorky, percentá (200 + 10 % = 220), mazanie po znaku, história výpočtov
- **Budík**: opakovanie podľa dní, vlastný tón, vibrácie, odloženie (5–20 min), štítok. Zvoní presne aj keď telefón leží nečinne (`AlarmManager.setAlarmClock`), aj pri stíšenom telefóne (zvuk na kanáli budíka), zobrazí sa na zamknutej obrazovke. Po reštarte telefónu sa budíky znova nastavia.
- **Hodiny**: analógové a digitálne hodiny, svetový čas (pridanie a odstránenie miest)
- **Stopky**: kolá, najrýchlejšie a najpomalšie kolo, bežia ďalej aj po zatvorení aplikácie

## Inštalácia do telefónu
Každý push do `main` spustí GitHub Actions. Tie zostavia APK a zverejnia ho v **Releases**. V telefóne otvor stránku Releases, stiahni `KalkulacBudikC8-N-debug.apk` a nainštaluj ho.

## Google Play
Ak v repozitári nastavíš secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` a `KEY_PASSWORD`, workflow zostaví aj podpísaný `.aab` pre Google Play Console.

Balík: `sk.vespal.kalkulacbudikc8` · © VESPAL s. r. o.
