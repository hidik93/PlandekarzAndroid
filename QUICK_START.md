# Quick Start - Funkcja Skanowania Wysyłek

## Szybki Start dla Developerów

### 1. Sprawdź Zależności

Wszystkie wymagane zależności są już dodane w `build.gradle.kts`:
- ✅ Retrofit + Gson
- ✅ Hilt DI
- ✅ Compose + Navigation
- ✅ Coroutines + Flow
- ✅ Testing (MockK, Turbine)

### 2. Skonfiguruj Backend URL

Edytuj `NetworkModule.kt`:

```kotlin
// Linia 28
private const val BASE_URL = "http://192.168.0.15:9000/"  // <-- ZMIEŃ NA SWOJE IP!
```

**Jak znaleźć swoje IP:**
- Windows: `ipconfig` → IPv4 Address
- Mac/Linux: `ifconfig` → inet
- Dla emulatora: użyj `10.0.2.2`

### 3. Zbuduj Projekt

```bash
./gradlew build
```

### 4. Uruchom Aplikację

1. Podłącz terminal Zebra lub użyj emulatora
2. Kliknij **Run** w Android Studio
3. Zaloguj się do aplikacji
4. Wybierz **Wyślij Wysyłkę**

### 5. Testuj Funkcję

#### Scenariusz 1: Happy Path

1. Zeskanuj kod wysyłki (np. `SH123`)
2. Aplikacja pobierze listę palet
3. Zeskanuj wszystkie palety
4. Kliknij **Wyślij**
5. Potwierdzenie → powrót do menu

#### Scenariusz 2: Brakujące Palety

1. Zeskanuj kod wysyłki z `allReceived: false`
2. Aplikacja wyświetli listę brakujących palet
3. Nie można kontynuować

#### Scenariusz 3: Błędne Skany

1. Zeskanuj paletę która już była zeskanowana → komunikat "Już zeskanowana"
2. Zeskanuj paletę spoza wysyłki → komunikat "Nie należy do wysyłki"

## Struktura Nowych Plików

```
📁 app/src/main/java/com/warehouse/mobile/
├── 📁 data/
│   ├── 📁 remote/
│   │   ├── 📁 api/
│   │   │   └── 📄 ShipmentApiService.kt          ✨ NOWY
│   │   └── 📁 dto/
│   │       └── 📄 ShipmentDto.kt                 ✨ NOWY
│   ├── 📁 repository/
│   │   └── 📄 ShipmentRepositoryImpl.kt          ✨ NOWY
│   └── 📁 mapper/
│       └── 📄 ShipmentMapper.kt                  ✨ NOWY
├── 📁 domain/
│   ├── 📁 model/
│   │   └── 📄 Shipment.kt                        ✨ NOWY
│   ├── 📁 repository/
│   │   └── 📄 ShipmentRepository.kt              ✨ NOWY
│   └── 📁 usecase/
│       └── 📁 shipment/
│           ├── 📄 GetShipmentUseCase.kt          ✨ NOWY
│           └── 📄 ConfirmShipmentUseCase.kt      ✨ NOWY
├── 📁 presentation/
│   └── 📁 screens/
│       └── 📁 shipment/
│           ├── 📄 SendShipmentScreen.kt          🔄 ZAKTUALIZOWANY
│           ├── 📄 SendShipmentViewModel.kt       ✨ NOWY
│           ├── 📄 ShipmentScanScreen.kt          ✨ NOWY
│           └── 📄 ShipmentScanViewModel.kt       ✨ NOWY
└── 📁 util/
    ├── 📄 FeedbackManager.kt                     ✨ NOWY
    └── 📄 Result.kt                              ✨ NOWY

📁 app/src/test/java/com/warehouse/mobile/
├── 📁 domain/usecase/shipment/
│   └── 📄 GetShipmentUseCaseTest.kt              ✨ NOWY
└── 📁 presentation/screens/shipment/
    └── 📄 ShipmentScanViewModelTest.kt           ✨ NOWY

📁 Dokumentacja/
├── 📄 SHIPMENT_SCAN_FEATURE.md                   ✨ NOWY
├── 📄 ZEBRA_DATAWEDGE_SETUP.md                   ✨ NOWY
└── 📄 QUICK_START.md                             ✨ NOWY (ten plik)
```

## Kluczowe Komponenty

### 1. ShipmentScanViewModel
**Lokalizacja:** `presentation/screens/shipment/ShipmentScanViewModel.kt`

**Odpowiedzialność:**
- Zarządzanie stanem UI
- Obsługa skanów z DataWedge
- Walidacja palet
- Komunikacja z backend

**Kluczowe metody:**
```kotlin
fun loadShipment(shipmentCode: String)
fun confirmShipment()
suspend fun observeScanForShipmentCode(onScan: (String) -> Unit)
```

### 2. ShipmentScanScreen
**Lokalizacja:** `presentation/screens/shipment/ShipmentScanScreen.kt`

**UI Components:**
- Header z kodem wysyłki i progressem
- Banner z wynikiem skanu (auto-hide po 2s)
- Lista palet z statusem
- Przycisk "Wyślij" (conditional)

### 3. FeedbackManager
**Lokalizacja:** `util/FeedbackManager.kt`

**Funkcje:**
```kotlin
suspend fun success()  // Beep + wibracja (sukces)
suspend fun error()    // Beep + wibracja (błąd)
```

### 4. DataWedgeManager
**Lokalizacja:** `data/scanner/DataWedgeManager.kt` (już istniał)

