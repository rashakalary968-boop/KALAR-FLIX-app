import { hashToken, safeEqualStrings } from "../security/crypto.js";
import { sendJson } from "../utils/http.js";

export function isAccountActiveAndValid(userRow) {
  if (!userRow) return false;
  if (String(userRow.status).toLowerCase() !== "active") return false;
  const expMs = Date.parse(userRow.expires_at);
  return Number.isFinite(expMs) && expMs > Date.now();
}

export function computeDaysRemaining(expiresAtIso) {
  const expMs = Date.parse(expiresAtIso);
  if (!Number.isFinite(expMs)) return 0;
  return Math.max(0, Math.ceil((expMs - Date.now()) / 86_400_000));
}

export function requireAuth(req, res, db) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    sendJson(res, 401, { message: "Missing Bearer authorization token." });
    return null;
  }

  const rawToken = authHeader.slice(7).trim();
  if (!rawToken) {
    sendJson(res, 401, { message: "Empty Bearer token." });
    return null;
  }

  const tokenHash = hashToken(rawToken);
  const row = db
    .prepare(
      `SELECT s.id AS session_id, s.expires_at AS session_expires_at, s.revoked_at,
              u.id AS user_id, u.username, u.display_name, u.avatar_url, u.status, u.expires_at
       FROM sessions s
       JOIN users u ON u.id = s.user_id
       WHERE s.token_hash = ?`
    )
    .get(tokenHash);

  if (!row || row.revoked_at) {
    sendJson(res, 401, { message: "Session is invalid or logged out." });
    return null;
  }

  const sessionExpMs = Date.parse(row.session_expires_at);
  if (!Number.isFinite(sessionExpMs) || sessionExpMs <= Date.now()) {
    sendJson(res, 401, { message: "Session token has expired." });
    return null;
  }

  if (!isAccountActiveAndValid(row)) {
    const status = String(row.status).toLowerCase() === "blocked" ? "blocked" : "expired";
    sendJson(res, 403, {
      status,
      expires_at: row.expires_at,
      message: status === "blocked" ? "Account is blocked." : "Account has expired."
    });
    return null;
  }

  return {
    sessionId: row.session_id,
    tokenHash,
    user: {
      id: row.user_id,
      username: row.username,
      displayName: row.display_name,
      avatarUrl: row.avatar_url,
      status: row.status,
      expiresAt: row.expires_at
    }
  };
}

export function requireAdmin(req, res, config) {
  if (!config.adminApiKey) {
    sendJson(res, 503, { message: "ADMIN_API_KEY is not configured on the server." });
    return false;
  }
  const provided = String(req.headers["x-admin-key"] || "");
  if (!safeEqualStrings(provided, config.adminApiKey)) {
    sendJson(res, 403, { message: "Forbidden: valid X-Admin-Key required." });
    return false;
  }
  return true;
}
