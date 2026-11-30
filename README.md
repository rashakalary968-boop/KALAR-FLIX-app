# KALAR FLIX Android + Supabase

This project keeps the existing Android UI and connects its authentication and catalog to the same Supabase project used by the KALAR FLIX Admin website.

## Admin compatibility

The Admin website creates Supabase Auth accounts using the email format `username@accounts.kalarflix.invalid` and writes `username`, `role`, `is_active`, and `expires_at` to `public.profiles`. Movies are stored in `public.movies` using `title`, `description`, `poster_url`, `video_url`, `genre`, `release_year`, and `is_active`. The Android client now uses that exact account-email convention and reads `is_active`.

## Supabase setup (required once)

1. Open the SQL Editor for `https://ynygmmewrvfhnrzhiihn.supabase.co`.
2. Run `supabase/admin-compatibility-migration.sql`. This updates the movie read policy so inactive/expired accounts cannot read the catalog. It preserves the Admin website's existing user-management and movie-write policies.
3. Confirm the existing Admin schema `database-setup.sql` has already been applied and that your Admin user has `role = 'admin'` and `is_active = true`.

Do not put a Supabase Service Role key in this Android project. The configured `sb_publishable_...` key is public and is used only as the `apikey` header. A real Supabase Auth access token is used as the Authorization bearer after login.

## Login and catalog

- Enter the username and password created in the Admin website.
- The app converts a username to `username@accounts.kalarflix.invalid` before Supabase password authentication.
- Inactive or expired profiles are rejected.
- Movies are read from `public.movies`; inactive rows are filtered, and active rows display using the Admin website's poster/video/description/genre/year fields.
- There are no local demo credentials.

## Build

The GitHub Actions workflow builds `:app:assembleDebug` with Gradle 9.3.1 and Android SDK 36.1. It uses `.env.example` as the public-key default. Optionally add a GitHub Actions secret named `SUPABASE_ANON_KEY` to override it.

The APK artifact is uploaded as `KALAR-FLIX-debug-apk`.

Telegram support: https://t.me/KALAR_FLIX_bot