**Funkcje:**
```kotlin
fun observeScans(): Flow<ScanResult>
```

## API Endpoints

### GET /api/shipments/{shipmentCode}
Pobiera szczegóły wysyłki.

**Przykładowy Response:**
```json
{
  "shipmentCode": "SH123",
  "allReceived": true,
  "pallets": [
    {"id": "P1", "barcode": "PALLET001"},
    {"id": "P2", "barcode": "PALLET002"}
  ]
}
```

### POST /api/shipments/confirm
Potwierdza wysyłkę.

**Przykładowy Request:**
```json
{
  "shipmentCode": "SH123",
  "scannedPallets": ["PALLET001", "PALLET002"]
}
```

## Testowanie

### Unit Tests

```bash
# Uruchom wszystkie testy
./gradlew test

# Uruchom tylko testy shipment
./gradlew test --tests "*shipment*"
```

### Manual Testing

#### Test 1: Symulacja Skanu (ADB)

```bash
# Skan kodu wysyłki
adb shell am broadcast -a com.warehouse.mobile.SCAN --es SCAN_DATA "SH123"

# Skan palety
adb shell am broadcast -a com.warehouse.mobile.SCAN --es SCAN_DATA "PALLET001"
```

#### Test 2: Sprawdź Logi

```bash
# Wszystkie logi aplikacji
adb logcat | grep "Warehouse"

# Tylko DataWedge
adb logcat | grep "DataWedge"

# Tylko network
adb logcat | grep "OkHttp"
```

## Debugging

### Włącz Verbose Logging

Logi są już skonfigurowane przez Timber. Sprawdź w Logcat:

```
D/ShipmentScanViewModel: Loading shipment: SH123
D/DataWedge: Scan received - Data: PALLET001
D/FeedbackManager: Playing success beep
```

### Common Issues

**Problem:** Skaner nie działa  
**Fix:** Sprawdź DataWedge configuration (zobacz `ZEBRA_DATAWEDGE_SETUP.md`)

**Problem:** Network error  
**Fix:** Sprawdź BASE_URL w `NetworkModule.kt`

**Problem:** Duplikaty skanów  
**Fix:** Zwiększ debounce w `observeScans().debounce(300)`

## Nawigacja

### Flow Nawigacji

```
Main Screen
    ↓
Send Shipment Screen (skan kodu wysyłki)
    ↓
Shipment Scan Screen (skan palet)
    ↓
Confirmation Screen (2s)
    ↓
Main Screen
```

### Dodane Routes

```kotlin
// Screen.kt
object ShipmentScan : Screen("shipment_scan/{shipmentCode}") {
    fun createRoute(shipmentCode: String) = "shipment_scan/$shipmentCode"
}
```

## Hilt DI Configuration

### NetworkModule
```kotlin
@Provides
@Singleton
fun provideShipmentApiService(retrofit: Retrofit): ShipmentApiService
```

### DataModule
```kotlin
@Provides
@Singleton
fun provideShipmentRepository(
    shipmentApiService: ShipmentApiService
): ShipmentRepository
```

## Permissions

Dodane w `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.VIBRATE" />
```

## Next Steps

### 1. Konfiguruj Backend
- Upewnij się że endpointy są dostępne
- Przetestuj z Postman/curl

### 2. Konfiguruj DataWedge
- Automatyczna konfiguracja powinna działać
- Jeśli nie, zobacz `ZEBRA_DATAWEDGE_SETUP.md`

### 3. Testuj na Urządzeniu
- Zainstaluj na terminalu Zebra
- Przetestuj wszystkie scenariusze

### 4. Opcjonalne Ulepszenia
- Dodaj offline mode
- Dodaj historię skanów
- Dodaj eksport raportów

## Przydatne Komendy

```bash
# Build APK
./gradlew assembleDebug

# Install na urządzenie
adb install app/build/outputs/apk/debug/app-debug.apk

# Clear app data
adb shell pm clear com.warehouse.mobile

# Sprawdź wersję aplikacji
adb shell dumpsys package com.warehouse.mobile | grep versionName

# Restart aplikacji
adb shell am force-stop com.warehouse.mobile
adb shell am start -n com.warehouse.mobile/.MainActivity
```

## Resources

- 📖 **Pełna dokumentacja:** `SHIPMENT_SCAN_FEATURE.md`
- 🔧 **Konfiguracja DataWedge:** `ZEBRA_DATAWEDGE_SETUP.md`
- 🏗️ **Architektura:** Clean Architecture + MVVM
- 🧪 **Testy:** `app/src/test/`

## Checklist przed Deploymentem

- [ ] BASE_URL ustawiony na production
- [ ] DataWedge skonfigurowany
- [ ] Wszystkie testy przechodzą
- [ ] Przetestowano na fizycznym urządzeniu Zebra
- [ ] Przetestowano wszystkie scenariusze (happy path + error cases)
- [ ] Sprawdzono logi (brak błędów)
- [ ] Przetestowano rotację ekranu
- [ ] Przetestowano przy słabym połączeniu sieciowym

## Support

Jeśli masz problemy:
1. Sprawdź logi: `adb logcat`
2. Przeczytaj dokumentację: `SHIPMENT_SCAN_FEATURE.md`
3. Sprawdź konfigurację DataWedge: `ZEBRA_DATAWEDGE_SETUP.md`
4. Skontaktuj się z zespołem

---

**Happy Coding! 🚀**
