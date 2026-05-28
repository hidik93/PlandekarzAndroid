# Konfiguracja Zebra DataWedge - Instrukcja

## Przegląd

DataWedge to aplikacja Zebra Technologies, która umożliwia przechwytywanie danych ze skanerów kodów kreskowych i przekazywanie ich do aplikacji Android.

## Automatyczna Konfiguracja

Aplikacja **automatycznie konfiguruje DataWedge** przy pierwszym uruchomieniu. Nie musisz nic robić ręcznie!

### Jak to działa?

Klasa `DataWedgeManager` wysyła broadcast intents do DataWedge, które:
1. Tworzą profil `WarehouseMobile`
2. Konfigurują skaner
3. Ustawiają output na broadcast intent
4. Przypisują profil do aplikacji

## Ręczna Konfiguracja (opcjonalna)

Jeśli automatyczna konfiguracja nie działa, wykonaj poniższe kroki ręcznie.

### Krok 1: Otwórz DataWedge

1. Na terminalu Zebra, otwórz **drawer** aplikacji
2. Znajdź i uruchom aplikację **DataWedge**

### Krok 2: Utwórz Nowy Profil

1. Kliknij ikonę **menu** (3 kropki) w prawym górnym rogu
2. Wybierz **New Profile**
3. Nazwa profilu: `WarehouseMobile`
4. Kliknij **OK**

### Krok 3: Skonfiguruj Associated Apps

1. Wybierz profil `WarehouseMobile`
2. Kliknij **Associated apps**
3. Kliknij **menu** → **New app/activity**
4. Wybierz z listy:
   - **Package:** `com.warehouse.mobile`
   - **Activity:** `*` (gwiazdka - wszystkie aktywności)
5. Kliknij **OK**

### Krok 4: Skonfiguruj Barcode Input

1. Wróć do profilu `WarehouseMobile`
2. Kliknij **Barcode input**
3. Upewnij się że:
   - **Enabled:** ✓ (zaznaczone)
   - **Scanner selection:** `Auto` lub wybierz konkretny skaner
   - **Scanner input enabled:** ✓

### Krok 5: Skonfiguruj Intent Output

1. Wróć do profilu `WarehouseMobile`
2. Kliknij **Intent output**
3. Ustaw:
   - **Enabled:** ✓
   - **Intent action:** `com.warehouse.mobile.SCAN`
   - **Intent category:** (zostaw puste)
   - **Intent delivery:** `Broadcast intent` (0)

### Krok 6: Konfiguracja Intent Output - Advanced

1. W **Intent output**, przewiń w dół do sekcji **Advanced data formatting**
2. Możesz zostawić domyślne ustawienia lub dostosować:
   - **Send data:** ✓
   - **Send hex data:** (opcjonalnie)
   - **Send timestamp:** (opcjonalnie)

### Krok 7: Zapisz i Aktywuj

1. Wciśnij przycisk **Back** aby wrócić do listy profili
2. Upewnij się że profil `WarehouseMobile` jest **aktywny** (zielony switch)
3. Zamknij DataWedge

## Weryfikacja Konfiguracji

### Test 1: Sprawdź Profil

1. Otwórz DataWedge
2. Znajdź profil `WarehouseMobile`
3. Sprawdź czy jest aktywny (zielony)
4. Sprawdź czy aplikacja jest przypisana

### Test 2: Test w Aplikacji

1. Uruchom aplikację Warehouse Mobile
2. Zaloguj się
3. Przejdź do **Wyślij Wysyłkę**
4. Zeskanuj dowolny kod kreskowy
5. Sprawdź logi w Android Studio:
   ```
   adb logcat | grep DataWedge
   ```

Powinieneś zobaczyć:
```
D/DataWedge: Broadcast received - Action: com.warehouse.mobile.SCAN
D/DataWedge: Scan received - Data: [zeskanowany kod], Type: CODE128, Source: SCANNER
```

## Struktura Intent

DataWedge wysyła broadcast intent z następującymi extras:

### Custom Format (preferowany)
```
Action: com.warehouse.mobile.SCAN
Extras:
  - SCAN_DATA: String (zeskanowany kod)
  - LABEL_TYPE: String (typ kodu, np. CODE128, QR_CODE)
  - SCAN_SOURCE: String (źródło, np. SCANNER, CAMERA)
```

### Default Zebra Format (fallback)
```
Action: com.symbol.datawedge.api.RESULT_ACTION
Extras:
  - com.symbol.datawedge.data_string: String
  - com.symbol.datawedge.label_type: String
  - com.symbol.datawedge.source: String
```

Aplikacja obsługuje **oba formaty** automatycznie.

## Typy Kodów Kreskowych

DataWedge domyślnie obsługuje:
- **CODE128** - najpopularniejszy w magazynach
- **CODE39**
- **EAN-13** / **EAN-8**
- **UPC-A** / **UPC-E**
- **QR Code**
- **Data Matrix**
- **PDF417**
- I wiele innych...

### Włączanie/Wyłączanie Typów

1. W profilu `WarehouseMobile`
2. Kliknij **Barcode input**
3. Kliknij **Decoder params**
4. Zaznacz/odznacz typy kodów według potrzeb

## Zaawansowana Konfiguracja

### Zmiana Dźwięku Skanera

1. W profilu → **Barcode input**
2. Kliknij **Reader params**
3. Znajdź **Beep**:
   - **Audio feedback mode:** wybierz tryb
   - **Beep volume:** ustaw głośność

### Wibracje przy Skanie

1. W profilu → **Barcode input**
2. Kliknij **Reader params**
3. Znajdź **Vibrate**:
   - **Vibration feedback:** ✓
   - **Vibration duration:** ustaw czas (ms)

