# KALAR FLIX — Premium 3D Android App + Backend Server

This repository contains the complete **KALAR FLIX** platform:
- **Android Application (`/app`)**: Native Kotlin + Jetpack Compose + Material 3 + Premium 3D UI & Animations + Media3 ExoPlayer (HLS `.m3u8` / DASH + adaptive Video Quality Selector) + Android Keystore AES-256-GCM encrypted session storage + KU/AR/EN dynamic localization.
- **Production Backend (`/backend`)**: Zero-dependency Node.js 22+ HTTPS API server with SQLite (`node:sqlite`), PostgreSQL schema (`backend/database/schema.postgres.sql`), scrypt password hashing, SHA-256 hashed Bearer session tokens, expiration checks, video hosting URL signing, Favorites, Watch History, and Admin APIs to add movies/accounts without updating the APK.

---

## 1. Code-Only Server API URL Setup (Blank by Default)
There is **no Server API URL input or dialog inside the app UI or Settings** — server configuration lives strictly in source code:
1. Open `app/src/main/java/com/example/data/network/ServerConfig.kt`.
2. Leave `API_BASE_URL = ""` blank while testing locally in Debug mode.
3. When your live HTTPS backend is ready, paste your URL into `API_BASE_URL` (must start with `https://`) and optionally set `TELEGRAM_SUPPORT_URL`, then build your Release APK.

---

## 2. Internal Test Mode (Debug Only & Auto-Disabled)
**Test Mode** is strictly isolated to Debug builds (`BuildConfig.DEBUG == true`) when `ServerConfig.API_BASE_URL` is blank:
- **Debug Test Credentials**:
  - Username: `kalar_test`
  - Test Key: `KALAR-INTERNAL-TEST-KEY`
- **Automatic Disable**:
  - Disabled automatically in **all Release builds** (`BuildConfig.DEBUG == false`).
  - Disabled automatically as soon as `ServerConfig.API_BASE_URL` is filled in.
- **Customer Isolation**: The real backend server never seeds or accepts `kalar_test` / `KALAR-INTERNAL-TEST-KEY`.

---

## 3. Running & Deploying the Backend (`/backend`)
Requirements: **Node.js 22+** (no `npm install` needed).

```bash
cd backend
cp .env.example .env
# Edit .env and set ADMIN_API_KEY, VIDEO_HOST_PROVIDER, VIDEO_HOST_BASE_URL, etc.
npm run init-db
npm test
npm start
```

### API Endpoints
- `POST /auth/login` — Authenticates customer (`scrypt`), verifies `status === 'active'` & future `expires_at`, issues Bearer session token.
- `GET  /auth/verify` — Verifies active session, account status, and expiration date (`valid`, `days_remaining`).
- `GET  /auth/profile` — Returns account profile, status, and expiration date.
- `POST /auth/logout` — Revokes the Bearer token on the server.
- `GET  /catalog?category=&lang=` — Lists movies, series, anime, documentaries + `continue_watching`, `recently_added`, `most_watched`, `recommended`.
- `GET  /catalog/search?q=&category=&lang=` — Searches localized titles, genres, and descriptions.
- `GET  /catalog/{id}?lang=` — Returns media details, episodes, watch progress, and signed video URLs.
- `GET / POST / DELETE /user/favorites` — Syncs user favorites.
- `GET / POST /user/history` — Syncs user watch progress and history.
- `POST /admin/users`, `PATCH /admin/users/{username}` — Create/manage customer accounts (requires `X-Admin-Key`).
- `POST /admin/media`, `DELETE /admin/media/{id}` — Add/update movies, posters, and hosted video URLs dynamically without rebuilding the APK (requires `X-Admin-Key`).

---

## 4. Building APK & Exporting Full Project ZIP
- **Debug APK**: Run `gradle :app:assembleDebug` (outputs to `app/build/outputs/apk/debug/app-debug.apk`).
- **Project ZIP**: Use **Export Project / Download ZIP** in Google AI Studio's menu to download both `/app` and `/backend`.
