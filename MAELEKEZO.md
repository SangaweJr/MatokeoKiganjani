# Matokeo Kiganjani — Mradi wa Android Studio

1. Fungua Android Studio -> Open -> chagua folda hii (MatokeoKiganjani-Android).
2. Subiri Gradle Sync ikamilike (inahitaji intaneti mara ya kwanza). Ikiuliza kusasisha Gradle/AGP, kubali.
3. Chomeka simu (USB debugging) au tumia emulator, kisha bonyeza Run.
4. Kutengeneza APK: Build -> Build Bundle(s)/APK(s) -> Build APK(s).
   Kwa kusambaza rasmi: Build -> Generate Signed Bundle / APK (tengeneza keystore na uihifadhi vizuri).

Faili za app (HTML/JS) ziko: app/src/main/assets/www/
Ukitengeneza toleo jipya la app, badilisha faili ndani ya folda hiyo kisha ongeza versionCode kwenye app/build.gradle.kts.

---

## Kutoa sasisho kwa watumiaji (OTA kupitia GitHub)

Mara ya kwanza tu (keystore - ihifadhi kwa usalama):
1. Tengeneza keystore: `keytool -genkey -v -keystore matokeo-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias matokeo`
2. Weka secrets kwenye GitHub repo (Settings -> Secrets and variables -> Actions):
   - ANDROID_KEYSTORE_BASE64 (faili la .jks kwa base64, bila mistari mipya)
   - ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS (matokeo), ANDROID_KEY_PASSWORD
3. Badilisha GITHUB_OWNER kwenye app/src/main/java/.../Updater.kt kuwa jina lako la GitHub.

Kila sasisho:
1. Badilisha versionName na versionCode kwenye app/build.gradle.kts (mfano 2.0.6 na 8), na APP_VERSION kwenye index.html.
2. Commit, kisha tengeneza tag inayolingana: `git tag v2.0.6 && git push origin v2.0.6`
3. GitHub Actions itajenga APK iliyosainiwa na kuichapisha kama Release. Watumiaji wataona dialog ya sasisho wakifungua app.

Muhimu: keystore ikipotea au ikibadilishwa, watumiaji hawawezi kusasisha tena bila kufuta app kwanza (na data zitafutika). Hifadhi nakala ya .jks na password mahali salama.
