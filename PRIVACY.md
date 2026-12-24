# Privacy Policy / Zásady ochrany soukromí

*Last updated / Poslední aktualizace: 2026-12-24*

App / Aplikace: **Loyalty Card / Věrnostní karta** (`io.github.petrf22.vernostnikarta`)

## English

**Short version: the app collects nothing and sends nothing.**

- The app has **no internet permission** (it is removed from the build and checked on every
  build), so it technically cannot transmit data anywhere.
- No accounts, no ads, no analytics, no crash reporting, no third-party SDKs, no Google Play
  Services.
- Your cards (names, numbers, codes, notes) are stored only in the app's private storage on your
  device. Cloud backup and device-to-device transfer of app data are disabled.
- **Camera:** used only to scan a barcode. Images are processed on the device and not stored.
- **Card use:** the app counts how many times you opened each card and when you last did, so the list
  can be sorted by it. This works without location, stays on your device and is part of an export
  file if you create one.
- **Country:** when you name a card, the app reads the country of the mobile network from the phone
  to offer stores common there. It needs no permission and the country is not stored.
- **Location (optional, off by default):** only if you turn it on in the settings and grant the
  permission, the app remembers where (approximate coordinates) and when you showed a card, and
  uses this to list the cards you use near your current position first. It is read through the
  Android system location service and stored only on your device; it is not sent to us or to
  anyone else. These records are part of an export file if you create one, and you can turn the
  feature off at any time.
- **Export / import:** a backup file is created only when you choose "export" and is saved where
  you choose. What happens to that file afterwards is up to you.
- **Sharing cards:** only when you choose "share", the app shows the selected cards as a QR code or
  hands a file with them to the app you pick (that app then delivers it under its own rules). It
  contains the name, number, code type, color and an internal card identifier (not in the QR code);
  the note only if you turn that on. It never contains places, usage counts or settings. A copy of
  the shared file stays in the app's private cache and is deleted at a later sharing, once it is
  more than a day old. Received cards are saved only after you confirm them.
- Uninstalling the app deletes all its data.

The app is free and open source (GPLv3): https://github.com/petrf22/vernostni-karta

Questions or concerns: please open an issue at https://github.com/petrf22/vernostni-karta/issues

## Česky

**Stručně: aplikace nic neshromažďuje a nic neodesílá.**

- Aplikace **nemá oprávnění k internetu** (je odebráno ze sestavení a kontroluje se při každém
  buildu), takže technicky nemůže data nikam přenášet.
- Žádné účty, reklamy, analytika, hlášení pádů, knihovny třetích stran ani Google Play Services.
- Vaše karty (názvy, čísla, kódy, poznámky) jsou uložené jen v soukromém úložišti aplikace ve
  vašem zařízení. Zálohování do cloudu i přenos dat mezi zařízeními jsou vypnuté.
- **Fotoaparát:** slouží jen ke skenování čárového kódu. Obraz se zpracovává v zařízení a
  neukládá se.
- **Používání karet:** aplikace počítá, kolikrát jste kterou kartu otevřeli a kdy naposledy, aby podle
  toho šel seznam seřadit. Funguje to i bez polohy, údaje zůstávají ve vašem zařízení a jsou
  součástí exportního souboru, pokud ho vytvoříte.
- **Země:** při zadávání názvu karty si aplikace z telefonu přečte zemi mobilní sítě, aby nabídla
  obchody, které jsou v ní běžné. Nepotřebuje k tomu žádné oprávnění a zemi neukládá.
- **Poloha (volitelná, ve výchozím stavu vypnutá):** jen když ji zapnete v nastavení a udělíte
  oprávnění, aplikace si pamatuje, kde (přibližné souřadnice) a kdy jste kartu zobrazili, a podle
  toho řadí na začátek karty, které používáte poblíž své aktuální polohy. Čte se přes systémovou
  službu polohy Androidu a ukládá se jen ve vašem zařízení; nikomu se neposílá. Tyto záznamy jsou
  součástí exportního souboru, pokud ho vytvoříte, a funkci můžete kdykoli vypnout.
- **Export / import:** záložní soubor vzniká jen tehdy, když zvolíte „export“, a uloží se tam, kam
  určíte. Co se se souborem stane potom, je na vás.
- **Sdílení karet:** jen když zvolíte „sdílet“, aplikace zobrazí vybrané karty jako QR kód nebo
  předá soubor s nimi aplikaci, kterou vyberete (ta ho pak doručí podle svých pravidel). Obsahuje
  název, číslo, typ kódu, barvu a interní identifikátor karty (ten v QR kódu není); poznámku jen
  tehdy, když to zapnete. Nikdy neobsahuje místa, počty použití ani nastavení. Kopie sdíleného
  souboru zůstává v soukromé mezipaměti aplikace a smaže se při některém dalším sdílení, jakmile je
  starší než jeden den. Přijaté karty se uloží až po vašem potvrzení.
- Odinstalováním aplikace se všechna její data smažou.

Aplikace je zdarma a open source (GPLv3): https://github.com/petrf22/vernostni-karta

Dotazy: založte prosím téma na https://github.com/petrf22/vernostni-karta/issues
