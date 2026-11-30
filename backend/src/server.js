import fs from "node:fs";
import http from "node:http";
import https from "node:https";
import { handleAdminRoutes } from "./routes/adminRoutes.js";
import { handleAuthRoutes } from "./routes/authRoutes.js";
import { handleCatalogRoutes } from "./routes/catalogRoutes.js";
import { handleUserRoutes } from "./routes/userRoutes.js";
import { LoginRateLimiter } from "./security/rateLimiter.js";
import { applySecurityHeaders, sendJson } from "./utils/http.js";

export function createKalarFlixHandler({ db, config }) {
  const loginLimiter = new LoginRateLimiter();

  return async (req, res) => {
    try {
      applySecurityHeaders(req, res, config);

      if (req.method === "OPTIONS") {
        res.writeHead(204);
        res.end();
        return;
      }

      const url = new URL(req.url || "/", `https://${req.headers.host || "localhost"}`);

      if (req.method === "GET" && url.pathname === "/health") {
        return sendJson(res, 200, {
          status: "ok",
          service: "kalar-flix-backend",
          video_provider: config.videoHosting.provider
        });
      }

      if (await handleAuthRoutes(req, res, url, { db, config, loginLimiter }) !== false) return;
      if (await handleCatalogRoutes(req, res, url, { db, config }) !== false) return;
      if (await handleUserRoutes(req, res, url, { db, config }) !== false) return;
      if (await handleAdminRoutes(req, res, url, { db, config }) !== false) return;

      return sendJson(res, 404, { message: "Endpoint not found." });
    } catch (err) {
      const code = Number(err.statusCode || 500);
      return sendJson(res, code, {
        message: code >= 500 ? "Internal server error." : err.message
      });
    }
  };
}

export function createKalarFlixServer({ db, config }) {
  const handler = createKalarFlixHandler({ db, config });
  if (config.tlsCertPath && config.tlsKeyPath) {
    const tlsOptions = {
      cert: fs.readFileSync(config.tlsCertPath),
      key: fs.readFileSync(config.tlsKeyPath)
    };
    return { server: https.createServer(tlsOptions, handler), isHttps: true };
  }
  return { server: http.createServer(handler), isHttps: false };
}
