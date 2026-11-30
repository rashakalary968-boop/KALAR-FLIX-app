import { requireAuth } from "../middleware/auth.js";
import { hydrateMediaItem } from "./catalogRoutes.js";
import { readJsonBody, sendJson } from "../utils/http.js";

function loadUserFavorites(db, userId, lang, config) {
  const rows = db
    .prepare(
      `SELECT m.* FROM favorites f
       JOIN media_items m ON m.id = f.media_id
       WHERE f.user_id = ?
       ORDER BY f.created_at DESC`
    )
    .all(userId);

  return {
    media_ids: rows.map((r) => r.id),
    items: rows.map((r) => hydrateMediaItem(db, r, lang, userId, config, false))
  };
}

export async function handleUserRoutes(req, res, url, { db, config }) {
  const path = url.pathname;
  const lang = String(url.searchParams.get("lang") || "ku").toLowerCase();

  if (req.method === "GET" && path === "/user/favorites") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;
    return sendJson(res, 200, loadUserFavorites(db, auth.user.id, lang, config));
  }

  if (req.method === "POST" && path === "/user/favorites") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const body = await readJsonBody(req);
    const mediaId = typeof body.media_id === "string" ? body.media_id.trim() : "";
    if (!mediaId) {
      return sendJson(res, 400, { message: "media_id is required." });
    }

    const exists = db.prepare(`SELECT id FROM media_items WHERE id = ?`).get(mediaId);
    if (!exists) {
      return sendJson(res, 404, { message: "Media item not found." });
    }

    db.prepare(`INSERT OR IGNORE INTO favorites (user_id, media_id) VALUES (?, ?)`).run(
      auth.user.id,
      mediaId
    );
    return sendJson(res, 200, loadUserFavorites(db, auth.user.id, lang, config));
  }

  if (req.method === "DELETE" && path === "/user/favorites") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    db.prepare(`DELETE FROM favorites WHERE user_id = ?`).run(auth.user.id);
    return sendJson(res, 200, loadUserFavorites(db, auth.user.id, lang, config));
  }

  if (req.method === "DELETE" && path.startsWith("/user/favorites/")) {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const mediaId = decodeURIComponent(path.slice("/user/favorites/".length)).trim();
    db.prepare(`DELETE FROM favorites WHERE user_id = ? AND media_id = ?`).run(
      auth.user.id,
      mediaId
    );
    return sendJson(res, 200, loadUserFavorites(db, auth.user.id, lang, config));
  }

  if (req.method === "GET" && path === "/user/history") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const history = db
      .prepare(
        `SELECT media_id, NULLIF(episode_id, '') AS episode_id, position_ms, duration_ms, progress, updated_at
         FROM watch_history
         WHERE user_id = ?
         ORDER BY updated_at DESC
         LIMIT 50`
      )
      .all(auth.user.id);

    const mediaRows = db
      .prepare(
        `SELECT m.* FROM watch_history h
         JOIN media_items m ON m.id = h.media_id
         WHERE h.user_id = ?
         GROUP BY m.id
         ORDER BY MAX(h.updated_at) DESC
         LIMIT 50`
      )
      .all(auth.user.id);

    const items = mediaRows.map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));
    return sendJson(res, 200, { history, items });
  }

  if (req.method === "DELETE" && path === "/user/history/continue") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    db.prepare(`UPDATE watch_history SET position_ms = 0, progress = 0 WHERE user_id = ?`).run(
      auth.user.id
    );
    return sendJson(res, 200, { success: true, cleared: "continue_watching" });
  }

  if (req.method === "DELETE" && path === "/user/history") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    db.prepare(`DELETE FROM watch_history WHERE user_id = ?`).run(auth.user.id);
    return sendJson(res, 200, { success: true, cleared: "watch_history" });
  }

  if (req.method === "POST" && path === "/user/history") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const body = await readJsonBody(req);
    const mediaId = typeof body.media_id === "string" ? body.media_id.trim() : "";
    const episodeId = typeof body.episode_id === "string" ? body.episode_id.trim() : "";
    const positionMs = Math.max(0, Number(body.position_ms || 0));
    const durationMs = Math.max(0, Number(body.duration_ms || 0));

    if (!mediaId) {
      return sendJson(res, 400, { message: "media_id is required." });
    }

    const exists = db.prepare(`SELECT id FROM media_items WHERE id = ?`).get(mediaId);
    if (!exists) {
      return sendJson(res, 404, { message: "Media item not found." });
    }

    const progress =
      durationMs > 0 ? Math.min(1, Math.max(0, Number((positionMs / durationMs).toFixed(4)))) : 0;

    db.prepare(
      `INSERT INTO watch_history (user_id, media_id, episode_id, position_ms, duration_ms, progress, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
       ON CONFLICT(user_id, media_id, episode_id) DO UPDATE SET
         position_ms = excluded.position_ms,
         duration_ms = excluded.duration_ms,
         progress = excluded.progress,
         updated_at = excluded.updated_at`
    ).run(auth.user.id, mediaId, episodeId, Math.round(positionMs), Math.round(durationMs), progress);

    return sendJson(res, 200, { success: true, media_id: mediaId, progress });
  }

  return false;
}
