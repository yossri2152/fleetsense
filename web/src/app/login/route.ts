import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { CLIENT_ID, ISSUER, REDIRECT_URI, newPkce } from "@/lib/auth";

export async function GET() {
  const { verifier, challenge, state } = newPkce();
  const jar = await cookies();
  const opts = { httpOnly: true, sameSite: "lax" as const, path: "/", maxAge: 600 };
  jar.set("fs_state", state, opts);
  jar.set("fs_verifier", verifier, opts);

  const url = new URL(`${ISSUER}/protocol/openid-connect/auth`);
  url.searchParams.set("client_id", CLIENT_ID);
  url.searchParams.set("response_type", "code");
  url.searchParams.set("scope", "openid");
  url.searchParams.set("redirect_uri", REDIRECT_URI);
  url.searchParams.set("state", state);
  url.searchParams.set("code_challenge", challenge);
  url.searchParams.set("code_challenge_method", "S256");
  return NextResponse.redirect(url);
}