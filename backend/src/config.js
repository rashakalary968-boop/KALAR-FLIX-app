import crypto from "node:crypto";
import path from "node:path";

export function loadConfig(overrides = {}) {
  const env = { ...process.env, ...overrides };
  const parsedOrigins = (env.ALLOWED_ORIGINS || "")
    .split(",")
    .map((o) => o.trim())
    .filter(Boolean);

  return {
    port: Number(env.PORT || 8443),
    host: env.HOST || "0.0.0.0",
    databasePath: env.DATABASE_PATH || path.resolve(process.cwd(), "data/kalar_flix.db"),
    adminApiKey: (env.ADMIN_API_KEY || "").trim(),
    tlsCertPath: (env.TLS_CERT_PATH || "").trim(),
    tlsKeyPath: (env.TLS_KEY_PATH || "").trim(),
    trustProxy: String(env.TRUST_PROXY || "true").toLowerCase() === "true",
    allowedOrigins: parsedOrigins,
    telegramSupportUrl: (env.TELEGRAM_SUPPORT_URL || "").trim(),
    sessionTtlHours: Math.max(1, Number(env.SESSION_TTL_HOURS || 720)),
    videoHosting: {
      provider: (env.VIDEO_HOST_PROVIDER || "direct_https").trim(),
      baseUrl: (env.VIDEO_HOST_BASE_URL || "").trim(),
      tokenSecret: (env.VIDEO_HOST_TOKEN_SECRET || "").trim() || crypto.randomBytes(32).toString("hex"),
      urlTtlSeconds: Math.max(60, Number(env.VIDEO_HOST_URL_TTL_SECONDS || 14400))
    }
  };
}
