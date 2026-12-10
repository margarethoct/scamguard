import protobuf from "protobufjs/minimal.js";
import { ProviderError } from "./transport.js";

const { Reader } = protobuf;
type WireReader = ReturnType<typeof Reader.create>;
const threatTypes = ["", "MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"];

function fields(input: WireReader, read: (field: number, wire: number) => boolean) {
  while (input.pos < input.len) {
    const tag = input.uint32();
    if (tag >>> 3 === 0) throw new ProviderError("INVALID_RESPONSE");
    if (!read(tag >>> 3, tag & 7)) input.skipType(tag & 7);
  }
}

function duration(input: WireReader) {
  let seconds = "0";
  let nanos = 0;
  fields(input, (field, wire) => {
    if (wire === 0 && field === 1) seconds = input.int64().toString();
    else if (wire === 0 && field === 2) nanos = input.int32();
    else return false;
    return true;
  });
  if (!/^\d{1,12}$/.test(seconds) || nanos < 0 || nanos > 999_999_999) {
    throw new ProviderError("INVALID_RESPONSE");
  }
  return seconds + (nanos ? "." + String(nanos).padStart(9, "0") : "") + "s";
}

function detail(input: WireReader) {
  let threatType: string | undefined;
  const attributes: number[] = [];
  fields(input, (field, wire) => {
    if (wire === 0 && field === 1) threatType = threatTypes[input.int32()];
    else if (wire === 0 && field === 2) attributes.push(input.int32());
    else if (wire === 2 && field === 2) {
      const packed = Reader.create(input.bytes());
      while (packed.pos < packed.len) attributes.push(packed.int32());
    } else return false;
    return true;
  });
  return { threatType, attributes };
}

function hash(input: WireReader) {
  let fullHash: string | undefined;
  const fullHashDetails: ReturnType<typeof detail>[] = [];
  fields(input, (field, wire) => {
    if (wire === 2 && field === 1) fullHash = Buffer.from(input.bytes()).toString("base64");
    else if (wire === 2 && field === 2) fullHashDetails.push(detail(Reader.create(input.bytes())));
    else return false;
    return true;
  });
  return { fullHash, fullHashDetails };
}

// Direct wire decoding avoids protobufjs reflection code generation on Workers.
export function decodeHashResponse(payload: Buffer): unknown {
  try {
    const input = Reader.create(payload);
    let cacheDuration: string | undefined;
    const fullHashes: ReturnType<typeof hash>[] = [];
    fields(input, (field, wire) => {
      if (wire === 2 && field === 1) fullHashes.push(hash(Reader.create(input.bytes())));
      else if (wire === 2 && field === 2) cacheDuration = duration(Reader.create(input.bytes()));
      else return false;
      return true;
    });
    if (cacheDuration === undefined) throw new ProviderError("INVALID_RESPONSE");
    return { cacheDuration, fullHashes };
  } catch {
    throw new ProviderError("INVALID_RESPONSE");
  }
}
