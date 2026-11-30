import { requireAuth } from "../middleware/auth.js";
import { resolvePlaybackUrl, validatePublicHttpsUrl } from "../services/videoHosting.js";
import { sendJson } from "../utils/http.js";

const VALID_CATEGORIES = new Set(["movie", "series", "anime", "documentary"]);
const VALID_LANGS = new Set(["ku", "ar", "en"]);

function normalizeLang(raw) {
  const lower = String(raw || "ku").toLowerCase();
  return VALID_LANGS.has(lower) ? lower : "ku";
}

export function hydrateMediaItem(db, row, lang, userId, config, includeEpisodes = false) {
  const translations = db
    .prepare(`SELECT lang, title, subtitle, description FROM media_translations WHERE media_id = ?`)
    .all(row.id);

  const chosen =
    translations.find((t) => t.lang === lang) ||
    translations.find((t) => t.lang === "en") ||
    translations[0] || {
      title: row.id,
      subtitle: null,
      description: ""
    };

  const progressRow = db
    .prepare(
      `SELECT MAX(progress) AS max_progress
       FROM watch_history
       WHERE user_id = ? AND media_id = ?`
    )
    .get(userId, row.id);

  let genres = [];
  try {
    const parsed = JSON.parse(row.genres_json || "[]");
    if (Array.isArray(parsed)) genres = parsed.map(String);
  } catch {
    genres = [];
  }

  const episodes = includeEpisodes
    ? db
        .prepare(
          `SELECT id, season, episode_number, title, duration_minutes, stream_url, video_host_asset_id
           FROM episodes
           WHERE media_id = ?
           ORDER BY season ASC, episode_number ASC`
        )
        .all(row.id)
        .map((ep) => ({
          id: ep.id,
          season: ep.season,
          episode_number: ep.episode_number,
          title: ep.title,
          duration_minutes: ep.duration_minutes,
          stream_url: resolvePlaybackUrl(
            { streamUrl: ep.stream_url, videoHostAssetId: ep.video_host_asset_id },
            config.videoHosting
          )
        }))
    : [];

  return {
    id: row.id,
    title: chosen.title,
    subtitle: chosen.subtitle,
    description: chosen.description,
    category: row.category,
    genres,
    release_year: row.release_year,
    rating: row.rating,
    poster_url: validatePublicHttpsUrl(row.poster_url),
    backdrop_url: validatePublicHttpsUrl(row.backdrop_url),
    stream_url: resolvePlaybackUrl(
      { streamUrl: row.stream_url, videoHostAssetId: row.video_host_asset_id },
      config.videoHosting
    ),
    progress: Number(progressRow?.max_progress || 0),
    episodes
  };
}

export async function handleCatalogRoutes(req, res, url, { db, config }) {
  const path = url.pathname;

  if (req.method === "GET" && path === "/catalog") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const categoryRaw = (url.searchParams.get("category") || "").trim().toLowerCase();
    const lang = normalizeLang(url.searchParams.get("lang"));
    const category = VALID_CATEGORIES.has(categoryRaw) ? categoryRaw : null;

    const rows = category
      ? db
          .prepare(`SELECT * FROM media_items WHERE category = ? ORDER BY created_at DESC`)
          .all(category)
      : db.prepare(`SELECT * FROM media_items ORDER BY created_at DESC`).all();

    const items = rows.map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));

    const historyRows = db
      .prepare(
        `SELECT m.* FROM watch_history h
         JOIN media_items m ON m.id = h.media_id
         WHERE h.user_id = ? AND (h.position_ms > 0 OR h.progress > 0)
         GROUP BY m.id
         ORDER BY MAX(h.updated_at) DESC
         LIMIT 15`
      )
      .all(auth.user.id);

    const continueWatching = historyRows
      .filter((r) => !category || r.category === category)
      .map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));

    const mostWatchedRows = category
      ? db
          .prepare(
            `SELECT m.*, COUNT(h.media_id) AS watch_count
             FROM media_items m
             LEFT JOIN watch_history h ON h.media_id = m.id
             WHERE m.category = ?
             GROUP BY m.id
             ORDER BY watch_count DESC, COALESCE(m.rating, 0) DESC, m.created_at DESC
             LIMIT 15`
          )
          .all(category)
      : db
          .prepare(
            `SELECT m.*, COUNT(h.media_id) AS watch_count
             FROM media_items m
             LEFT JOIN watch_history h ON h.media_id = m.id
             GROUP BY m.id
             ORDER BY watch_count DESC, COALESCE(m.rating, 0) DESC, m.created_at DESC
             LIMIT 15`
          )
          .all();

    const mostWatched = mostWatchedRows.map((row) =>
      hydrateMediaItem(db, row, lang, auth.user.id, config, false)
    );

    const featured = rows
      .filter((r) => Boolean(r.is_featured))
      .map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));

    const topWeek = rows
      .filter((r) => Boolean(r.is_top_week))
      .map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));

    const recommended = [...items]
      .sort((a, b) => (b.rating || 0) - (a.rating || 0))
      .slice(0, 15);

    const recentlyAdded = items.slice(0, 20);

    return sendJson(res, 200, {
      featured: featured.length > 0 ? featured : items.slice(0, 6),
      continue_watching: continueWatching,
      recently_added: recentlyAdded,
      most_watched: mostWatched.length > 0 ? mostWatched : items.slice(0, 12),
      recommended,
      top_week: topWeek.length > 0 ? topWeek : items.slice(0, 12),
      latest: recentlyAdded,
      items
    });
  }

  if (req.method === "GET" && path === "/catalog/search") {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const q = (url.searchParams.get("q") || "").trim();
    const categoryRaw = (url.searchParams.get("category") || "").trim().toLowerCase();
    const lang = normalizeLang(url.searchParams.get("lang"));
    const category = VALID_CATEGORIES.has(categoryRaw) ? categoryRaw : null;

    const likePattern = `%${q}%`;
    const rows = category
      ? db
          .prepare(
            `SELECT DISTINCT m.* FROM media_items m
             LEFT JOIN media_translations t ON t.media_id = m.id
             WHERE m.category = ?
               AND (? = '' OR t.title LIKE ? OR t.subtitle LIKE ? OR t.description LIKE ? OR m.genres_json LIKE ?)
             ORDER BY m.created_at DESC
             LIMIT 100`
          )
          .all(category, q, likePattern, likePattern, likePattern, likePattern)
      : db
          .prepare(
            `SELECT DISTINCT m.* FROM media_items m
             LEFT JOIN media_translations t ON t.media_id = m.id
             WHERE (? = '' OR t.title LIKE ? OR t.subtitle LIKE ? OR t.description LIKE ? OR m.genres_json LIKE ?)
             ORDER BY m.created_at DESC
             LIMIT 100`
          )
          .all(q, likePattern, likePattern, likePattern, likePattern);

    const items = rows.map((row) => hydrateMediaItem(db, row, lang, auth.user.id, config, false));
    return sendJson(res, 200, { items });
  }

  if (req.method === "GET" && path.startsWith("/catalog/")) {
    const auth = requireAuth(req, res, db);
    if (!auth) return;

    const mediaId = decodeURIComponent(path.slice("/catalog/".length));
    const lang = normalizeLang(url.searchParams.get("lang"));
    const row = db.prepare(`SELECT * FROM media_items WHERE id = ?`).get(mediaId);
    if (!row) {
      return sendJson(res, 404, { message: "Media item not found." });
    }

    return sendJson(res, 200, hydrateMediaItem(db, row, lang, auth.user.id, config, true));
  }

  return false;
}
