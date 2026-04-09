# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

SFA AI POC — a Sales Force Automation proof-of-concept where managers ask plain-English questions about sales data and receive AI-generated answers. Three components:
- **`backend/`** — Spring Boot 3.2 / Java 17 / Maven / H2 in-memory DB
- **`android/`** — Kotlin + Jetpack Compose / Retrofit / MVVM
- **`presentation.html`** — Self-contained HTML slide

## Backend Commands

```bash
cd backend

# Build
mvn clean install

# Run (starts on http://localhost:8080)
mvn spring-boot:run

# Test
mvn test
```

H2 console (dev only): http://localhost:8080/h2-console  
Schema is `create-drop` — data is recreated fresh on every restart.

API key is hardcoded in `src/main/resources/application.properties` under `anthropic.api.key`.

## Android Commands

```bash
cd android

# Build debug APK
./gradlew assembleDebug

# Install on connected emulator/device
./gradlew installDebug

# Unit tests
./gradlew test

# Instrumentation tests (requires connected device/emulator)
./gradlew connectedAndroidTest
```

**Emulator networking**: The app connects to `http://10.0.2.2:8080/` — the Android emulator's alias for the host machine's `localhost`. For a physical device, update `BASE_URL` in `android/app/src/main/java/com/sfa/aimanager/network/RetrofitClient.kt`.

## Architecture

### Request flow

```
Android app
  → POST /api/ai/query { "question": "..." }
  → AiQueryController
  → SalesDataService.buildSummaryJson()   ← aggregates H2 data via JPA @Query
  → ClaudeService.query()                 ← calls Anthropic API (claude-sonnet-4-*)
  → { question, answer, timestamp }
  → Android displays in Material3 card
```

### Backend layers

| Layer | Location | Responsibility |
|---|---|---|
| Controller | `controller/AiQueryController.java` | Single endpoint: `POST /api/ai/query` |
| Service | `service/SalesDataService.java` | Build pre-aggregated JSON summary from DB |
| Service | `service/ClaudeService.java` | Call Anthropic HTTP API, embed system prompt |
| Repository | `repository/*.java` | JPA interfaces with custom `@Query` GROUP BY aggregations |
| Entity | `entity/*.java` | Route → Salesman → Order → OrderItem; Outlet → Order; Product |
| Config | `config/DataSeeder.java` | Seeds demo data on startup (idempotent: checks count > 0) |
| Config | `config/CorsConfig.java` | Allows all origins (POC only) |

**Key pattern**: `SalesDataService` sends pre-aggregated JSON (outlet summaries, salesman performance, route revenue, product sales) to Claude rather than raw rows, reducing tokens and improving reasoning quality.

### Android layers (MVVM)

- `ui/MainScreen.kt` — Composable UI (chips auto-fill the text field, answer shown in Card)
- `ui/MainViewModel.kt` — State management with sealed `UiState` (Idle/Loading/Success/Error)
- `network/RetrofitClient.kt` — Retrofit singleton
- `network/ApiService.kt` — Retrofit interface
- `model/QueryModels.kt` — `QueryRequest` / `QueryResponse` data classes

### Data model

```
Route → Salesman → Order → OrderItem → Product
Route → Outlet → Order
```

Demo data: 3 routes, 4 salesmen, 15 outlets, 6 products, 90 days of orders. Three outlets on South Route intentionally have no orders in the last 30 days (used for demo queries).
