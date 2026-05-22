# Warehouse Mobile - Aplikacja Magazynowa Android

## Przegląd Projektu

Produkcyjna aplikacja mobilna dla magazynu zintegrowana z systemem ERP opartym o Play Framework 2.8.

### Stack Technologiczny

**Android:**
- Kotlin
- Jetpack Compose (Material 3)
- MVVM Architecture
- Clean Architecture (Domain/Data/Presentation)
- Hilt Dependency Injection
- Retrofit + OkHttp
- Kotlin Coroutines + Flow
- EncryptedSharedPreferences
- Room Database (przygotowane na offline)

**Backend:**
- Play Framework 2.8
- Java 11
- MySQL
- JWT Authentication (Auth0 java-jwt)

## Architektura

### Package Structure

```
com.warehouse.mobile/
├── di/                          # Dependency Injection (Hilt)
├── data/
│   ├── remote/                  # API, DTOs, Interceptors
│   ├── local/                   # TokenManager, Room (future)
│   ├── repository/              # Repository Implementations
│   └── mapper/                  # DTO ↔ Domain Mappers
├── domain/
│   ├── model/                   # Domain Models (User, AuthToken, Result)
│   ├── repository/              # Repository Interfaces
│   └── usecase/                 # Use Cases (Business Logic)
└── presentation/
    ├── screens/                 # UI Screens (Login, Main, etc.)
    ├── navigation/              # Navigation Graph
    └── theme/                   # Material 3 Theme
```

### Warstwy Architektury

1. **Presentation Layer** - Jetpack Compose UI + ViewModels
2. **Domain Layer** - Use Cases + Domain Models + Repository Interfaces
3. **Data Layer** - Repository Implementations + Remote/Local Data Sources

## Konfiguracja Projektu

### 1. Wymagania

- Android Studio Hedgehog | 2023.1.1 lub nowszy
- JDK 11
- Android SDK 24+ (target 34)
- Gradle 8.0+

### 2. Konfiguracja Backend URL

Edytuj `NetworkModule.kt` i zmień `BASE_URL`:

```kotlin
// app/src/main/java/com/warehouse/mobile/di/NetworkModule.kt
private const val BASE_URL = "https://your-erp-domain.com/"
```

### 3. Build & Run

```bash
# Sync Gradle
./gradlew clean build

# Run on device/emulator
./gradlew installDebug
```

## Funkcjonalności MVP

### ✅ Zaimplementowane

1. **Logowanie**
   - Ekran logowania z walidacją
   - JWT Authentication (Access + Refresh Token)
   - Bezpieczne przechowywanie tokenów (EncryptedSharedPreferences)
   - Automatyczne przejście do Main Screen
   - Obsługa błędów

2. **Main Screen**
   - Wyświetlanie informacji o użytkowniku
   - 2 główne funkcje:
     - "Receive Pallet" (placeholder)
     - "Send Shipment" (placeholder)
   - Logout

3. **Infrastruktura**
   - JWT token management z auto-refresh
   - Network interceptors (Auth + Error handling)
   - Repository pattern
   - Clean Architecture
   - Hilt DI
   - Timber logging

### 🚧 Do Implementacji

1. **Receive Pallet Screen**
   - Skanowanie kodu palety (DataWedge)
   - Wybór lokalizacji
   - Potwierdzenie przyjęcia

2. **Send Shipment Screen**
   - Skanowanie kodu wysyłki
   - Skanowanie palet
   - Potwierdzenie wysłania

3. **Offline Support**
   - Room database
   - Offline queue
   - Sync mechanism

4. **DataWedge Integration**
   - Konfiguracja profilu
   - Intent handling
   - Barcode scanning

## API Endpoints

### Authentication

```
POST   /api/mobile/v1/auth/login
POST   /api/mobile/v1/auth/refresh
POST   /api/mobile/v1/auth/logout
GET    /api/mobile/v1/auth/me
```

### Warehouse Operations

