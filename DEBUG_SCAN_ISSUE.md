# Debug - Problem ze Skanowaniem Kodu Wysyłki

## Problem
Skaner działa (słychać "pik"), ale aplikacja nie przechodzi do następnego ekranu po zeskanowaniu kodu wysyłki.

## Dodane Logi Debugowania

Dodałem szczegółowe logi w następujących miejscach:

### 1. SendShipmentViewModel
```kotlin
- "SendShipmentViewModel created"
- "observeShipmentCodeScans() called - starting to observe scans"
- "SendShipmentViewModel received scan: {data}"
- "SendShipmentViewModel cleared"
```

### 2. SendShipmentScreen
```kotlin
- "SendShipmentScreen LaunchedEffect started"
- "SendShipmentScreen collected shipmentCode: {code}"
- "Navigating to scan screen with code: {code}"
- "Received blank shipment code" (warning)
```

### 3. DataWedgeManager (już istniejące)
```kotlin
- "Broadcast received - Action: {action}"
- "Intent extras: {extras}"
- "Scan received - Data: {data}, Type: {type}, Source: {source}"
- "DataWedge receiver registered for action: {action}"
```

## Jak Debugować

### Krok 1: Zainstaluj Nową Wersję
```bash
./gradlew installDebug
```

### Krok 2: Uruchom Logcat (w Android Studio)
1. Otwórz **Logcat** w Android Studio (dolny panel)
2. Filtruj po: `package:com.warehouse.mobile`
3. Lub użyj filtra: `tag:Timber`

### Krok 3: Testuj Skanowanie
1. Otwórz aplikację
2. Przejdź do "Wyślij Wysyłkę"
3. Zeskanuj kod

### Krok 4: Sprawdź Logi

#### Scenariusz A: DataWedge NIE wysyła broadcastów
**Logi które POWINNY się pojawić:**
```
D/DataWedge: Broadcast received - Action: com.warehouse.mobile.SCAN
D/DataWedge: Scan received - Data: SH123, Type: CODE128, Source: SCANNER
```

**Jeśli NIE widzisz tych logów:**
- DataWedge nie jest skonfigurowany poprawnie
- Zobacz: `ZEBRA_DATAWEDGE_SETUP.md`
- Sprawdź czy profil `WarehouseMobile` jest aktywny
- Sprawdź czy Intent action to `com.warehouse.mobile.SCAN`

#### Scenariusz B: DataWedge wysyła, ale ViewModel nie odbiera
**Logi które POWINNY się pojawić:**
```
D/SendShipmentViewModel: SendShipmentViewModel created
D/SendShipmentViewModel: observeShipmentCodeScans() called - starting to observe scans
D/SendShipmentViewModel: SendShipmentViewModel received scan: SH123
```

**Jeśli widzisz broadcast ale NIE widzisz "received scan":**
- Problem z Flow collection
- BroadcastReceiver może nie być zarejestrowany
- Sprawdź czy aplikacja ma uprawnienia

#### Scenariusz C: ViewModel odbiera, ale Screen nie reaguje
**Logi które POWINNY się pojawić:**
```
D/SendShipmentScreen: SendShipmentScreen LaunchedEffect started
D/SendShipmentScreen: SendShipmentScreen collected shipmentCode: SH123
D/SendShipmentScreen: Navigating to scan screen with code: SH123
```

**Jeśli widzisz "received scan" ale NIE widzisz "collected shipmentCode":**
- Problem z debounce lub Flow transformation
- Problem z LaunchedEffect

**Jeśli widzisz "collected shipmentCode" ale NIE widzisz "Navigating":**
- Kod jest pusty (blank)
- Problem z warunkiem if

**Jeśli widzisz "Navigating" ale ekran się nie zmienia:**
- Problem z nawigacją
- `onNavigateToScan` nie jest poprawnie przekazany
- Sprawdź NavigationGraph

## Możliwe Przyczyny i Rozwiązania

### 1. DataWedge nie jest skonfigurowany
**Rozwiązanie:**
```kotlin
// DataWedgeManager automatycznie konfiguruje przy starcie
// Ale możesz sprawdzić ręcznie w DataWedge app:
// 1. Otwórz DataWedge
// 2. Znajdź profil "WarehouseMobile"
// 3. Sprawdź czy jest aktywny
// 4. Sprawdź Associated Apps: com.warehouse.mobile
// 5. Sprawdź Intent Output: com.warehouse.mobile.SCAN
```

### 2. Aplikacja nie ma uprawnień
**Sprawdź AndroidManifest.xml:**
```xml
<uses-permission android:name="android.permission.VIBRATE" />
```

### 3. Multiple Receivers Problem
Jeśli masz otwarte dwa ekrany (SendShipment i ShipmentScan), mogą kolidować.

**Rozwiązanie:** Upewnij się że wracasz do SendShipment przed skanowaniem.

### 4. Debounce zbyt długi
Obecnie: 300ms

**Jeśli chcesz zmienić:**
```kotlin
// SendShipmentScreen.kt, linia 46
.debounce(300) // zmień na 100 lub 0
```

### 5. Navigation nie działa
**Sprawdź NavigationGraph.kt:**
```kotlin
composable(Screen.SendShipment.route) {
    SendShipmentScreen(
        onNavigateBack = { navController.popBackStack() },
        onNavigateToScan = { shipmentCode ->
            navController.navigate(Screen.ShipmentScan.createRoute(shipmentCode))
        }
    )
}
```

## Test Manualny (bez skanera)

Możesz przetestować nawigację bez skanera używając ADB:

```bash
# Wyślij broadcast intent
adb shell am broadcast -a com.warehouse.mobile.SCAN --es com.symbol.datawedge.data_string "TEST123"
```

Lub dodaj debug button w SendShipmentScreen:

```kotlin
// Dodaj w SendShipmentScreen po Card
if (BuildConfig.DEBUG) {
    Button(
        onClick = { onNavigateToScan("TEST123") },
        modifier = Modifier.padding(top = 16.dp)
    ) {
        Text("TEST: Symuluj skan")
    }
}
```

## Checklist Debugowania

- [ ] Zainstalowano nową wersję z logami
- [ ] Logcat jest otwarty i filtruje po package
- [ ] Zeskanowano kod i sprawdzono logi
- [ ] Sprawdzono czy DataWedge wysyła broadcast
- [ ] Sprawdzono czy ViewModel odbiera scan
- [ ] Sprawdzono czy Screen zbiera Flow
- [ ] Sprawdzono czy nawigacja jest wywoływana
- [ ] Sprawdzono DataWedge configuration
- [ ] Przetestowano z debug buttonem

## Następne Kroki

Po zebraniu logów:
1. Skopiuj logi z Logcat
2. Znajdź gdzie proces się zatrzymuje
3. Zastosuj odpowiednie rozwiązanie z sekcji powyżej

## Kontakt

Jeśli problem nadal występuje, wyślij logi z Logcat pokazujące:
- Moment otwarcia SendShipmentScreen
- Moment skanowania
- 5 sekund po skanowaniu
