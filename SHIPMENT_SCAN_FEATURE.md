# Funkcja Skanowania Wysyłek - Dokumentacja

## Przegląd

Kompletna implementacja funkcji skanowania wysyłek dla terminali Zebra w aplikacji magazynowej.

## Architektura

### Tech Stack
- **Kotlin** - język programowania
- **Jetpack Compose** - nowoczesny UI framework
- **MVVM + Clean Architecture** - wzorce architektoniczne
- **Coroutines + Flow** - asynchroniczne operacje
- **Retrofit** - komunikacja z API
- **Hilt** - Dependency Injection
- **DataWedge** - integracja ze skanerem Zebra

### Struktura Projektu

```
com.warehouse.mobile/
├── data/
│   ├── remote/
│   │   ├── api/
│   │   │   └── ShipmentApiService.kt          # Retrofit API service
│   │   └── dto/
│   │       └── ShipmentDto.kt                 # Data Transfer Objects
│   ├── repository/
│   │   └── ShipmentRepositoryImpl.kt          # Implementacja repository
│   ├── mapper/
│   │   └── ShipmentMapper.kt                  # Mapowanie DTO -> Domain
│   └── scanner/
│       └── DataWedgeManager.kt                # Integracja z DataWedge (już istnieje)
├── domain/
│   ├── model/
│   │   └── Shipment.kt                        # Domain models
│   ├── repository/
│   │   └── ShipmentRepository.kt              # Interface repository
│   └── usecase/
│       └── shipment/
│           ├── GetShipmentUseCase.kt          # Use case pobierania wysyłki
│           └── ConfirmShipmentUseCase.kt      # Use case potwierdzania
├── presentation/
│   ├── screens/
│   │   └── shipment/
│   │       ├── SendShipmentScreen.kt          # Ekran startowy (skan kodu wysyłki)
│   │       ├── ShipmentScanScreen.kt          # Ekran skanowania palet
│   │       └── ShipmentScanViewModel.kt       # ViewModel
│   └── navigation/
│       ├── Screen.kt                          # Definicje ekranów
│       └── NavigationGraph.kt                 # Graf nawigacji
├── util/
│   └── FeedbackManager.kt                     # Dźwięki i wibracje
└── di/
    ├── NetworkModule.kt                       # DI dla Retrofit
    └── DataModule.kt                          # DI dla Repository
```

## Flow Aplikacji

### Krok 1: Skanowanie Kodu Wysyłki

**Ekran:** `SendShipmentScreen`

1. Operator otwiera ekran "Wyślij Wysyłkę"
2. Ekran nasłuchuje skanów z DataWedge
3. Po zeskanowaniu kodu wysyłki → automatyczne przejście do ekranu skanowania palet

### Krok 2: Pobieranie Danych Wysyłki

**API Call:** `GET /api/shipments/{shipmentCode}`

**Response Success (allReceived = true):**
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

**Response Error (allReceived = false):**
```json
{
  "shipmentCode": "SH123",
  "allReceived": false,
  "missingPallets": ["PALLET003", "PALLET004"]
}
```

**Logika:**
- Jeśli `allReceived = false` → wyświetl ekran błędu z listą brakujących palet
- Jeśli `allReceived = true` → przejdź do skanowania palet

### Krok 3: Skanowanie Palet

**Ekran:** `ShipmentScanScreen`

**Funkcjonalność:**
- Wyświetla listę wszystkich palet z wysyłki
- Nasłuchuje skanów z DataWedge (debounce 300ms)
- Automatycznie oznacza zeskanowane palety
- Pokazuje progress bar (X / Y palet)

**Walidacja Skanu:**
1. **Paleta już zeskanowana** → error beep + wibracja + komunikat "Paleta już zeskanowana"
2. **Paleta nie należy do wysyłki** → error beep + wibracja + komunikat "Paleta nie należy do tej wysyłki"
3. **Poprawny skan** → success beep + wibracja + zielone oznaczenie

**UI States:**
- `Initial` - stan początkowy
- `LoadingShipment` - ładowanie danych z API
- `ShipmentNotReady` - brakujące palety
- `Scanning` - aktywne skanowanie
- `Confirming` - wysyłanie potwierdzenia
- `Confirmed` - sukces
- `Error` - błąd

