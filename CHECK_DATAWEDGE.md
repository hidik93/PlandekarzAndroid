# Sprawdzanie Konfiguracji DataWedge

## Problem
DataWedge odbiera skan (widzisz logi `#DW-SF# Submit Read`), ale **NIE wysyła broadcastu** do aplikacji.

## Sprawdź Logi Aplikacji

W Logcat poszukaj:
```
D/DataWedge: DataWedge receiver registered ONCE for action: com.warehouse.mobile.SCAN
```

**Jeśli NIE widzisz tego loga:**
- Aplikacja nie zarejestrowała receivera
- Problem z Hilt DI lub inicjalizacją

**Jeśli widzisz ten log:**
- Receiver jest zarejestrowany
- Problem jest w DataWedge configuration

## Ręczna Konfiguracja DataWedge

### Krok 1: Otwórz DataWedge na terminalu

1. Drawer → DataWedge
2. Sprawdź czy profil **WarehouseMobile** istnieje
3. Sprawdź czy jest **aktywny** (zielony switch)

### Krok 2: Sprawdź Associated Apps

1. Kliknij profil **WarehouseMobile**
2. Kliknij **Associated apps**
3. Sprawdź czy jest: `com.warehouse.mobile` / `*`

**Jeśli NIE MA:**
1. Menu → New app/activity
2. Wybierz `com.warehouse.mobile`
3. Activity: `*` (gwiazdka)
4. OK

### Krok 3: Sprawdź Intent Output

1. W profilu **WarehouseMobile**
2. Kliknij **Intent output**
3. Sprawdź:
   - **Enabled:** ✓ (musi być zaznaczone!)
   - **Intent action:** `com.warehouse.mobile.SCAN`
   - **Intent delivery:** `Broadcast intent (0)`

**Jeśli jest źle skonfigurowane:**
1. Zaznacz **Enabled**
2. Wpisz **Intent action:** `com.warehouse.mobile.SCAN`
3. Wybierz **Intent delivery:** `Broadcast intent (0)`
4. Zapisz (Back button)

### Krok 4: Sprawdź Barcode Input

1. W profilu **WarehouseMobile**
2. Kliknij **Barcode input**
3. Sprawdź:
   - **Enabled:** ✓
   - **Scanner selection:** Auto

### Krok 5: Wyłącz Inne Profile

DataWedge może używać innego profilu!

1. Wróć do listy profili
2. Sprawdź który profil jest **aktywny** (zielony)
3. Jeśli aktywny jest **Profile0** lub inny:
   - Wyłącz go (switch na OFF)
   - Włącz **WarehouseMobile** (switch na ON)

## Test Ręczny - Wyślij Broadcast z ADB

Możesz przetestować czy aplikacja odbiera broadcasty:

```bash
# Test 1: Custom action
adb shell am broadcast -a com.warehouse.mobile.SCAN --es com.symbol.datawedge.data_string "TEST123"

# Test 2: Default action
adb shell am broadcast -a com.symbol.datawedge.api.RESULT_ACTION --es com.symbol.datawedge.data_string "TEST456"
```

**Sprawdź logi:**
```
D/DataWedge: Broadcast received - Action: com.warehouse.mobile.SCAN
D/DataWedge: Scan received - Data: TEST123
```

**Jeśli widzisz te logi:**
- Aplikacja działa poprawnie
- Problem jest tylko w DataWedge configuration

**Jeśli NIE widzisz:**
- Problem z BroadcastReceiver
- Sprawdź AndroidManifest permissions

## Alternatywne Rozwiązanie - Użyj Profilu Domyślnego

Jeśli nie możesz skonfigurować custom profilu:

### Opcja A: Użyj Profile0 (domyślny)

1. Otwórz DataWedge
2. Wybierz **Profile0**
3. Skonfiguruj Intent Output:
   - Enabled: ✓
   - Intent action: `com.warehouse.mobile.SCAN`
   - Intent delivery: Broadcast (0)

### Opcja B: Zmień aplikację aby używała domyślnego action

W `DataWedgeManager.kt` zmień:
```kotlin
private const val DATAWEDGE_SCAN_ACTION = "com.symbol.datawedge.api.RESULT_ACTION"
```

I usuń custom configuration w `configureDataWedge()`.

## Debug - Sprawdź Wszystkie Broadcasty

Możesz zmodyfikować receiver aby logował **wszystkie** broadcasty:

W `DataWedgeManager.kt`, w `registerReceiver()`:
```kotlin
receiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        Timber.d("=== ANY BROADCAST RECEIVED ===")
        Timber.d("Action: ${intent?.action}")
        Timber.d("All extras: ${intent?.extras?.keySet()?.joinToString()}")
        intent?.extras?.keySet()?.forEach { key ->
            Timber.d("  $key = ${intent.extras?.get(key)}")
        }
        
        // ... reszta kodu
    }
}
```

I w `IntentFilter` dodaj więcej akcji:
```kotlin
val filter = IntentFilter().apply {
    addAction(DATAWEDGE_SCAN_ACTION)
    addAction("com.symbol.datawedge.api.RESULT_ACTION")
    addAction("com.symbol.datawedge.api.NOTIFICATION_ACTION")
    addAction("com.symbol.datawedge.data") // dodatkowe
    addAction("android.intent.action.DECODE_DATA") // dodatkowe
}
```

## Checklist

- [ ] Sprawdziłem logi - receiver jest zarejestrowany
- [ ] Profil WarehouseMobile istnieje w DataWedge
- [ ] Profil WarehouseMobile jest aktywny (zielony)
- [ ] Associated apps zawiera com.warehouse.mobile
- [ ] Intent Output jest Enabled
- [ ] Intent action to com.warehouse.mobile.SCAN
- [ ] Intent delivery to Broadcast (0)
- [ ] Barcode Input jest Enabled
- [ ] Inne profile są wyłączone
- [ ] Test z ADB działa
- [ ] Inne funkcje skanowania w aplikacji działają

## Jeśli Nic Nie Pomaga

Spróbuj **zresetować DataWedge**:

1. DataWedge → Menu → Settings
2. Restore DataWedge to factory settings
3. Uruchom aplikację ponownie (automatyczna konfiguracja)
4. Lub skonfiguruj ręcznie według kroków powyżej

## Kontakt

Jeśli problem nadal występuje, wyślij:
1. Screenshot listy profili w DataWedge
2. Screenshot konfiguracji profilu WarehouseMobile
3. Logi z Logcat (filtr: `tag:DataWedge OR tag:Timber`)
