# ATC Pro Okuw — UTAM (Mary International Airport)

Awiadispetçerler we uçuş dispetçerleri üçin **Mary Halkara Howa Menzili (UTAM / MYP)** esasynda döredilen okuw-türgenleşik Android programmasy.

## Modullar
- **Radio Frazeologiýa & Room Database:** ICAO Doc 4444 / FAA JO 7110.65 kadalaryna laýyk standart radio aragatnaşygy, howply sözleri we squawk kodlary barlamak, Room ýerli bazasynda dogrulyk we gün seriýalaryny (streaks) hasaba almak.
- **Baş Sahypa (Dashboard):** Room bazasyndan okaýan janly statistika kartoçkasy — ortaça dogrulyk göterimi, yzygiderli arassa jogaplar seriýasy (🔥), türgenleşik gün seriýasy (📅) we soňky aragatnaşyk ýazgylary.
- **UTAM Radar Simulator (124.000 MHz):** 40 NM TMA radar koorperatiwi, 2D zolak we rulýož çyzgylary (TWY A–F, HP A1–D1 ICAO hold-short zolaklary, stop-barlar), Ashgabat FL110 ILS 35L sesli vectoring dolandyryşy.
- **Tower Simulator (122.200 MHz):** Zolak howpsuzlygy, Line Up, Takeoff, Landing rugsatlary we NORDO 7600 uçaklar üçin Light Gun (ýagtylyk pistoleti) simulýasiýasy.
- **METAR / TAF Dekoder & Live Karta:** Retrofit arkaly aviationweather.gov API-dan hakyky wagt howa maglumatlaryny çekmek we sebit howa kartasy.
- **Dispetçer Gurallary & ICAO Fonetika:** EFS stripler, TOD hasaplaýjy, ICAO fonetik elipbiý okaýyş we sesli diňleme maşky.

## GitHub-da APK ýükläp almak we gurnamak (How to get APK)
Bu taslamada GitHub Actions üçin awtomatiki APK gurluş faýly (`.github/workflows/build-apk.yml`) bar:

1. **GitHub-a iberiň (Push):** AI Studio-dan taslamany GitHub-a push ediň (ýa-da zip göçürip alyp git bilen goşuň).
2. **Actions bölümine giriň:** Repositoriýaňyzda ýokardaky **Actions** menýusyna basyň.
3. **Işi saýlaň:** **Build Android APK** atly ýaşyl gutaran işe basyň.
4. **Artifacts (APK) göçürip alyň:** Sahypanyň iň aşagyna düşüp, **Artifacts** bölümindäki **`ATC-Pro-Okuw-UTAM-debug-apk`** düwmesine basyň.
5. **Gurnaň:** Göçürilen `.zip` faýlyny açyň (extract/unzip ediň). Içindäki **`app-debug.apk`** faýlyny Android telefona geçirip göni gurnaň!