### Krok 4: Potwierdzenie Wysyłki

**Przycisk "Wyślij":**
- Disabled dopóki nie wszystkie palety są zeskanowane
- Enabled gdy `scannedCount == totalCount`

**API Call:** `POST /api/shipments/confirm`

**Request:**
```json
{
  "shipmentCode": "SH123",
  "scannedPallets": ["PALLET001", "PALLET002"]
}
```

**Response:**
```json
{
  "success": true,
  "message": "Shipment confirmed"
}
```

**Po sukcesie:**
- Wyświetl ekran potwierdzenia (2 sekundy)
- Automatyczny powrót do ekranu głównego

## Komponenty

### 1. DataWedgeManager (już istnieje)

Zarządza integracją z Zebra DataWedge:
- Konfiguruje profil DataWedge przy starcie aplikacji
- Nasłuchuje broadcast intents ze skanera
- Emituje Flow z wynikami skanów

### 2. FeedbackManager

Zarządza feedbackiem dla użytkownika:
- `success()` - krótki beep + wibracja (sukces)
- `error()` - długi beep + podwójna wibracja (błąd)

### 3. ShipmentScanViewModel

Główna logika biznesowa:
- Zarządza stanem UI
- Obsługuje skany z DataWedge
- Waliduje palety
- Komunikuje się z use cases

**Kluczowe metody:**
- `loadShipment(shipmentCode)` - pobiera dane wysyłki
- `handleScan(barcode)` - prywatna, waliduje i przetwarza skan
- `confirmShipment()` - wysyła potwierdzenie do backendu
- `observeScanForShipmentCode()` - nasłuchuje skanów dla ekranu startowego

### 4. ShipmentScanScreen

Główny ekran skanowania z:
- Header z kodem wysyłki i progressem
- Banner z wynikiem ostatniego skanu (znika po 2s)
- Lista palet z oznaczeniem statusu
- Przycisk "Wyślij" (conditional enable)

### 5. SendShipmentScreen

Ekran startowy:
- Instrukcja dla operatora
- Nasłuchuje skanów kodu wysyłki
- Automatyczne przekierowanie po skanie

## Konfiguracja DataWedge

### Automatyczna Konfiguracja

Aplikacja automatycznie konfiguruje DataWedge przy starcie (`DataWedgeManager.configureDataWedge()`).

### Ręczna Konfiguracja (opcjonalna)

1. **Otwórz DataWedge** na terminalu Zebra
2. **Utwórz nowy profil:**
   - Nazwa: `WarehouseMobile`
3. **Associated Apps:**
   - Package: `com.warehouse.mobile`
   - Activity: `*` (wszystkie)
4. **Barcode Input:**
   - Enabled: ✓
   - Scanner selection: Auto
5. **Intent Output:**
   - Enabled: ✓
   - Intent action: `com.warehouse.mobile.SCAN`
   - Intent delivery: Broadcast Intent
6. **Zapisz profil**

### Testowanie bez Zebra

Dla celów deweloperskich można symulować skany:
```kotlin
// W DataWedgeManager lub testowym broadcastzie
val intent = Intent("com.warehouse.mobile.SCAN").apply {
    putExtra("com.symbol.datawedge.data_string", "SH123")
    putExtra("com.symbol.datawedge.label_type", "CODE128")
}
context.sendBroadcast(intent)
```

## API Endpoints

### GET /api/shipments/{shipmentCode}

Pobiera szczegóły wysyłki.

**Response 200 OK:**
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

**Response 404 Not Found:**
```json
{
  "error": "Shipment not found"
}
```

### POST /api/shipments/confirm

Potwierdza wysyłkę.

**Request:**
```json
{
  "shipmentCode": "SH123",
  "scannedPallets": ["PALLET001", "PALLET002"]
}
```

**Response 200 OK:**
```json
{
  "success": true,
  "message": "Shipment confirmed successfully"
}
```

**Response 400 Bad Request:**
```json
{
  "success": false,
  "message": "Invalid request"
}
```

## Dependency Injection (Hilt)

### NetworkModule

```kotlin
@Provides
@Singleton
fun provideShipmentApiService(retrofit: Retrofit): ShipmentApiService {
    return retrofit.create(ShipmentApiService::class.java)
}
```

