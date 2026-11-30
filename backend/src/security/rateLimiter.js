export class LoginRateLimiter {
  constructor({ windowMs = 60_000, maxAttempts = 12 } = {}) {
    this.windowMs = windowMs;
    this.maxAttempts = maxAttempts;
    this.buckets = new Map();
  }

  checkAndRecord(key) {
    const now = Date.now();
    const cutoff = now - this.windowMs;
    const entries = (this.buckets.get(key) || []).filter((ts) => ts > cutoff);
    if (entries.length >= this.maxAttempts) {
      this.buckets.set(key, entries);
      return false;
    }
    entries.push(now);
    this.buckets.set(key, entries);
    return true;
  }

  clear(key) {
    this.buckets.delete(key);
  }
}
