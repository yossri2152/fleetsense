import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

// Verification optimiste uniquement : la vraie autorisation est faite par la Gateway.
export function proxy(request: NextRequest) {
  if (request.cookies.get("fs_token")) {
    return NextResponse.next();
  }
  // Jeton expire mais refresh token present : on renouvelle puis on revient ici
  if (request.cookies.get("fs_refresh")) {
    const url = new URL("/api/auth/refresh", request.url);
    url.searchParams.set("next", request.nextUrl.pathname);
    return NextResponse.redirect(url);
  }
  return NextResponse.redirect(new URL("/login", request.url));
}

export const config = {
  matcher: [
    "/alerts/:path*",
    "/orders/:path*",
    "/map/:path*",
    "/shipments/:path*",
    "/assistant/:path*",
  ],
};