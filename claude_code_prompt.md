# SFA AI Natural Language Query — POC Build Instructions

## Context
I'm building a POC for a Sales Force Automation (SFA) system demo. The POC showcases an AI-powered natural language query feature for managers. A manager types a plain English question about sales data, and the app returns a clear answer powered by Claude AI.

The system has:
- Salesmen who travel assigned **routes**
- Each route has multiple **outlets** (shops/stores)
- Salesmen visit outlets and take **orders** for **products**

---

## What to build

### 1. Spring Boot Microservice (Backend)

**Tech:** Java 17+, Spring Boot 3.x, Maven, H2 in-memory database (no external DB needed for POC)

**Sample data to seed on startup:**
- 3 routes: North Route, South Route, East Route
- 4 salesmen: one per route (North has 2)
- 15 outlets spread across routes (mix of supermarkets, convenience stores, pharmacies)
- 6 products: Cola 330ml, Cola 1.5L, Orange Juice 1L, Water 500ml, Energy Drink 250ml, Chips 100g
- 90 days of realistic order history with:
  - Some outlets ordering regularly, some with gaps
  - Some products trending up, some down
  - Some salesmen with higher coverage rates than others
  - A few outlets with zero orders in the last 30 days

**Entities:**
```
Route: id, name
Salesman: id, name, routeId
Outlet: id, name, type, routeId
Product: id, name, category, unitPrice
Order: id, outletId, salesmanId, orderDate, totalAmount
OrderItem: id, orderId, productId, quantity, unitPrice
```

**Single API endpoint:**
```
POST /api/ai/query
Content-Type: application/json

{ "question": "Which outlets haven't ordered in the last 30 days?" }
```

**How the endpoint works:**
1. Fetch a summary dataset from H2 (aggregated — not raw rows): total orders per outlet, per salesman performance, product sales totals, recent order dates, route revenue
2. Build a prompt for Claude API with:
   - The schema description
   - The pre-aggregated summary data as JSON
   - The manager's question
3. Ask Claude to answer the question in 2-4 sentences in plain English, like a business analyst would
4. Return `{ "question": "...", "answer": "...", "timestamp": "..." }`

**Claude API call:**
- Endpoint: `https://api.anthropic.com/v1/messages`
- Model: `claude-sonnet-4-20250514`
- Max tokens: 500
- API key: read from `application.properties` as `anthropic.api.key`
- Set header: `anthropic-version: 2023-06-01`

**application.properties:**
```
server.port=8080
anthropic.api.key=YOUR_API_KEY_HERE
spring.datasource.url=jdbc:h2:mem:sfadb
spring.h2.console.enabled=true
```

**CORS:** Enable for all origins (POC only).

---

### 2. Android Application

**Tech:** Kotlin, Jetpack Compose, Retrofit, minimum SDK 26

**Single screen UI:**

```
┌─────────────────────────────────────┐
│  SFA Manager AI                     │
│  ─────────────────────────────────  │
│                                     │
│  [Suggested questions — 3 chips]    │
│                                     │
│  ┌─────────────────────────────┐    │
│  │ Ask a question...           │    │
│  └─────────────────────────────┘    │
│            [ Ask AI ]               │
│                                     │
│  ┌─────────────────────────────┐    │
│  │  AI Answer appears here     │    │
│  │  as a card with the         │    │
│  │  question echoed above      │    │
│  └─────────────────────────────┘    │
└─────────────────────────────────────┘
```

**Suggested question chips (tappable, auto-fill the text field):**
1. "Which routes had the highest revenue this week?"
2. "Which outlets haven't ordered in 30 days?"
3. "Who is the top performing salesman this month?"

**Behaviour:**
- Tapping a chip fills the text field
- Pressing "Ask AI" calls `POST http://10.0.2.2:8080/api/ai/query` (emulator localhost)
- Show a loading indicator while waiting
- Display the answer in a Material3 card below
- If error, show a friendly message: "Could not reach the server. Make sure the backend is running."

**Design:**
- Material3 theme, clean white background
- Use a distinct accent color (suggest `#6750A4` — Material purple) for the Ask button and chips
- The answer card should have a subtle teal left border to feel "AI-branded"
- App name on top bar: **SFA Manager AI**

**Base URL:** Make it a constant `BASE_URL = "http://10.0.2.2:8080/"` at the top of the Retrofit setup file with a comment saying to change this for production.

---

### 3. PowerPoint-style One-Slide HTML Presentation

Create a single `presentation.html` file — a beautiful, self-contained slide that can be opened in a browser and shown fullscreen (press F11).

**Slide content:**

**Title:** AI-Powered Sales Intelligence
**Subtitle:** Natural Language Queries for SFA Managers

**Left side — The Problem (before):**
- Managers wait for IT to pull reports
- Static dashboards miss the right question
- Sales insights arrive too late to act

**Right side — The Solution (after):**
- Type any question in plain English
- Instant answers from live sales data
- Powered by Claude AI — no training needed

**Center demo strip (visual mock):**
Show a small phone mockup (drawn in CSS/HTML, no images) with a sample question and answer:
- Question bubble: *"Which outlets haven't ordered in 30 days?"*
- Answer bubble: *"3 outlets on the South Route — Metro Mart, City Kiosk, and Sun Pharmacy — have had no orders in the past 30 days. Consider prioritizing these on next week's route."*

**Bottom bar:**
- Left: your company logo placeholder (just text: `[ YourCompany ]`)
- Center: `Built with Claude AI · 2-Day POC`
- Right: `Android + Spring Boot`

**Design:**
- Dark background (`#0F0F1A`), white text
- Purple/teal gradient accent on the title
- Clean, modern — looks like a real product pitch
- No external dependencies, fully self-contained HTML/CSS

---

## File structure to produce

```
sfa-ai-poc/
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/sfa/aipoc/
│       ├── SfaAiPocApplication.java
│       ├── config/
│       │   ├── CorsConfig.java
│       │   └── DataSeeder.java
│       ├── entity/
│       │   ├── Route.java, Salesman.java, Outlet.java
│       │   ├── Product.java, Order.java, OrderItem.java
│       ├── repository/  (Spring Data JPA repos for each entity)
│       ├── service/
│       │   ├── SalesDataService.java   ← aggregates data for the prompt
│       │   └── ClaudeService.java      ← calls Anthropic API
│       └── controller/
│           └── AiQueryController.java
│   └── src/main/resources/
│       └── application.properties
│
├── android/   (standard Android project structure)
│   └── app/src/main/java/com/sfa/aimanager/
│       ├── MainActivity.kt
│       ├── ui/
│       │   └── MainScreen.kt          ← all Compose UI
│       ├── network/
│       │   ├── ApiService.kt          ← Retrofit interface
│       │   └── RetrofitClient.kt
│       └── model/
│           └── QueryModels.kt         ← request/response data classes
│
└── presentation.html
```

---

## Important notes for Claude Code

- The backend must run with a single `mvn spring-boot:run` with no external dependencies
- The H2 console at `/h2-console` should be accessible for demo purposes
- Seed data must be idempotent (check before inserting)
- Android project must compile with `./gradlew assembleDebug` without errors
- Do not use deprecated Compose APIs — use Material3 throughout
- All hardcoded strings in Android should be in `strings.xml`
- The presentation HTML must work offline — no CDN links
