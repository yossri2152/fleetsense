import { cookies } from "next/headers";
import { NextRequest, NextResponse } from "next/server";
import { APP_URL, CLIENT_ID, ISSUER, REDIRECT_URI, SESSION_COOKIE } from "@/lib/auth";

export async function GET(req: NextRequest) {
  const code = req.nextUrl.searchParams.get("code");
  const state = req.nextUrl.searchParams.get("state");
  const jar = await cookies();
  const savedState = jar.get("fs_state")?.value;
  const verifier = jar.get("fs_verifier")?.value;

  if (!code || !state || state !== savedState || !verifier) {
    return NextResponse.redirect(`${APP_URL}/login`);
  }

  const res = await fetch(`${ISSUER}/protocol/openid-connect/token`, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "authorization_code",
      client_id: CLIENT_ID,
      code,
      redirect_uri: REDIRECT_URI,
      code_verifier: verifier,
    }),
  });
  if (!res.ok) {
    return NextResponse.redirect(`${APP_URL}/login`);
  }
  const tokens = await res.json();

  jar.delete("fs_state");
  jar.delete("fs_verifier");

  const secure = process.env.NODE_ENV === "production";

  jar.set(SESSION_COOKIE, tokens.access_token, {
    httpOnly: true,
    sameSite: "lax",
    secure,
    path: "/",
    maxAge: tokens.expires_in ?? 600,
  });

  // Necessaire a la deconnexion Keycloak (id_token_hint)
  if (tokens.id_token) {
    jar.set("fs_id_token", tokens.id_token, {
      httpOnly: true,
      sameSite: "lax",
      secure,
      path: "/",
      maxAge: 1800,
    });
  }

  // Renouvellement du jeton d'acces (voir /api/auth/refresh)
  if (tokens.refresh_token) {
    jar.set("fs_refresh", tokens.refresh_token, {
      httpOnly: true,
      sameSite: "lax",
      secure,
      path: "/",
      maxAge: tokens.refresh_expires_in ?? 1800,
    });
  }

  // Ergonomie uniquement : la Gateway applique les vrais droits.
  let target = "/alerts";
  try {
    const payload = JSON.parse(
      Buffer.from(String(tokens.access_token).split(".")[1], "base64url").toString("utf8"),
    );
    const roles: string[] = payload?.realm_access?.roles ?? [];
    if (roles.includes("SALES")) target = "/orders";
  } catch {
    // jeton illisible : destination par defaut
  }

  return NextResponse.redirect(`${APP_URL}${target}`);
}