import { lookup } from "node:dns/promises";
import { ProviderError, publicAddress, safeTarget, type JsonGet } from "../src/providers/transport.js";

export const workerGet: JsonGet = async (url, signal, headers = {}) => {
  if (!safeTarget(url)) throw new ProviderError("UNAVAILABLE");
  // Credentials are only accepted for the exact Google provider endpoint.
  if (headers["X-Goog-Api-Key"] &&
      (url.origin !== "https://safebrowsing.googleapis.com" || url.pathname !== "/v5/hashes:search")) {
    throw new ProviderError("UNAVAILABLE");
  }
  const addresses = await lookup(url.hostname, { all: true });
  if (!addresses.length || !addresses.every(({ address }) => publicAddress(address))) {
    throw new ProviderError("UNAVAILABLE");
  }
  // Hostnames come from fixed providers or IANA RDAP bootstrap, never the submitted URL.
  const response = await fetch(url, {
    signal, redirect: "manual",
    headers: { Accept: "application/rdap+json, application/json", ...headers }
  });
  if (response.status !== 200) {
    await response.body?.cancel();
    return { status: response.status };
  }
  if (!response.body) throw new ProviderError("INVALID_RESPONSE");
  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let size = 0;
  try {
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      size += value.byteLength;
      if (size > 1_048_576) {
        await reader.cancel();
        throw new ProviderError("INVALID_RESPONSE");
      }
      chunks.push(value);
    }
    const contentType = response.headers.get("content-type")?.split(";")[0].trim();
    const payload = Buffer.concat(chunks, size);
    const proto = headers.Accept === "application/x-protobuf" &&
      (contentType === "application/x-protobuf" || contentType === "application/protobuf");
    return { status: response.status, body: proto ? payload : JSON.parse(payload.toString("utf8")) };
  } catch (error) {
    if (signal.aborted || error instanceof ProviderError) throw error;
    throw new ProviderError("INVALID_RESPONSE");
  } finally {
    reader.releaseLock();
  }
};
