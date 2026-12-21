import { cookies } from "next/headers";
import { NextRequest, NextResponse } from "next/server";
import { APP_URL, CLIENT_ID, ISSUER, SESSION_COOKIE } from "@/lib/auth";

// Destinations autorisees : evite une redirection ouverte via ?next=
const ALLOWED = ["/alerts", "/orders", "/map", "/assistant"];

export async function GET(req: NextRequest) {
  const next = req.nextUrl.searchParams.get("next") ?? "/alerts";
  const target = ALLOWED.includes(next) ? next : "/alerts";

  const jar = await cookies();
  const refresh = jar.get("fs_refresh")?.value;
  if (!refresh) return NextResponse.redirect(`${APP_URL}/login`);

  const res = await fetch(`${ISSUER}/protocol/openid-connect/token`, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "refresh_token",
      client_id: CLIENT_ID,
      refresh_token: refresh,
    }),
    cache: "no-store",
  });

  if (!res.ok) {
    // Refresh expire ou revoque : on nettoie pour eviter toute boucle
    jar.delete("fs_refresh");
    jar.delete(SESSION_COOKIE);
    return NextResponse.redirect(`${APP_URL}/login`);
  }

  const tokens = await res.json();
  const secure = process.env.NODE_ENV === "production";
  const base = { httpOnly: true, sameSite: "lax" as const, secure, path: "/" };

  jar.set(SESSION_COOKIE, tokens.access_token, { ...base, maxAge: tokens.expires_in ?? 600 });
  if (tokens.refresh_token) {
    jar.set("fs_refresh", tokens.refresh_token, { ...base, maxAge: tokens.refresh_expires_in ?? 1800 });
  }
  if (tokens.id_token) {
    jar.set("fs_id_token", tokens.id_token, { ...base, maxAge: 1800 });
  }
  return NextResponse.redirect(`${APP_URL}${target}`);
}