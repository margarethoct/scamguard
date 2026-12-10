export function readPort(value = process.env.PORT): number {
  if (value === undefined) return 3000;
  if (!/^\d+$/.test(value) || Number(value) < 1 || Number(value) > 65535) {
    throw new Error("PORT must be an integer between 1 and 65535.");
  }
  return Number(value);
}

export function readSafeBrowsingKey(value = process.env.GOOGLE_SAFE_BROWSING_API_KEY): string | undefined {
  return value?.trim() || undefined;
}
