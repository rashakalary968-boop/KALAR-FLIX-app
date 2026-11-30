import {
  computeDaysRemaining,
  isAccountActiveAndValid,
  requireAuth
} from "../middleware/auth.js";
import { generateSessionToken, hashToken, verifyPassword } from "../security/crypto.js";
import { readJsonBody, sendJson } from "../utils/http.js";

export async function handleAuthRoutes(req, res, url, { db, config, loginLimiter }) {
  const path = url.pathname;

  if (req.method === "POST" && path === "/auth/login") {
    const clientIp = (req.headers["x-forwarded-for"] || req.socket.remoteAddress || "unknown")
      .toString()
      .split(",")[0]
      .trim();

    const body = await readJsonBody(req);
    const username = typeof body.username === "string" ? body.username.trim() : "";
    const password = typeof body.password === "string" ? body.password : "";
    const deviceId = typeof body.device_id === "string" && body.device_id.trim()
      ? body.device_id.trim().slice(0, 128)
      : "android-device";
    const appVersion = typeof body.app_version === "string" && body.app_version.trim()
      ? body.app_version.trim().slice(0, 32)
      : "9.0";

    if (!username || !password) {
      return sendJson(res, 400, {
        success: false,
        message: "Username and password are required."
      });
    }

    const rateKey = `${clientIp}:${username.toLowerCase()}`;
    if (!loginLimiter.checkAndRecord(rateKey)) {
      return sendJson(res, 429, {
        success: false,
        message: "Too many login attempts. Please wait a minute and try again."
      });
    }

    const user = db
      .prepare(
        `SELECT id, username, display_name, avatar_url, password_hash, password_salt, status, expires_at
         FROM users WHERE LOWER(username) = LOWER(?)`
      )
      .get(username);

    if (!user || !verifyPassword(password, user.password_hash, user.password_salt)) {
      return sendJson(res, 401, {
        success: false,
        status: "invalid",
        message: "Invalid username or password."
      });
    }

    if (!isAccountActiveAndValid(user)) {
      const normalizedStatus = String(user.status).toLowerCase() === "blocked" ? "blocked" : "expired";
      return sendJson(res, 403, {
        success: false,
        status: normalizedStatus,
        expires_at: user.expires_at,
        message:
          normalizedStatus === "blocked"
            ? "Account is blocked or suspended."
            : "Account subscription has expired."
      });
    }

    loginLimiter.clear(rateKey);

    const rawToken = generateSessionToken();
    const tokenHash = hashToken(rawToken);
    const sessionExpiresMs = Math.min(
      Date.parse(user.expires_at),
      Date.now() + config.sessionTtlHours * 3_600_000
    );
    const sessionExpiresIso = new Date(sessionExpiresMs).toISOString();

    db.prepare(
      `INSERT INTO sessions (user_id, token_hash, device_id, app_version, expires_at)
       VALUES (?, ?, ?, ?, ?)`
    ).run(user.id, tokenHash, deviceId, appVersion, sessionExpiresIso);

    return sendJson(res, 200, {
      success: true,
      token: rawToken,
      username: user.username,
      display_name: user.display_name,
      avatar_url: user.avatar_url,
      status: user.status,
      expires_at: user.expires_at,
      telegram_url: config.telegramSupportUrl || null
    });
  }

  if (req.method === "GET" && (path === "/auth/verify" || path === "/auth/profile")) {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    return sendJson(res, 200, {
      username: auth.user.username,
      display_name: auth.user.displayName,
      avatar_url: auth.user.avatarUrl,
      status: auth.user.status,
      expires_at: auth.user.expiresAt,
      days_remaining: computeDaysRemaining(auth.user.expiresAt),
      valid: true
    });
  }

  if (req.method === "POST" && path === "/auth/logout") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    db.prepare(
      `UPDATE sessions
       SET revoked_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
       WHERE id = ?`
    ).run(auth.sessionId);

    return sendJson(res, 200, { success: true, message: "Logged out." });
  }

  return false;
}
