# AppZillo

En lille Android-app der gør hverdagen til et spil: klar dine daglige opgaver, tag dagens udfordring (fx en kort gåtur), optjen XP, stig i level og hold din streak 🔥 i live.

## Hent appen på telefonen

1. Åbn dette link på din Android-telefon:
   **https://github.com/magges1/AppZillo/releases/latest/download/AppZillo.apk**
2. Åbn den hentede fil `AppZillo.apk`.
3. Første gang spørger telefonen, om browseren må installere ukendte apps – tillad det.
4. Tryk **Installer**.

## Opdater appen

Tryk på ↻ øverst til højre i appen. Er der en ny version, henter appen den direkte fra GitHub og starter installationen. Første gang skal du give AppZillo lov til at installere opdateringer (appen viser vej til indstillingen). Dine point bliver gemt.

## Hvad kan appen?

- **Dagens opgaver** – små ting du gør hver dag. Tilføj selv nye med "Ny opgave" (let/middel/svær = 5/10/20 XP). De nulstilles hver dag.
- **Dagens udfordring** – en ny tilfældig udfordring hver dag (gå en tur, ring til en ven, skærmpause …). Du kan bytte den 2 gange om dagen.
- **XP og levels** – hver opgave giver XP. Det bliver lidt sværere for hvert level.
- **Streak** – antal dage i træk hvor du har klaret mindst én ting.

Alt gemmes lokalt på telefonen – ingen login, ingen server.

## For udviklere

- Kotlin + Jetpack Compose, minSdk 26 (Android 8.0).
- Koden ligger i `app/src/main/java/dk/appzillo/`. Udfordringerne står i `Model.kt`.
- GitHub Actions (`.github/workflows/build.yml`) bygger APK'en ved hvert push. Push til `main` laver en ny release.
- Åbn mappen i Android Studio for at køre appen i en emulator.
- `app/appzillo-debug.p12` er en simpel signeringsnøgle, så alle builds kan opdatere hinanden. Den er offentlig og skal skiftes ud med en hemmelig nøgle, før appen kommer i Play Store.
