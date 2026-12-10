import protobuf from "protobufjs";
import { ProviderError, object } from "./transport.js";

// Field numbers from google/security/safebrowsing/v5/safebrowsing.proto.
const schema = protobuf.parse(`
  syntax = "proto3";
  message Duration { int64 seconds = 1; int32 nanos = 2; }
  message Detail { int32 threat_type = 1; repeated int32 attributes = 2; }
  message Hash { bytes full_hash = 1; repeated Detail full_hash_details = 2; }
  message SearchHashesResponse { repeated Hash full_hashes = 1; Duration cache_duration = 2; }
`).root.lookupType("SearchHashesResponse");
const threatTypes = ["", "MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"];

export function decodeHashResponse(payload: Buffer): unknown {
  try {
    const message = schema.toObject(schema.decode(payload), { longs: String, arrays: true, bytes: String });
    const duration = object(message.cacheDuration);
    if (!duration) throw new ProviderError("INVALID_RESPONSE");
    const seconds = duration.seconds ?? "0";
    const nanos = duration.nanos ?? 0;
    if (typeof seconds !== "string" || !/^\d{1,12}$/.test(seconds) ||
      typeof nanos !== "number" || !Number.isInteger(nanos) || nanos < 0 || nanos > 999_999_999) {
      throw new ProviderError("INVALID_RESPONSE");
    }
    return {
      cacheDuration: seconds + (nanos ? "." + String(nanos).padStart(9, "0") : "") + "s",
      fullHashes: (message.fullHashes as Array<Record<string, unknown>>).map(hash => ({
        fullHash: hash.fullHash,
        fullHashDetails: (hash.fullHashDetails as Array<Record<string, unknown>>).map(detail => ({
          threatType: typeof detail.threatType === "number" ? threatTypes[detail.threatType] : undefined,
          attributes: detail.attributes
        }))
      }))
    };
  } catch {
    throw new ProviderError("INVALID_RESPONSE");
  }
}