### Timeout Skanowania

1. W profilu → **Barcode input**
2. Kliknij **Reader params**
3. **Aim timer:** czas przed automatycznym skanem (ms)
4. **Same symbol timeout:** czas przed ponownym skanem tego samego kodu (ms)

## Troubleshooting

### Problem: Skaner nie reaguje

**Możliwe przyczyny:**
1. Profil nie jest aktywny
2. Aplikacja nie jest przypisana do profilu
3. Barcode input jest wyłączony
4. Skaner jest używany przez inną aplikację

**Rozwiązanie:**
1. Sprawdź czy profil `WarehouseMobile` jest zielony (aktywny)
2. Sprawdź **Associated apps**
3. Sprawdź czy **Barcode input** jest enabled
4. Zamknij inne aplikacje używające skanera
5. Zrestartuj terminal Zebra

### Problem: Aplikacja nie otrzymuje skanów

**Możliwe przyczyny:**
1. Nieprawidłowy Intent action
2. Intent delivery ustawiony na StartActivity zamiast Broadcast
3. Aplikacja nie nasłuchuje broadcastów

**Rozwiązanie:**
1. Sprawdź Intent action: `com.warehouse.mobile.SCAN`
2. Zmień Intent delivery na **Broadcast intent (0)**
3. Sprawdź logi:
   ```bash
   adb logcat | grep -E "DataWedge|Broadcast"
   ```

### Problem: Duplikaty skanów

**Możliwe przyczyny:**
1. Same symbol timeout jest za krótki
2. Brak debounce w aplikacji

**Rozwiązanie:**
1. Zwiększ **Same symbol timeout** w DataWedge (np. 1000ms)
2. Aplikacja już ma debounce 300ms

### Problem: Skaner skanuje zbyt wolno

**Rozwiązanie:**
1. Zmniejsz **Aim timer**
2. Włącz **Picklist mode** (dla wielu kodów blisko siebie)
3. Zwiększ **Illumination** w słabym oświetleniu

### Problem: Skaner nie skanuje niektórych kodów

**Rozwiązanie:**
1. Sprawdź czy typ kodu jest włączony w **Decoder params**
2. Sprawdź jakość kodu kreskowego
3. Wyczyść obiektyw skanera
4. Zwiększ **Illumination**

## Testowanie bez Terminala Zebra

Dla celów deweloperskich możesz symulować skany:

### Metoda 1: ADB Command

```bash
adb shell am broadcast -a com.warehouse.mobile.SCAN --es SCAN_DATA "SH123" --es LABEL_TYPE "CODE128" --es SCAN_SOURCE "TEST"
```

### Metoda 2: Test Button w Aplikacji (do dodania)

Możesz dodać debug button w aplikacji:

```kotlin
// W SendShipmentScreen lub ShipmentScanScreen
if (BuildConfig.DEBUG) {
    Button(onClick = {
        val intent = Intent("com.warehouse.mobile.SCAN").apply {
            putExtra("SCAN_DATA", "TEST123")
            putExtra("LABEL_TYPE", "CODE128")
            putExtra("SCAN_SOURCE", "DEBUG")
        }
        context.sendBroadcast(intent)
    }) {
        Text("Test Scan")
    }
}
```

## Eksport/Import Profilu

### Eksport Profilu

1. W DataWedge, wybierz profil `WarehouseMobile`
2. Menu → **Export**
3. Wybierz lokalizację (np. SD card)
4. Plik zostanie zapisany jako `WarehouseMobile.db`

### Import Profilu

1. Skopiuj plik `.db` na urządzenie
2. W DataWedge, menu → **Import**
3. Wybierz plik
4. Profil zostanie zaimportowany

## Backup Konfiguracji

### Ręczny Backup

Zapisz poniższe ustawienia w dokumentacji projektu:

```
Profile Name: WarehouseMobile
Associated Apps: com.warehouse.mobile / *
Barcode Input: Enabled
  - Scanner: Auto
Intent Output: Enabled
  - Action: com.warehouse.mobile.SCAN
  - Delivery: Broadcast (0)
```

### Programowy Backup

Aplikacja automatycznie konfiguruje profil przy każdym uruchomieniu, więc backup nie jest konieczny.

## Dokumentacja Zebra

Oficjalna dokumentacja DataWedge:
- [DataWedge User Guide](https://techdocs.zebra.com/datawedge/)
- [DataWedge API](https://techdocs.zebra.com/datawedge/latest/guide/api/)
- [Intent Output Configuration](https://techdocs.zebra.com/datawedge/latest/guide/output/intent/)

## FAQ

**Q: Czy muszę konfigurować DataWedge dla każdej aplikacji?**  
A: Tak, każda aplikacja potrzebuje własnego profilu lub może używać profilu domyślnego.

**Q: Czy mogę używać jednego profilu dla wielu aplikacji?**  
A: Tak, ale nie jest to zalecane. Lepiej mieć dedykowany profil dla każdej aplikacji.

**Q: Co się stanie jeśli usunę profil?**  
A: Aplikacja automatycznie utworzy nowy profil przy następnym uruchomieniu.

**Q: Czy DataWedge działa na wszystkich urządzeniach Zebra?**  
A: Tak, DataWedge jest preinstalowany na wszystkich nowoczesnych terminalach Zebra.

**Q: Czy mogę używać aplikacji bez DataWedge?**  
A: Nie, aplikacja wymaga DataWedge do komunikacji ze skanerem.

---

**Wersja:** 1.0.0  
**Data:** 2026-05-28  
**Kompatybilność:** DataWedge 8.0+
