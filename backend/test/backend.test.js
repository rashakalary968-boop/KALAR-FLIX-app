import assert from "node:assert/strict";
import crypto from "node:crypto";
import { after, before, test } from "node:test";
import { loadConfig } from "../src/config.js";
import { initDatabase } from "../src/db.js";
import { createKalarFlixServer } from "../src/server.js";

let server;
let baseUrl;
let db;
const testAdminKey = crypto.randomBytes(16).toString("hex");

async function api(path, { method = "GET", token = null, adminKey = null, body = null } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (adminKey) headers["X-Admin-Key"] = adminKey;
  if (body !== null) headers["Content-Type"] = "application/json";

  const res = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined
  });
  const json = await res.json().catch(() => null);
  return { status: res.status, json };
}

before(async () => {
  const config = loadConfig({
    PORT: "0",
    HOST: "127.0.0.1",
    DATABASE_PATH: ":memory:",
    ADMIN_API_KEY: testAdminKey,
    VIDEO_HOST_PROVIDER: "cloudflare_stream",
    VIDEO_HOST_BASE_URL: "https://videodelivery.example.com",
    VIDEO_HOST_TOKEN_SECRET: crypto.randomBytes(24).toString("hex")
  });
  db = initDatabase(":memory:");
  server = createKalarFlixServer({ db, config }).server;
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  baseUrl = `http://127.0.0.1:${addr.port}`;
});

after(async () => {
  await new Promise((resolve) => server.close(resolve));
  db.close();
});

test("real server never accepts internal app test credentials", async () => {
  const res = await api("/auth/login", {
    method: "POST",
    body: {
      username: "kalar_test",
      password: "KALAR-INTERNAL-TEST-KEY",
      device_id: "dev1"
    }
  });
  assert.equal(res.status, 401);
  assert.equal(res.json.success, false);
});

test("customer account lifecycle: create, login, verify, expiration denial, logout", async () => {
  const futureIso = new Date(Date.now() + 10 * 86_400_000).toISOString();
  const pastIso = new Date(Date.now() - 86_400_000).toISOString();
  const customerPass = crypto.randomBytes(12).toString("hex");

  const createRes = await api("/admin/users", {
    method: "POST",
    adminKey: testAdminKey,
    body: {
      username: "hawler_vip",
      password: customerPass,
      display_name: "Hawler VIP",
      status: "active",
      expires_at: futureIso
    }
  });
  assert.equal(createRes.status, 201);

  const loginRes = await api("/auth/login", {
    method: "POST",
    body: {
      username: "hawler_vip",
      password: customerPass,
      device_id: "pixel-test"
    }
  });
  assert.equal(loginRes.status, 200);
  assert.equal(loginRes.json.success, true);
  assert.ok(loginRes.json.token);
  const token = loginRes.json.token;

  const verifyRes = await api("/auth/verify", { token });
  assert.equal(verifyRes.status, 200);
  assert.equal(verifyRes.json.valid, true);
  assert.equal(verifyRes.json.status, "active");
  assert.ok(verifyRes.json.days_remaining >= 9);

  // Logout invalidates token immediately
  const logoutRes = await api("/auth/logout", { method: "POST", token });
  assert.equal(logoutRes.status, 200);

  const verifyAfterLogout = await api("/auth/verify", { token });
  assert.equal(verifyAfterLogout.status, 401);

  // Expired account is denied login
  const expireUpdate = await api("/admin/users/hawler_vip", {
    method: "PATCH",
    adminKey: testAdminKey,
    body: { status: "active", expires_at: pastIso }
  });
  assert.equal(expireUpdate.status, 200);

  const expiredLogin = await api("/auth/login", {
    method: "POST",
    body: {
      username: "hawler_vip",
      password: customerPass,
      device_id: "pixel-test"
    }
  });
  assert.equal(expiredLogin.status, 403);
  assert.equal(expiredLogin.json.status, "expired");
});

