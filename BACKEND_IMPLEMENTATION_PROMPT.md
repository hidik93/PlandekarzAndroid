# Backend Implementation Prompt - Play Framework 2.8 + Java 11

## Context
Implementujesz REST API dla aplikacji mobilnej magazynowej w istniejącym systemie ERP opartym o Play Framework 2.8, Java 11 i MySQL.

## Wymagania

### 1. JWT Authentication Library
Dodaj do `build.sbt`:
```scala
libraryDependencies ++= Seq(
  "com.auth0" % "java-jwt" % "4.4.0"
)
```

### 2. Struktura Bazy Danych

Utwórz nowe tabele w MySQL:

```sql
-- Tabela refresh tokenów
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user_entity(id) ON DELETE CASCADE,
    INDEX idx_token (token),
    INDEX idx_user_id (user_id),
    INDEX idx_expires_at (expires_at)
);

-- Opcjonalnie: tabela audit logów dla mobile API
CREATE TABLE mobile_api_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    endpoint VARCHAR(255),
    method VARCHAR(10),
    status_code INT,
    request_body TEXT,
    response_body TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user_entity(id) ON DELETE SET NULL,
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
);
```

### 3. Struktura Pakietów

Utwórz następującą strukturę w projekcie Play:

```
app/
├── controllers/
│   └── mobile/
│       └── v1/
│           ├── AuthController.java
│           └── WarehouseController.java
├── models/
│   └── mobile/
│       ├── RefreshToken.java
│       └── dto/
│           ├── LoginRequest.java
│           ├── LoginResponse.java
│           ├── RefreshTokenRequest.java
│           ├── RefreshTokenResponse.java
│           ├── UserResponse.java
│           └── ErrorResponse.java
├── services/
│   └── mobile/
│       ├── JwtService.java
│       ├── AuthService.java
│       └── WarehouseService.java
└── security/
    └── mobile/
        ├── Secured.java (Action dla JWT verification)
        └── JwtAuthenticator.java
```

### 4. Implementacja JWT Service

**JwtService.java:**
```java
package services.mobile;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import models.UserEntity;
import play.Configuration;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Singleton
public class JwtService {
    
    private final String secret;
    private final long accessTokenExpirationSeconds;
    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    @Inject
    public JwtService(Configuration config) {
        this.secret = config.getString("jwt.secret", "CHANGE_THIS_SECRET_IN_PRODUCTION");
        this.accessTokenExpirationSeconds = config.getLong("jwt.accessTokenExpiration", 900L); // 15 min
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm).build();
    }

    public String generateAccessToken(UserEntity user, List<String> roles) {
        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(accessTokenExpirationSeconds);

        return JWT.create()
                .withSubject(String.valueOf(user.getId()))
                .withClaim("username", user.getUsername())
                .withClaim("roles", roles)
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expiration))
                .sign(algorithm);
    }

    public DecodedJWT verifyToken(String token) throws JWTVerificationException {
        return verifier.verify(token);
    }

    public Long getUserIdFromToken(String token) {
        DecodedJWT jwt = verifyToken(token);
        return Long.parseLong(jwt.getSubject());
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }
}
```

### 5. Implementacja RefreshToken Model

**RefreshToken.java:**
```java
package models.mobile;

import io.ebean.Model;
import models.UserEntity;

import javax.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken extends Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private Boolean revoked = false;

    @Column(name = "created_at")
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public static RefreshToken create(UserEntity user, int daysValid) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.user = user;
        refreshToken.token = UUID.randomUUID().toString();
        refreshToken.expiresAt = Instant.now().plusSeconds(daysValid * 24 * 60 * 60);
        refreshToken.revoked = false;
        return refreshToken;
    }

    public boolean isValid() {
        return !revoked && expiresAt.isAfter(Instant.now());
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public UserEntity getUser() { return user; }
    public void setUser(UserEntity user) { this.user = user; }
    
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    
    public Boolean getRevoked() { return revoked; }
    public void setRevoked(Boolean revoked) { this.revoked = revoked; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
```

