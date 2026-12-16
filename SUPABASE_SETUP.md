# TrackStack — Supabase & Android Setup Guide

## 1. Supabase Database & Storage Setup
1. Create a new project in [Supabase](https://supabase.com).
2. Open the **SQL Editor** in your Supabase Dashboard and execute the full migration file:
   `supabase/migrations/001_trackstack_schema.sql`
   This creates all 13 tables (`profiles`, `transactions`, `budgets`, `category_budgets`, `savings_goals`, `savings_contributions`, `spending_alerts`, `money_scores`, `no_spend_days`, `receipts`, `assistant_conversations`, `assistant_messages`, `user_settings`), indexes, `updated_at` triggers, auto-profile trigger, Row Level Security (RLS) policies, Realtime publications, and the private `receipts` storage bucket.
3. (Optional) Deploy the server-side AI Budget Assistant Edge Function:
   ```bash
   supabase functions deploy ai-budget-assistant
   supabase secrets set GEMINI_API_KEY=your_server_side_gemini_key
   ```
   If no AI key is configured on the Edge Function, TrackStack seamlessly falls back to its built-in rule-based Student Budget Advisor.

## 2. Configure AI Studio Secrets (Android BuildConfig)
Open the **Secrets** panel in AI Studio and add:
- `SUPABASE_URL`: Your Supabase project URL (e.g. `https://xyzcompany.supabase.co`)
- `SUPABASE_ANON_KEY`: Your Supabase project `anon` public key (never use `service_role` in client apps)

## 3. Building the Android APK / AAB
- Debug APK: `./gradlew :app:assembleDebug` -> `app/build/outputs/apk/debug/app-debug.apk`
- Release AAB: `./gradlew :app:bundleRelease` -> `app/build/outputs/bundle/release/app-release.aab`
