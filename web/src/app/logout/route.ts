import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { APP_URL, CLIENT_ID, ISSUER, SESSION_COOKIE } from "@/lib/auth";

export async function GET() {
  const jar = await cookies();
  const idToken = jar.get("fs_id_token")?.value;

  jar.delete(SESSION_COOKIE);
  jar.delete("fs_id_token");
  jar.delete("fs_refresh");

  const url = new URL(`${ISSUER}/protocol/openid-connect/logout`);
  url.searchParams.set("client_id", CLIENT_ID);
  url.searchParams.set("post_logout_redirect_uri", `${APP_URL}/`);
  if (idToken) {
    url.searchParams.set("id_token_hint", idToken);
  }
  return NextResponse.redirect(url);
}