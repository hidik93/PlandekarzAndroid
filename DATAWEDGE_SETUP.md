# Konfiguracja DataWedge dla Warehouse Mobile

## Wymagania
- Urządzenie Zebra TC22
- DataWedge zainstalowany (domyślnie na urządzeniach Zebra)

## Konfiguracja Profilu DataWedge

### 1. Otwórz DataWedge
- Znajdź aplikację "DataWedge" w menu aplikacji
- Uruchom DataWedge

### 2. Utwórz Nowy Profil
- Kliknij menu (3 kropki) → "New Profile"
- Nazwa profilu: **WarehouseMobile**

### 3. Konfiguracja Aplikacji (Associated apps)
- Włącz profil dla aplikacji
- Package name: `com.warehouse.mobile.debug` (dla debug) lub `com.warehouse.mobile` (dla release)
- Activity: `*` (wszystkie activity)

### 4. Konfiguracja Barcode Input
- Włącz "Barcode input"
- Enabled: **ON**
- Decoders: Włącz potrzebne (Code 128, QR Code, EAN-13, etc.)

### 5. Konfiguracja Intent Output
**WAŻNE: Wyłącz Keystroke Output!**
- Keystroke output: **OFF**

**Włącz Intent Output:**
- Intent output: **ON**
- Intent action: `com.warehouse.mobile.SCAN`
- Intent category: (puste)
- Intent delivery: **Broadcast intent**

**Intent Output Data:**
- Source: `SCAN_SOURCE`
- Label Type: `LABEL_TYPE`
- Decoded Data: `SCAN_DATA`

### 6. Zapisz Profil
- Kliknij "Back" aby zapisać
- Profil powinien być aktywny gdy aplikacja jest uruchomiona

## Testowanie

### Test 1: Sprawdź czy profil jest aktywny
1. Uruchom aplikację Warehouse Mobile
2. Otwórz DataWedge
3. Sprawdź czy profil "WarehouseMobile" jest aktywny (zielona ikona)

### Test 2: Testuj skanowanie
1. Otwórz ekran "Przyjmij Paletę"
2. Zeskanuj kod kreskowy
3. Wartość powinna pojawić się w polu "Kod Palety"
4. Zeskanuj kolejny kod
5. Wartość powinna pojawić się w polu "Kod Regału"

## Troubleshooting

### Skany nie działają
1. Sprawdź czy profil jest aktywny w DataWedge
2. Sprawdź czy Intent action to dokładnie: `com.warehouse.mobile.SCAN`
3. Sprawdź czy Intent delivery to "Broadcast intent"
4. Sprawdź logi w Logcat: filtr "DataWedgeManager"

### Skany trafiają do klawiatury zamiast do aplikacji
- Wyłącz "Keystroke output" w profilu DataWedge
- Włącz tylko "Intent output"

### Aplikacja nie odbiera skanów
- Sprawdź czy package name w DataWedge zgadza się z aplikacją
- Dla debug build: `com.warehouse.mobile.debug`
- Dla release build: `com.warehouse.mobile`

## Konfiguracja Programowa (Opcjonalna)

DataWedge można też skonfigurować programowo przez Intents.
Kod znajduje się w: `DataWedgeManager.kt`

Broadcast Intent Action: `com.warehouse.mobile.SCAN`
