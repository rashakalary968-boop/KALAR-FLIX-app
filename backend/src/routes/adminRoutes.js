import crypto from "node:crypto";
import { requireAdmin } from "../middleware/auth.js";
import { hashPassword } from "../security/crypto.js";
import { validatePublicHttpsUrl } from "../services/videoHosting.js";
import { readJsonBody, sendJson } from "../utils/http.js";

const ALLOWED_STATUSES = new Set(["active", "expired", "blocked"]);
const ALLOWED_CATEGORIES = new Set(["movie", "series", "anime", "documentary"]);

export async function handleAdminRoutes(req, res, url, { db, config }) {
  const path = url.pathname;
  if (!path.startsWith("/admin/")) return false;

  if (!requireAdmin(req, res, config)) return;

  // Create customer account (never seeds test accounts)
  if (req.method === "POST" && path === "/admin/users") {
    const body = await readJsonBody(req);
    const username = typeof body.username === "string" ? body.username.trim() : "";
    const password = typeof body.password === "string" ? body.password : "";
    const displayName = typeof body.display_name === "string" ? body.display_name.trim() : null;
    const status = typeof body.status === "string" ? body.status.toLowerCase() : "active";
    const expiresAt = typeof body.expires_at === "string" ? body.expires_at.trim() : "";

    if (!username || !password || !expiresAt || !Number.isFinite(Date.parse(expiresAt))) {
      return sendJson(res, 400, {
        message: "username, password (>=4 chars), and valid ISO expires_at timestamp are required."
      });
    }
    if (!ALLOWED_STATUSES.has(status)) {
      return sendJson(res, 400, { message: "status must be active, expired, or blocked." });
    }

    const avatarUrl = validatePublicHttpsUrl(body.avatar_url);
    const { salt, hash } = hashPassword(password);

    try {
      db.prepare(
        `INSERT INTO users (username, display_name, avatar_url, password_hash, password_salt, status, expires_at)
         VALUES (?, ?, ?, ?, ?, ?, ?)`
      ).run(username, displayName, avatarUrl, hash, salt, status, expiresAt);
    } catch (err) {
      if (String(err.message).includes("UNIQUE")) {
        return sendJson(res, 409, { message: "Username already exists." });
      }
      throw err;
    }

    return sendJson(res, 201, {
      success: true,
      username,
      status,
      expires_at: expiresAt
    });
  }

  // Update customer status, expiration date, or password
  if (req.method === "PATCH" && path.startsWith("/admin/users/")) {
    const targetUsername = decodeURIComponent(path.slice("/admin/users/".length)).trim();
    const existing = db
      .prepare(`SELECT id, username, status, expires_at FROM users WHERE LOWER(username) = LOWER(?)`)
      .get(targetUsername);
    if (!existing) {
      return sendJson(res, 404, { message: "User not found." });
    }

    const body = await readJsonBody(req);
    const nextStatus =
      typeof body.status === "string" ? body.status.toLowerCase() : existing.status;
    const nextExpiresAt =
      typeof body.expires_at === "string" ? body.expires_at.trim() : existing.expires_at;

    if (!ALLOWED_STATUSES.has(nextStatus) || !Number.isFinite(Date.parse(nextExpiresAt))) {
      return sendJson(res, 400, { message: "Invalid status or expires_at timestamp." });
    }

    if (typeof body.password === "string" && body.password.length >= 4) {
      const { salt, hash } = hashPassword(body.password);
      db.prepare(
        `UPDATE users
         SET status = ?, expires_at = ?, password_hash = ?, password_salt = ?,
             updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
         WHERE id = ?`
      ).run(nextStatus, nextExpiresAt, hash, salt, existing.id);
    } else {
      db.prepare(
        `UPDATE users
         SET status = ?, expires_at = ?,
             updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
         WHERE id = ?`
      ).run(nextStatus, nextExpiresAt, existing.id);
    }

    if (nextStatus !== "active") {
      db.prepare(
        `UPDATE sessions SET revoked_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
         WHERE user_id = ? AND revoked_at IS NULL`
      ).run(existing.id);
    }

    return sendJson(res, 200, {
      success: true,
      username: existing.username,
      status: nextStatus,
      expires_at: nextExpiresAt
    });
  }

  // Add or update movie/series/anime/documentary dynamically (no APK update required)
  if (req.method === "POST" && path === "/admin/media") {
    const body = await readJsonBody(req);
    const id =
      typeof body.id === "string" && body.id.trim()
        ? body.id.trim()
        : `media_${crypto.randomBytes(6).toString("hex")}`;
    const category = String(body.category || "movie").toLowerCase();
    if (!ALLOWED_CATEGORIES.has(category)) {
      return sendJson(res, 400, { message: "category must be movie, series, anime, or documentary." });
    }

    const posterUrl = body.poster_url ? validatePublicHttpsUrl(body.poster_url) : null;
    const backdropUrl = body.backdrop_url ? validatePublicHttpsUrl(body.backdrop_url) : null;
    const streamUrl = body.stream_url ? validatePublicHttpsUrl(body.stream_url) : null;
    if (body.poster_url && !posterUrl) {
      return sendJson(res, 400, { message: "poster_url must be a valid public https:// URL." });
    }
    if (body.backdrop_url && !backdropUrl) {
      return sendJson(res, 400, { message: "backdrop_url must be a valid public https:// URL." });
    }
    if (body.stream_url && !streamUrl) {
      return sendJson(res, 400, { message: "stream_url must be a valid public https:// URL." });
    }

    const videoHostAssetId =
      typeof body.video_host_asset_id === "string" ? body.video_host_asset_id.trim() : null;
    const releaseYear = body.release_year != null ? Number(body.release_year) : null;
    const rating = body.rating != null ? Number(body.rating) : null;
    const genres = Array.isArray(body.genres) ? body.genres.map(String) : [];
    const isFeatured = body.is_featured ? 1 : 0;
    const isTopWeek = body.is_top_week ? 1 : 0;

    db.prepare(
      `INSERT INTO media_items (
         id, category, release_year, rating, poster_url, backdrop_url,
         stream_url, video_host_asset_id, genres_json, is_featured, is_top_week
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT(id) DO UPDATE SET
         category = excluded.category,
         release_year = excluded.release_year,
         rating = excluded.rating,
         poster_url = excluded.poster_url,
         backdrop_url = excluded.backdrop_url,
         stream_url = excluded.stream_url,
         video_host_asset_id = excluded.video_host_asset_id,
         genres_json = excluded.genres_json,
         is_featured = excluded.is_featured,
         is_top_week = excluded.is_top_week,
         updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')`
    ).run(
      id,
      category,
      releaseYear,
      rating,
      posterUrl,
      backdropUrl,
      streamUrl,
      videoHostAssetId,
      JSON.stringify(genres),
      isFeatured,
      isTopWeek
    );

    const translations = Array.isArray(body.translations) && body.translations.length > 0
      ? body.translations
      : [
          {
            lang: "ku",
            title: String(body.title || id),
            subtitle: body.subtitle ? String(body.subtitle) : null,
            description: String(body.description || "")
          },
          {
            lang: "en",
            title: String(body.title || id),
            subtitle: body.subtitle ? String(body.subtitle) : null,
            description: String(body.description || "")
          }
        ];

    const upsertTrans = db.prepare(
      `INSERT INTO media_translations (media_id, lang, title, subtitle, description)
       VALUES (?, ?, ?, ?, ?)
       ON CONFLICT(media_id, lang) DO UPDATE SET
         title = excluded.title,
         subtitle = excluded.subtitle,
         description = excluded.description`
    );

    for (const tr of translations) {
      const trLang = String(tr.lang || "en").toLowerCase();
      if (!["ku", "ar", "en"].includes(trLang)) continue;
      upsertTrans.run(
        id,
        trLang,
        String(tr.title || id),
        tr.subtitle != null ? String(tr.subtitle) : null,
        String(tr.description || "")
      );
    }

    if (Array.isArray(body.episodes)) {
      const upsertEp = db.prepare(
        `INSERT INTO episodes (id, media_id, season, episode_number, title, duration_minutes, stream_url, video_host_asset_id)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)
         ON CONFLICT(id) DO UPDATE SET
           season = excluded.season,
           episode_number = excluded.episode_number,
           title = excluded.title,
           duration_minutes = excluded.duration_minutes,
           stream_url = excluded.stream_url,
           video_host_asset_id = excluded.video_host_asset_id`
      );
      for (const ep of body.episodes) {
        const epStream = ep.stream_url ? validatePublicHttpsUrl(ep.stream_url) : null;
        if (ep.stream_url && !epStream) {
          return sendJson(res, 400, { message: "Episode stream_url must be a valid public https:// URL." });
        }
        upsertEp.run(
          String(ep.id || `${id}_s${ep.season || 1}e${ep.episode_number}`),
          id,
          Number(ep.season || 1),
          Number(ep.episode_number || 1),
          String(ep.title || `Episode ${ep.episode_number || 1}`),
          ep.duration_minutes != null ? Number(ep.duration_minutes) : null,
          epStream,
          typeof ep.video_host_asset_id === "string" ? ep.video_host_asset_id.trim() : null
        );
      }
    }

    return sendJson(res, 201, { success: true, id });
  }

  if (req.method === "DELETE" && path.startsWith("/admin/media/")) {
    const id = decodeURIComponent(path.slice("/admin/media/".length)).trim();
    db.prepare(`DELETE FROM media_items WHERE id = ?`).run(id);
    return sendJson(res, 200, { success: true, deleted_id: id });
  }

  return false;
}