### 6. Implementacja DTOs

**LoginRequest.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LoginRequest {
    @JsonProperty("username")
    public String username;
    
    @JsonProperty("password")
    public String password;
}
```

**LoginResponse.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LoginResponse {
    @JsonProperty("accessToken")
    public String accessToken;
    
    @JsonProperty("refreshToken")
    public String refreshToken;
    
    @JsonProperty("expiresIn")
    public Long expiresIn;
    
    @JsonProperty("tokenType")
    public String tokenType = "Bearer";
    
    @JsonProperty("user")
    public UserResponse user;

    public LoginResponse(String accessToken, String refreshToken, Long expiresIn, UserResponse user) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
    }
}
```

**UserResponse.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import models.UserEntity;

import java.util.List;

public class UserResponse {
    @JsonProperty("id")
    public Long id;
    
    @JsonProperty("username")
    public String username;
    
    @JsonProperty("fullName")
    public String fullName;
    
    @JsonProperty("email")
    public String email;
    
    @JsonProperty("roles")
    public List<String> roles;
    
    @JsonProperty("lastLogin")
    public String lastLogin;

    public static UserResponse from(UserEntity user, List<String> roles) {
        UserResponse response = new UserResponse();
        response.id = user.getId();
        response.username = user.getUsername();
        response.fullName = user.getFullName(); // Dostosuj do Twojego UserEntity
        response.email = user.getEmail();
        response.roles = roles;
        response.lastLogin = user.getLastLogin() != null ? user.getLastLogin().toString() : null;
        return response;
    }
}
```

**ErrorResponse.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

public class ErrorResponse {
    @JsonProperty("error")
    public String error;
    
    @JsonProperty("message")
    public String message;
    
    @JsonProperty("details")
    public Map<String, String> details;
    
    @JsonProperty("timestamp")
    public String timestamp;

    public ErrorResponse(String error, String message) {
        this.error = error;
        this.message = message;
        this.timestamp = Instant.now().toString();
    }

    public ErrorResponse(String error, String message, Map<String, String> details) {
        this(error, message);
        this.details = details;
    }
}
```

### 7. Implementacja AuthController