test("dynamic movie catalog, signed video hosting URLs, favorites, and watch history", async () => {
  const futureIso = new Date(Date.now() + 30 * 86_400_000).toISOString();
  const userPass = crypto.randomBytes(12).toString("hex");

  await api("/admin/users", {
    method: "POST",
    adminKey: testAdminKey,
    body: {
      username: "cinema_member",
      password: userPass,
      status: "active",
      expires_at: futureIso
    }
  });

  const { json: loginData } = await api("/auth/login", {
    method: "POST",
    body: { username: "cinema_member", password: userPass, device_id: "dev2" }
  });
  const token = loginData.token;

  // Reject unsafe localhost/private SSRF poster URL
  const unsafeMedia = await api("/admin/media", {
    method: "POST",
    adminKey: testAdminKey,
    body: {
      id: "bad_media",
      category: "movie",
      poster_url: "https://127.0.0.1/secret.jpg",
      title: "Bad"
    }
  });
  assert.equal(unsafeMedia.status, 400);

  // Admin publishes a movie with hosted video asset ID (no APK update required)
  const addMedia = await api("/admin/media", {
    method: "POST",
    adminKey: testAdminKey,
    body: {
      id: "movie_zagros",
      category: "movie",
      release_year: 2026,
      rating: 9.2,
      poster_url: "https://cdn.example.com/posters/zagros.jpg",
      backdrop_url: "https://cdn.example.com/backdrops/zagros.jpg",
      video_host_asset_id: "cf_asset_zagros_01",
      genres: ["Drama", "Action"],
      is_featured: true,
      is_top_week: true,
      translations: [
        { lang: "ku", title: "زاگرۆس", subtitle: "ژێرنووسی کوردی", description: "چیرۆکی شاخەکان" },
        { lang: "en", title: "Zagros", subtitle: "4K HDR", description: "Mountain drama" }
      ]
    }
  });
  assert.equal(addMedia.status, 201);

  const catalogRes = await api("/catalog?lang=ku", { token });
  assert.equal(catalogRes.status, 200);
  assert.equal(catalogRes.json.items.length, 1);
  assert.equal(catalogRes.json.recently_added.length, 1);
  assert.equal(catalogRes.json.most_watched.length, 1);
  assert.equal(catalogRes.json.recommended.length, 1);
  assert.equal(catalogRes.json.items[0].title, "زاگرۆس");
  assert.match(catalogRes.json.items[0].stream_url, /^https:\/\/videodelivery\.example\.com\/cf_asset_zagros_01\/manifest\/video\.m3u8\?token=/);

  const searchRes = await api("/catalog/search?q=زاگرۆس&lang=ku", { token });
  assert.equal(searchRes.status, 200);
  assert.equal(searchRes.json.items.length, 1);

  // Favorites add / get / delete
  const favAdd = await api("/user/favorites", {
    method: "POST",
    token,
    body: { media_id: "movie_zagros" }
  });
  assert.equal(favAdd.status, 200);
  assert.deepEqual(favAdd.json.media_ids, ["movie_zagros"]);

  const favRemove = await api("/user/favorites/movie_zagros", {
    method: "DELETE",
    token
  });
  assert.equal(favRemove.status, 200);
  assert.deepEqual(favRemove.json.media_ids, []);

  // Watch History save + verify reflected in continue_watching
  const histSave = await api("/user/history", {
    method: "POST",
    token,
    body: { media_id: "movie_zagros", position_ms: 45_000, duration_ms: 90_000 }
  });
  assert.equal(histSave.status, 200);
  assert.equal(histSave.json.progress, 0.5);

  const histGet = await api("/user/history?lang=ku", { token });
  assert.equal(histGet.status, 200);
  assert.equal(histGet.json.history.length, 1);
  assert.equal(histGet.json.history[0].progress, 0.5);

  const catalogAfterHist = await api("/catalog?lang=ku", { token });
  assert.equal(catalogAfterHist.json.continue_watching.length, 1);
  assert.equal(catalogAfterHist.json.continue_watching[0].progress, 0.5);

  // Add favorite then clear all favorites
  await api("/user/favorites", {
    method: "POST",
    token,
    body: { media_id: "movie_zagros" }
  });
  const favClearAll = await api("/user/favorites", { method: "DELETE", token });
  assert.equal(favClearAll.status, 200);
  assert.deepEqual(favClearAll.json.media_ids, []);

  // Clear Continue Watching keeps Watch History but clears continue_watching
  const clearContinue = await api("/user/history/continue", { method: "DELETE", token });
  assert.equal(clearContinue.status, 200);
  const catalogAfterContinueClear = await api("/catalog?lang=ku", { token });
  assert.equal(catalogAfterContinueClear.json.continue_watching.length, 0);
  const histAfterContinueClear = await api("/user/history?lang=ku", { token });
  assert.equal(histAfterContinueClear.json.history.length, 1);

  // Clear Watch History removes all history rows
  const clearHist = await api("/user/history", { method: "DELETE", token });
  assert.equal(clearHist.status, 200);
  const histAfterClear = await api("/user/history?lang=ku", { token });
  assert.equal(histAfterClear.json.history.length, 0);
});
