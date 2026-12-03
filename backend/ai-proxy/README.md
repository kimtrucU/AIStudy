# AI Study Mentor — Cloudflare Worker AI Proxy

This Cloudflare Worker proxies requests from the Android app to the Google Gemini API so the `GEMINI_API_KEY` never ships inside the APK.

## Endpoints

- `POST /generate`
  - Body: `{ "model": "<allowed-model>", "contents": [...] }`
  - Allowed models: `gemini-3.8-flash`, `gemini-flash-latest`, `gemini-flash-lite-latest`, `gemini-2.5-pro`, `gemini-pro-latest`
  - Max body size: `8 MB` (`413` if exceeded)
  - Rate limit: `20 requests / 60 seconds` per IP (`429` if exceeded)

## Deployment Steps

1. **Revoke the old key** in Google AI Studio and generate a fresh Gemini API key.
2. **Install / authenticate Wrangler**:
   ```bash
   npm install -g wrangler
   wrangler login
   ```
3. **Store the Gemini API key as a Worker secret** (from `backend/ai-proxy/`):
   ```bash
   cd backend/ai-proxy
   wrangler secret put GEMINI_API_KEY
   ```
4. **Deploy the Worker**:
   ```bash
   wrangler deploy
   ```
5. **Configure the Android app**:
   Copy the deployed `https://<your-worker>.workers.dev` URL into `local.properties` (which is git-ignored):
   ```properties
   AI_PROXY_URL=https://aistudy-ai-proxy.<your-subdomain>.workers.dev
   ```