**AuthController.java:**
```java
package controllers.mobile.v1;

import com.fasterxml.jackson.databind.JsonNode;
import io.ebean.Ebean;
import models.UserEntity;
import models.mobile.RefreshToken;
import models.mobile.dto.*;
import play.libs.Json;
import play.mvc.Controller;
import play.mvc.Http;
import play.mvc.Result;
import services.mobile.JwtService;

import javax.inject.Inject;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class AuthController extends Controller {

    private final JwtService jwtService;

    @Inject
    public AuthController(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public Result login(Http.Request request) {
        JsonNode json = request.body().asJson();
        LoginRequest loginRequest = Json.fromJson(json, LoginRequest.class);

        if (loginRequest.username == null || loginRequest.password == null) {
            ErrorResponse error = new ErrorResponse("VALIDATION_ERROR", "Username and password are required");
            return badRequest(Json.toJson(error));
        }

        // Znajdź użytkownika - DOSTOSUJ DO SWOJEGO UserEntity
        UserEntity user = Ebean.find(UserEntity.class)
                .where()
                .eq("username", loginRequest.username)
                .findOne();

        if (user == null) {
            ErrorResponse error = new ErrorResponse("INVALID_CREDENTIALS", "Invalid username or password");
            return unauthorized(Json.toJson(error));
        }

        // Weryfikuj hasło - DOSTOSUJ DO SWOJEGO SYSTEMU HASHOWANIA
        if (!verifyPassword(loginRequest.password, user.getPassword())) {
            ErrorResponse error = new ErrorResponse("INVALID_CREDENTIALS", "Invalid username or password");
            return unauthorized(Json.toJson(error));
        }

        // Sprawdź czy konto jest aktywne
        if (!user.isActive()) {
            ErrorResponse error = new ErrorResponse("ACCOUNT_LOCKED", "Account is locked. Contact administrator.");
            return status(423, Json.toJson(error));
        }

        // Pobierz role użytkownika - DOSTOSUJ DO SWOJEGO SYSTEMU RÓL
        List<String> roles = getUserRoles(user);

        // Generuj tokeny
        String accessToken = jwtService.generateAccessToken(user, roles);
        RefreshToken refreshToken = RefreshToken.create(user, 7); // 7 dni
        refreshToken.save();

        // Aktualizuj lastLogin - DOSTOSUJ DO SWOJEGO UserEntity
        user.setLastLogin(java.time.Instant.now());
        user.save();

        // Zwróć odpowiedź
        UserResponse userResponse = UserResponse.from(user, roles);
        LoginResponse response = new LoginResponse(
                accessToken,
                refreshToken.getToken(),
                jwtService.getAccessTokenExpirationSeconds(),
                userResponse
        );

        return ok(Json.toJson(response));
    }

    public Result refresh(Http.Request request) {
        JsonNode json = request.body().asJson();
        RefreshTokenRequest refreshRequest = Json.fromJson(json, RefreshTokenRequest.class);

        if (refreshRequest.refreshToken == null) {
            ErrorResponse error = new ErrorResponse("VALIDATION_ERROR", "Refresh token is required");
            return badRequest(Json.toJson(error));
        }

        RefreshToken refreshToken = Ebean.find(RefreshToken.class)
                .where()
                .eq("token", refreshRequest.refreshToken)
                .findOne();

        if (refreshToken == null || !refreshToken.isValid()) {
            ErrorResponse error = new ErrorResponse("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired");
            return unauthorized(Json.toJson(error));
        }

        UserEntity user = refreshToken.getUser();
        List<String> roles = getUserRoles(user);

        String newAccessToken = jwtService.generateAccessToken(user, roles);

        RefreshTokenResponse response = new RefreshTokenResponse();
        response.accessToken = newAccessToken;
        response.expiresIn = jwtService.getAccessTokenExpirationSeconds();
        response.tokenType = "Bearer";

        return ok(Json.toJson(response));
    }

    public Result logout(Http.Request request) {
        // Pobierz userId z JWT (implementacja w Secured action)
        Optional<String> userIdOpt = request.attrs().getOptional(Attrs.USER_ID);
        
        JsonNode json = request.body().asJson();
        if (json != null && json.has("refreshToken")) {
            String refreshTokenStr = json.get("refreshToken").asText();
            
            RefreshToken refreshToken = Ebean.find(RefreshToken.class)
                    .where()
                    .eq("token", refreshTokenStr)
                    .findOne();

            if (refreshToken != null) {
                refreshToken.setRevoked(true);
                refreshToken.save();
            }
        }

        return noContent();
    }

    public Result me(Http.Request request) {
        // Pobierz userId z JWT (implementacja w Secured action)
        Optional<String> userIdOpt = request.attrs().getOptional(Attrs.USER_ID);
        
        if (!userIdOpt.isPresent()) {
            ErrorResponse error = new ErrorResponse("UNAUTHORIZED", "Invalid or expired token");
            return unauthorized(Json.toJson(error));
        }

        Long userId = Long.parseLong(userIdOpt.get());
        UserEntity user = Ebean.find(UserEntity.class, userId);

        if (user == null) {
            ErrorResponse error = new ErrorResponse("USER_NOT_FOUND", "User not found");
            return notFound(Json.toJson(error));
        }

        List<String> roles = getUserRoles(user);
        UserResponse response = UserResponse.from(user, roles);

        return ok(Json.toJson(response));
    }

    // HELPER METHODS - DOSTOSUJ DO SWOJEGO SYSTEMU

    private boolean verifyPassword(String plainPassword, String hashedPassword) {
        // IMPLEMENTUJ ZGODNIE Z TWOIM SYSTEMEM HASHOWANIA HASEŁ
        // Przykład dla BCrypt:
        // return BCrypt.checkpw(plainPassword, hashedPassword);
        
        // TYMCZASOWO (TYLKO DO TESTÓW):
        return plainPassword.equals(hashedPassword);
    }

    private List<String> getUserRoles(UserEntity user) {
        // IMPLEMENTUJ ZGODNIE Z TWOIM SYSTEMEM RÓL
        // Przykład:
        // return user.getRoles().stream()
        //     .map(Role::getName)
        //     .collect(Collectors.toList());
        
        // TYMCZASOWO:
        return Arrays.asList("WAREHOUSE_OPERATOR");
    }

    // Attrs class dla przechowywania userId w request
    public static class Attrs {
        public static final play.libs.typedmap.TypedKey<String> USER_ID = 
            play.libs.typedmap.TypedKey.create("userId");
    }
}
```