### DataModule

```kotlin
@Provides
@Singleton
fun provideShipmentRepository(
    shipmentApiService: ShipmentApiService
): ShipmentRepository {
    return ShipmentRepositoryImpl(shipmentApiService)
}
```

## Testy

### Unit Tests

**GetShipmentUseCaseTest:**
- Testuje pobieranie wysyłki
- Mockuje repository
- Weryfikuje success i error cases

**ShipmentScanViewModelTest:**
- Testuje wszystkie stany UI
- Mockuje use cases i DataWedgeManager
- Testuje flow skanowania i walidacji

### Uruchomienie Testów

```bash
./gradlew test
```

## Obsługa Błędów

### Network Errors
- Timeout → "Network error"
- 404 → "Shipment not found"
- 401 → "Unauthorized"
- 500 → "Server error"

### Validation Errors
- Duplikat skanu → komunikat + error feedback
- Obca paleta → komunikat + error feedback
- Niekompletna wysyłka → ekran z listą brakujących palet

### State Management
- Wszystkie błędy są obsługiwane przez sealed class `ShipmentScanUiState`
- UI reaguje na zmiany stanu przez `StateFlow`

## Konfiguracja Projektu

### Wymagane Zależności (już dodane)

```kotlin
// Retrofit
implementation("com.squareup.retrofit2:retrofit:2.9.0")
implementation("com.squareup.retrofit2:converter-gson:2.9.0")

// Hilt
implementation("com.google.dagger:hilt-android:2.48")
kapt("com.google.dagger:hilt-compiler:2.48")

// Compose
implementation("androidx.compose.material3:material3")
implementation("androidx.navigation:navigation-compose")

// Testing
testImplementation("io.mockk:mockk:1.13.8")
testImplementation("app.cash.turbine:turbine:1.0.0")
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
```

### AndroidManifest.xml

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.VIBRATE" />
```

## Best Practices

### 1. Debouncing
- Wszystkie skany są debounced (300ms) aby uniknąć duplikatów

### 2. State Management
- Jeden źródło prawdy: `StateFlow` w ViewModelu
- Immutable state objects
- Sealed classes dla różnych stanów

### 3. Error Handling
- Wszystkie błędy są logowane (Timber)
- User-friendly komunikaty błędów
- Graceful degradation

### 4. Clean Architecture
- Separacja warstw (data, domain, presentation)
- Dependency Inversion
- Single Responsibility

### 5. Testing
- Unit testy dla use cases
- ViewModel testy z mockami
- Testowanie wszystkich ścieżek (happy path + error cases)

## Troubleshooting

### Problem: Skaner nie działa

**Rozwiązanie:**
1. Sprawdź czy DataWedge jest zainstalowany
2. Sprawdź logi: `adb logcat | grep DataWedge`
3. Zweryfikuj konfigurację profilu
4. Sprawdź czy aplikacja ma odpowiednie uprawnienia

### Problem: Duplikaty skanów

**Rozwiązanie:**
- Zwiększ debounce time w `observeScans().debounce(300)`

### Problem: Błędy sieciowe

**Rozwiązanie:**
1. Sprawdź BASE_URL w `NetworkModule`
2. Upewnij się że backend jest dostępny
3. Sprawdź logi Retrofit: `adb logcat | grep OkHttp`

### Problem: Aplikacja crashuje przy skanie

**Rozwiązanie:**
1. Sprawdź logi: `adb logcat | grep AndroidRuntime`
2. Upewnij się że wszystkie zależności są wstrzyknięte przez Hilt
3. Sprawdź czy DataWedgeManager jest poprawnie zainicjalizowany

## Roadmap / Przyszłe Ulepszenia

- [ ] Offline mode z lokalnym cache
- [ ] Synchronizacja w tle
- [ ] Historia skanów
- [ ] Eksport raportów
- [ ] Wsparcie dla multiple shipments jednocześnie
- [ ] Skanowanie QR kodów
- [ ] Dark mode
- [ ] Accessibility improvements

## Kontakt / Support

Dla pytań technicznych lub zgłaszania błędów, skontaktuj się z zespołem deweloperskim.

---

**Wersja:** 1.0.0  
**Data:** 2026-05-28  
**Autor:** Warehouse Mobile Team
