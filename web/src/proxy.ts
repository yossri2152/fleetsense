import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

// Verification optimiste uniquement : la vraie autorisation est faite par la Gateway.
export function proxy(request: NextRequest) {
  if (!request.cookies.get("fs_token")) {
    return NextResponse.redirect(new URL("/login", request.url));
  }
  return NextResponse.next();
}

export const config = {
  matcher: ["/alerts/:path*", "/orders/:path*"],
};