### 8. Implementacja Secured Action (JWT Verification)

**Secured.java:**
```java
package security.mobile;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import controllers.mobile.v1.AuthController;
import models.mobile.dto.ErrorResponse;
import play.libs.Json;
import play.mvc.Action;
import play.mvc.Http;
import play.mvc.Result;
import play.mvc.Results;
import services.mobile.JwtService;

import javax.inject.Inject;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public class Secured extends Action.Simple {

    private final JwtService jwtService;

    @Inject
    public Secured(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public CompletionStage<Result> call(Http.Request request) {
        Optional<String> authHeader = request.header("Authorization");

        if (!authHeader.isPresent()) {
            ErrorResponse error = new ErrorResponse("UNAUTHORIZED", "Authorization header is missing");
            return CompletableFuture.completedFuture(
                Results.unauthorized(Json.toJson(error))
            );
        }

        String token = authHeader.get();
        if (!token.startsWith("Bearer ")) {
            ErrorResponse error = new ErrorResponse("UNAUTHORIZED", "Invalid authorization format");
            return CompletableFuture.completedFuture(
                Results.unauthorized(Json.toJson(error))
            );
        }

        token = token.substring(7);

        try {
            DecodedJWT jwt = jwtService.verifyToken(token);
            String userId = jwt.getSubject();

            // Dodaj userId do request attributes
            Http.Request newRequest = request.addAttr(AuthController.Attrs.USER_ID, userId);

            return delegate.call(newRequest);
        } catch (JWTVerificationException e) {
            ErrorResponse error = new ErrorResponse("UNAUTHORIZED", "Invalid or expired token");
            return CompletableFuture.completedFuture(
                Results.unauthorized(Json.toJson(error))
            );
        }
    }
}
```

### 9. Routes Configuration

Dodaj do `conf/routes`:

```
# Mobile API v1 - Authentication
POST    /api/mobile/v1/auth/login           controllers.mobile.v1.AuthController.login(request: Request)
POST    /api/mobile/v1/auth/refresh         controllers.mobile.v1.AuthController.refresh(request: Request)
POST    /api/mobile/v1/auth/logout          controllers.mobile.v1.AuthController.logout(request: Request) @security.mobile.Secured
GET     /api/mobile/v1/auth/me              controllers.mobile.v1.AuthController.me(request: Request) @security.mobile.Secured

# Mobile API v1 - Warehouse (Placeholder)
POST    /api/mobile/v1/warehouse/pallet/receive     controllers.mobile.v1.WarehouseController.receivePallet(request: Request) @security.mobile.Secured
POST    /api/mobile/v1/warehouse/shipment/send      controllers.mobile.v1.WarehouseController.sendShipment(request: Request) @security.mobile.Secured
```

### 10. Configuration (application.conf)

Dodaj do `conf/application.conf`:

```
# JWT Configuration
jwt {
  secret = "CHANGE_THIS_TO_STRONG_SECRET_IN_PRODUCTION_AT_LEAST_32_CHARS"
  secret = ${?JWT_SECRET}  # Override from environment variable
  accessTokenExpiration = 900  # 15 minutes in seconds
  refreshTokenExpiration = 604800  # 7 days in seconds
}

# CORS Configuration (jeśli potrzebne)
play.filters.cors {
  pathPrefixes = ["/api/mobile"]
  allowedOrigins = ["*"]  # ZMIEŃ W PRODUKCJI
  allowedHttpMethods = ["GET", "POST", "PUT", "DELETE", "OPTIONS"]
  allowedHttpHeaders = ["Accept", "Content-Type", "Authorization"]
}
```

### 11. Warehouse Controller (Placeholder)

**WarehouseController.java:**
```java
package controllers.mobile.v1;

import com.fasterxml.jackson.databind.JsonNode;
import models.mobile.dto.ErrorResponse;
import play.libs.Json;
import play.mvc.Controller;
import play.mvc.Http;
import play.mvc.Result;

public class WarehouseController extends Controller {

    public Result receivePallet(Http.Request request) {
        JsonNode json = request.body().asJson();
        
        // TODO: Implementuj logikę przyjęcia palety
        
        JsonNode response = Json.newObject()
            .put("success", true)
            .put("message", "Pallet received successfully (placeholder)");
        
        return ok(response);
    }

    public Result sendShipment(Http.Request request) {
        JsonNode json = request.body().asJson();
        
        // TODO: Implementuj logikę wysyłki
        
        JsonNode response = Json.newObject()
            .put("success", true)
            .put("message", "Shipment sent successfully (placeholder)");
        
        return ok(response);
    }
}
```

### 12. Dodatkowe Klasy DTO

**RefreshTokenRequest.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RefreshTokenRequest {
    @JsonProperty("refreshToken")
    public String refreshToken;
}
```

**RefreshTokenResponse.java:**
```java
package models.mobile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RefreshTokenResponse {
    @JsonProperty("accessToken")
    public String accessToken;
    
    @JsonProperty("expiresIn")
    public Long expiresIn;
    
    @JsonProperty("tokenType")
    public String tokenType = "Bearer";
}
```

## Instrukcje Implementacji

1. **Dodaj dependency do build.sbt**
2. **Utwórz tabele w MySQL** (uruchom SQL scripts)
3. **Skopiuj wszystkie klasy** do odpowiednich pakietów
4. **Dostosuj UserEntity** - upewnij się że masz metody:
   - `getUsername()`, `getPassword()`, `getFullName()`, `getEmail()`
   - `isActive()`, `getLastLogin()`, `setLastLogin()`
5. **Zaimplementuj hashowanie haseł** w `verifyPassword()`
6. **Zaimplementuj system ról** w `getUserRoles()`
7. **Dodaj routes** do `conf/routes`
8. **Skonfiguruj JWT secret** w `application.conf`
9. **Uruchom evolutions** jeśli używasz
10. **Przetestuj endpointy** używając Postman lub curl

## Testowanie

### Test Login:
```bash
curl -X POST http://localhost:9000/api/mobile/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"testpass"}'
```

### Test Me (z tokenem):
```bash
curl -X GET http://localhost:9000/api/mobile/v1/auth/me \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

## Uwagi Bezpieczeństwa

1. **ZMIEŃ JWT SECRET** w produkcji na silny, losowy string (min 32 znaki)
2. **Używaj HTTPS** w produkcji
3. **Implementuj rate limiting** na endpoint /login
4. **Hashuj hasła** używając BCrypt lub podobnego
5. **Waliduj wszystkie inputy**
6. **Loguj próby logowania** (audit trail)
7. **Regularnie czyść** wygasłe refresh tokeny z bazy

## Następne Kroki

Po zaimplementowaniu podstawowej autoryzacji:
1. Dodaj logikę biznesową do WarehouseController
2. Zaimplementuj integrację z istniejącymi encjami magazynowymi
3. Dodaj walidację danych wejściowych
4. Zaimplementuj testy jednostkowe i integracyjne
5. Dodaj dokumentację API (Swagger/OpenAPI)
