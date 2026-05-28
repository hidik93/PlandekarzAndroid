# Test - Porównanie Działających i Niedziałających Ekranów

## Sprawdź Logi

Otwórz Logcat w Android Studio i filtruj: `tag:Timber`

## Test 1: Ekran Który DZIAŁA (ReceivePallet)

1. Otwórz "Przyjmij Paletę"
2. Zeskanuj coś
3. **Sprawdź logi - powinny być:**
   ```
   D/Timber: ReceivePalletViewModel initialized
   D/Timber: Starting to observe scans...
   D/Timber: Scan received in ViewModel: [KOD]
   ```

## Test 2: Ekran Który NIE DZIAŁA (SendShipment)

1. Otwórz "Wyślij Wysyłkę"
2. **Sprawdź logi - czy są:**
   ```
   D/Timber: SendShipmentViewModel created
   D/Timber: Starting to observe scans in SendShipmentViewModel...
   ```

3. Zeskanuj coś
4. **Sprawdź logi - czy jest:**
   ```
   D/Timber: SendShipmentViewModel received scan: [KOD]
   ```

## Możliwe Scenariusze:

### Scenariusz A: NIE MA "SendShipmentViewModel created"
**Problem:** ViewModel się nie tworzy  
**Przyczyna:** Problem z Hilt injection lub nawigacją  
**Rozwiązanie:** Sprawdź NavigationGraph

### Scenariusz B: JEST "created" ale NIE MA "Starting to observe"
**Problem:** init{} się nie wykonuje  
**Przyczyna:** Bardzo dziwne - nie powinno się zdarzyć  
**Rozwiązanie:** ???

### Scenariusz C: JEST "Starting to observe" ale NIE MA "received scan"
**Problem:** SharedFlow z DataWedgeManager nie emituje  
**Przyczyna:** Coś blokuje SharedFlow  
**Rozwiązanie:** Problem z DataWedgeManager

### Scenariusz D: JEST "received scan" ale licznik = 0
**Problem:** Screen nie zbiera Flow  
**Przyczyna:** LaunchedEffect nie działa  
**Rozwiązanie:** Problem z Compose

## Co Zrobić

**Wyślij mi WSZYSTKIE logi** które widzisz gdy:
1. Otwierasz "Wyślij Wysyłkę"
2. Skanujesz kod

Skopiuj DOKŁADNIE co widzisz w Logcat!
