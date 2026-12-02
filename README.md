# ATC Pro Okuw — UTAM (Mary International Airport)

Awiadispetçerler we uçuş dispetçerleri üçin **Mary Halkara Howa Menzili (UTAM / MYP)** esasynda döredilen okuw-türgenleşik Android programmasy.

## Modullar
- **Radio Frazeologiýa (ICAO Doc 4444 / FAA JO 7110.65 Validator):** Standart radio aragatnaşyk sözlemlerini ýazyp barlamak, howply ýalňyşlyklary (mysal üçin, *Line Up & Wait* wagty *Takeoff* sözüni ulanmak ýa-da nädogry *Squawk* kody) duýdurmak we AI Ekspert barlagy.
- **UTAM Radar Simulator (124.000 MHz):** Mary howa menziliniň 17R/35L we 17L/35R zolaklary, SID/STAR nokatlary (`TELMI`, `ARKEK`, `BASVO`, `LUNEB`, `NELIN`, `SADAP`), STCA ýakynlaşma duýduryşy we vectoring dolandyryşy.
- **METAR / TAF Dekoder:** UTAM, UTAA, UTAV, UTAT hasabatlary we islendik raw METAR koduny dekodirleýän janly parser.
- **Dispetçer Gurallary:** Elektron uçuş stripleri (EFS), UTAM ýel/işjeň zolak hasaplaýjysy, Top of Descent (TOD), QNH/QFE hasaplaýjy, UTAM ýygylyklar we ICAO fonetik/squawk/ýagtylyk gollanmasy.
- **AI Krizis Ssenariýalary:** Firebase AI Logic (Gemini) arkaly UTAM üçin awariýa tälim ssenariýalary.

## GitHub-da APK ýasamak (Build APK on GitHub)
Bu taslama `.github/workflows/build-apk.yml` faýlyny öz içine alýar:
1. Taslamany GitHub repositoriýaňyza ýükläň (`git push`).
2. GitHub-da **Actions** bölümine giriň we **Build Android APK** işiniň tamamlanmagyna garaşyň (ýa-da *Run workflow* basyň).
3. Aşakda **Artifacts** bölüminden `ATC-Pro-Okuw-UTAM-debug-apk` faýlyny göçürip alyp, telefona gurnaň.
