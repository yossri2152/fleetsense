import "server-only";
import { createHash, randomBytes } from "node:crypto";

export const ISSUER = process.env.KEYCLOAK_ISSUER!;
export const CLIENT_ID = process.env.KEYCLOAK_CLIENT_ID!;
export const APP_URL = process.env.APP_URL!;
export const GATEWAY_URL = process.env.GATEWAY_URL!;
export const REDIRECT_URI = `${APP_URL}/api/auth/callback`;

export const SESSION_COOKIE = "fs_token";

const b64url = (b: Buffer) =>
  b.toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");

export function newPkce() {
  const verifier = b64url(randomBytes(32));
  const challenge = b64url(createHash("sha256").update(verifier).digest());
  return { verifier, challenge, state: b64url(randomBytes(16)) };
}