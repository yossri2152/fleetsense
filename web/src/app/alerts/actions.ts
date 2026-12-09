"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { revalidatePath } from "next/cache";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";

export async function ackAlert(formData: FormData) {
  const id = Number(formData.get("id"));
  if (!Number.isInteger(id) || id <= 0) return;

  // Re-verifier la session dans l'action : ne jamais faire confiance au client
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) redirect("/login");

  const res = await fetch(`${GATEWAY_URL}/api/alerts/${id}/ack`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  if (res.status === 401) redirect("/login");

  revalidatePath("/alerts");
}