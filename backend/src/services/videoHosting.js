import crypto from "node:crypto";
import net from "node:net";

function isPrivateOrLoopbackHost(hostname) {
  const lower = hostname.toLowerCase();
  if (
    lower === "localhost" ||
    lower.endsWith(".localhost") ||
    lower === "metadata.google.internal" ||
    lower.endsWith(".internal")
  ) {
    return true;
  }

  const ipType = net.isIP(lower);
  if (ipType === 4) {
    const parts = lower.split(".").map(Number);
    const [a, b] = parts;
    if (a === 10 || a === 127 || a === 0) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
  } else if (ipType === 6) {
    if (lower === "::1" || lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd")) {
      return true;
    }
  }
  return false;
}

export function validatePublicHttpsUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== "string") return null;
  const trimmed = rawUrl.trim();
  if (!trimmed) return null;
  let parsed;
  try {
    parsed = new URL(trimmed);
  } catch {
    return null;
  }
  if (parsed.protocol !== "https:") return null;
  if (!parsed.hostname || isPrivateOrLoopbackHost(parsed.hostname)) return null;
  return parsed.toString();
}

/**
 * Resolves a playable HTTPS stream URL from either a stored direct HTTPS link
 * or a configured external Video Hosting provider asset ID (Bunny Stream,
 * Cloudflare Stream, or Signed CDN).
 */
export function resolvePlaybackUrl({ streamUrl, videoHostAssetId }, videoHostingConfig) {
  const safeDirect = validatePublicHttpsUrl(streamUrl);
  if (safeDirect && videoHostingConfig.provider !== "signed_cdn") {
    return safeDirect;
  }

  const assetId = (videoHostAssetId || "").trim();
  const baseUrl = validatePublicHttpsUrl(videoHostingConfig.baseUrl);
  const exp = Math.floor(Date.now() / 1000) + videoHostingConfig.urlTtlSeconds;

  if (videoHostingConfig.provider === "bunny_stream" && baseUrl && assetId) {
    const pathPart = `/${encodeURIComponent(assetId)}/playlist.m3u8`;
    const token = crypto
      .createHash("sha256")
      .update(`${videoHostingConfig.tokenSecret}${pathPart}${exp}`)
      .digest("base64url");
    return `${baseUrl.replace(/\/$/, "")}${pathPart}?token=${token}&expires=${exp}`;
  }

  if (videoHostingConfig.provider === "cloudflare_stream" && baseUrl && assetId) {
    const token = crypto
      .createHmac("sha256", videoHostingConfig.tokenSecret)
      .update(`${assetId}.${exp}`)
      .digest("base64url");
    return `${baseUrl.replace(/\/$/, "")}/${encodeURIComponent(assetId)}/manifest/video.m3u8?token=${token}&exp=${exp}`;
  }

  if (videoHostingConfig.provider === "signed_cdn" && safeDirect) {
    const parsed = new URL(safeDirect);
    const sig = crypto
      .createHmac("sha256", videoHostingConfig.tokenSecret)
      .update(`${parsed.pathname}:${exp}`)
      .digest("hex");
    parsed.searchParams.set("exp", String(exp));
    parsed.searchParams.set("sig", sig);
    return parsed.toString();
  }

  return safeDirect;
}
