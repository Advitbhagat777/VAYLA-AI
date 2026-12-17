# VAYLA — Native Android Studio Project (Kotlin + Jetpack Compose)

VAYLA is a complete Kotlin + Jetpack Compose Android application designed for **Realme P4** (Android 14/15) and compatible Android 8.0+ (API 26+) phones.

## 1. Feature Readiness Breakdown

### Ready Immediately Offline (No Internet, No Account, No Robot Needed)
- Five-tab Navigation (`Home`, `AI Chat`, `Games`, `VAYLA Robot`, `Settings`)
- Local conversation history & settings saved privately in app storage
- Four full offline games: **Tic-Tac-Toe**, **Snake**, **Block Puzzle**, **Car Racing**
- Voice input (`SpeechRecognizer`) & spoken responses (`TextToSpeech`) using Android's installed device speech packs
- Bluetooth Low Energy (`BLE`) scanner, permissions & diagnostics UI

### Requires Internet & AI Configuration
- Conversational AI, Coding Assistant (HTML/CSS/JS/Python/Java/Kotlin/C++/Arduino/ESP32), and Image Understanding
- Supported safely via either:
  1. **VAYLA Companion Server URL** (recommended — keeps `GEMINI_API_KEY` on your server, never inside the APK), OR
  2. **Personal Gemini API Key** entered inside **Settings -> AI Configuration** on your phone (stored privately on device).

### Requires Future Hardware
- Physical movement (`FORWARD`, `BACKWARD`, `LEFT`, `RIGHT`, `STOP`, `WAVE`, `DANCE`, `SPEAK`) and live hardware telemetry (`BATTERY_STATUS`, `CAMERA_STATUS`) once you flash and power on your ESP32 robot.

---

## 2. How to Build the APK in Android Studio

1. Open **Android Studio** (Ladybug 2024.2 or newer).
2. Click **File -> Open...** and select this `android` folder.
3. Wait for Gradle sync to finish (requires JDK 17 — bundled with Android Studio).
4. In the top menu, click **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
5. Once complete, click **locate** in the notification to find:
   `app/build/outputs/apk/debug/app-debug.apk`

### Command-Line Build (Optional)
```bash
./gradlew assembleDebug
```

---

## 3. How to Install on Realme P4

### Option A: USB Cable (Fastest via ADB)
1. On your **Realme P4**, open **Settings -> About device -> Version** and tap **Build number** 7 times to enable **Developer options**.
2. Go to **Settings -> Additional settings -> Developer options** and turn on **USB debugging**.
3. Connect your Realme P4 to your computer via USB and tap **Allow** on the RSA prompt.
4. Click **Run ▶** in Android Studio (or run `adb install app/build/outputs/apk/debug/app-debug.apk`).

### Option B: Direct APK Sideload on Phone
1. Copy `app-debug.apk` to your Realme P4 Downloads folder.
2. Open **Files**, tap `app-debug.apk`, and allow **Install unknown apps** when prompted.
3. Launch **VAYLA** from your app drawer.

---

## 4. Future ESP32 Robot Integration

- **Recommended Boards**: `ESP32-WROOM-32` or `ESP32-S3` (supports BLE 4.2/5.0).
- **Firmware Sketch**: Flash `esp32/vayla_robot_ble.ino` via Arduino IDE.
- **BLE UART Service UUID**: `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`
- **RX Characteristic (App -> Robot)**: `6E400002-B5A3-F393-E0A9-E50E24DCCA9E`
- **TX Characteristic (Robot -> App)**: `6E400003-B5A3-F393-E0A9-E50E24DCCA9E`
- **ASCII Commands**: `FORWARD`, `BACKWARD`, `LEFT`, `RIGHT`, `STOP`, `WAVE`, `DANCE`, `SPEAK:<text>`, `BATTERY_STATUS`, `CAMERA_STATUS`
