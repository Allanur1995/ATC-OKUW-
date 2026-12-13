# ATC Pro Okuw — UTAM (Mary International Airport)

Awiadispetçerler we uçuş dispetçerleri üçin **Mary Halkara Howa Menzili (UTAM / MYP)** esasynda döredilen okuw-türgenleşik Android programmasy.

## Modullar
- **Radio Frazeologiýa & Room Database:** ICAO Doc 4444 / FAA JO 7110.65 kadalaryna laýyk standart radio aragatnaşygy, howply sözleri we squawk kodlary barlamak, Room ýerli bazasynda dogrulyk we gün seriýalaryny (streaks) hasaba almak.
- **Baş Sahypa (Dashboard):** Room bazasyndan okaýan janly statistika kartoçkasy — ortaça dogrulyk göterimi, yzygiderli arassa jogaplar seriýasy (🔥), türgenleşik gün seriýasy (📅) we soňky aragatnaşyk ýazgylary.
- **UTAM Radar Simulator (124.000 MHz):** 40 NM TMA radar koorperatiwi, 2D zolak we rulýož çyzgylary (TWY A–F, HP A1–D1 ICAO hold-short zolaklary, stop-barlar), Ashgabat FL110 ILS 35L sesli vectoring dolandyryşy.
- **Tower Simulator (122.200 MHz):** Zolak howpsuzlygy, Line Up, Takeoff, Landing rugsatlary we NORDO 7600 uçaklar üçin Light Gun (ýagtylyk pistoleti) simulýasiýasy.
- **METAR / TAF Dekoder & Live Karta:** Retrofit arkaly aviationweather.gov API-dan hakyky wagt howa maglumatlaryny çekmek we sebit howa kartasy.
- **Dispetçer Gurallary & ICAO Fonetika:** EFS stripler, TOD hasaplaýjy, ICAO fonetik elipbiý okaýyş we sesli diňleme maşky.

## Telefonyňyza APK ýükläp almak we gurnamak (Iň aňsat 2 usul)

### 1-nji Usul (Iň aňsady — Göni APK):
1. Taslamany GitHub-a push ediň.
2. Repositoriýaňyzyň baş sahypasyndaky sag tarapda ýerleşýän **Releases** (Çykyşlar) bölümine giriň.
3. **`latest-debug`** çykyşyndan göni **`app-debug.apk`** faýlyna basyp telefonyňyza ýükläň we gurnaň (arhiw açmak gerek däl!).

### 2-nji Usul (Actions Artifacts arkaly):
1. GitHub-da ýokardaky **Actions** menýusyna basyň.
2. **Build Android APK** atly iň soňky ýaşyl işe basyň.
3. Aşakda **Artifacts** bölümindäki **`ATC-Pro-Okuw-UTAM-debug-apk`** faýlyny göçürip alyň.
4. Göçürilen `.zip` faýlyny telefonyňyzyň faýl dolandyryjysynda (Files / Provodnik) **açyň (Extract/Unzip ediň)**.
5. Içindäki **`app-debug.apk`** faýlyna basyp programmaňyzy gurnaň!

### Google bilen girmek (Google Sign-In) üçin möhüm bellik:
- AI Studio-nyň içindäki sazlamalardan göni APK döretseňiz (Settings → Build APK), **Google bilen girmek** derrew işleýär.
- GitHub-da ýygnalýan APK-da hem **Google bilen girmek** işlemegi üçin GitHub repositoriýaňyzda **Settings → Secrets and variables → Actions** bölümine şu iki syry (secret) goşuň:
  - `GOOGLE_SERVICES_JSON`: `app/google-services.json` faýlynyň mazmuny
  - `DEBUG_KEYSTORE_BASE64`: `debug.keystore.base64` faýlynyň mazmuny