```
POST   /api/mobile/v1/warehouse/pallet/receive
POST   /api/mobile/v1/warehouse/shipment/send
```

Szczegóły API w pliku `BACKEND_IMPLEMENTATION_PROMPT.md`

## Bezpieczeństwo

### Implementowane Mechanizmy

1. **JWT Authentication**
   - Access token (15 min)
   - Refresh token (7 dni)
   - Automatic token refresh

2. **Secure Storage**
   - EncryptedSharedPreferences (AES256)
   - Tokens nigdy w plain text

3. **Network Security**
   - HTTPS only (enforced)
   - Certificate pinning (recommended for production)
   - Request/Response logging only in DEBUG

4. **Error Handling**
   - Typed exceptions (AppException)
   - Safe error messages dla użytkownika
   - Detailed logging dla debugowania

## Testing

### Unit Tests

```bash
./gradlew test
```

### Instrumentation Tests

```bash
./gradlew connectedAndroidTest
```

### Test Coverage

- Repository implementations
- Use Cases
- ViewModels
- Mappers

## Deployment

### Debug Build

```bash
./gradlew assembleDebug
```

### Release Build

1. Skonfiguruj signing config w `app/build.gradle.kts`
2. Ustaw `BASE_URL` na produkcyjny
3. Build:

```bash
./gradlew assembleRelease
```

### ProGuard/R8

Release build używa R8 z minification i shrinking.
Reguły w `app/proguard-rules.pro`

## Konfiguracja Zebra TC22

### DataWedge Profile

1. Otwórz DataWedge na urządzeniu
2. Utwórz nowy profil: "WarehouseMobile"
3. Skonfiguruj:
   - **Profile enabled:** Yes
   - **Associated apps:** com.warehouse.mobile
   - **Intent Output:**
     - Intent action: `com.warehouse.mobile.SCAN`
     - Intent category: Default
     - Intent delivery: Broadcast

### Testowanie Skanowania

```kotlin
// W przyszłości - przykład obsługi
registerReceiver(object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scannedData = intent.getStringExtra("com.symbol.datawedge.data_string")
        // Handle scanned barcode
    }
}, IntentFilter("com.warehouse.mobile.SCAN"))
```

## Troubleshooting

### Problem: "Unable to resolve dependency"

```bash
./gradlew clean
./gradlew --refresh-dependencies
```

### Problem: "Duplicate class found"

Sprawdź `app/build.gradle.kts` - możliwe konflikty dependencies.

### Problem: "Network error" w aplikacji

1. Sprawdź `BASE_URL` w `NetworkModule.kt`
2. Sprawdź czy backend działa
3. Sprawdź logi Timber w Logcat

### Problem: "Unauthorized" po logowaniu

1. Sprawdź czy JWT secret jest taki sam na backend i mobile
2. Sprawdź czy token jest poprawnie zapisywany
3. Sprawdź logi w `AuthInterceptor`

## Roadmap

### Faza 1 (MVP) ✅
- [x] Architektura projektu
- [x] Logowanie + JWT
- [x] Main screen
- [x] Placeholder screens

### Faza 2 (Q2 2024)
- [ ] DataWedge integration
- [ ] Receive Pallet - pełna implementacja
- [ ] Send Shipment - pełna implementacja
- [ ] Error handling improvements

### Faza 3 (Q3 2024)
- [ ] Offline support (Room)
- [ ] Sync mechanism
- [ ] Offline queue
- [ ] Conflict resolution

### Faza 4 (Q4 2024)
- [ ] Inwentaryzacja
- [ ] Kompletacja
- [ ] Przesunięcia magazynowe
- [ ] Raporty

## Kontakt & Support

Dla pytań technicznych:
- Sprawdź dokumentację w `docs/`
- Zobacz `BACKEND_IMPLEMENTATION_PROMPT.md` dla backend
- Sprawdź issues w projekcie

## Licencja

Proprietary - Internal Use Only
