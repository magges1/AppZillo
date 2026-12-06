# AppZillo – regler for Claude

AppZillo er en lille Android-app (Kotlin + Jetpack Compose), som Johannes og Magnus bygger sammen med Claude. Johannes ejer idéerne – hjælp ham med at bygge dem, og spørg hellere end at gætte, hvad en feature skal kunne.

Svar på dansk og forklar i et sprog, man kan forstå uden at være udvikler.

## Sådan arbejder vi

1. **Start altid fra nyeste `main`**: `git fetch origin main` og byg videre derfra. Vi er to (eller flere) sessioner, der arbejder i repoet.
2. **Hver ændring laves på en branch** (`feature/<kort-navn>` eller `fix/<kort-navn>`) og pushes dertil. GitHub Actions bygger appen ved hvert push – tjek at "Byg APK" bliver grøn, før den kommer på `main`.
3. **Push til `main` er tilladt – men spørg altid brugeren først.** Hvert push til `main` udgiver en ny version, som havner på telefonerne via opdateringsknappen. Fortæl kort, hvad der kommer med, og vent på et ja. Push aldrig til `main` uden ja.
4. **Hvis `main` har flyttet sig**, så hent og byg oven på den (rebase eller merge) i stedet for at overskrive. Brug aldrig `--force` på `main`.
5. **Commit-beskeder på dansk**, kort og konkret.

## Det må ikke ændres (så går opdateringer i stykker)

- `applicationId` (`dk.appzillo`) og signeringsnøglen `app/appzillo-debug.p12` med alias `1`. Ændres de, kan appen ikke længere opdatere sig selv, og man skal afinstallere (og miste sine point).
- Release-tag-formatet `v0.1.<run_number>` og filnavnet `AppZillo.apk` i `.github/workflows/build.yml`. Opdateringsknappen i appen (`Updater.kt`) læser versionen fra tagget.
- `versionCode` skal komme fra `GITHUB_RUN_NUMBER`, så hver ny version er højere end den forrige.

## Godt at vide

- Der er ingen Android SDK i Claudes miljø, så appen bygges kun på GitHub Actions. Læs fejlen med `gh run view <id> --log-failed`.
- Alt data gemmes lokalt på telefonen (`GameRepository.kt`). Ingen login, ingen server.
- Udfordringerne står i `Model.kt`.
