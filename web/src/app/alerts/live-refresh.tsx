"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

export default function LiveRefresh() {
  const router = useRouter();

  useEffect(() => {
    const es = new EventSource("/api/alerts/stream");
    es.addEventListener("change", () => router.refresh());
    es.addEventListener("unauthorized", () => {
      es.close();
      window.location.href = "/login";
    });
    return () => es.close();
  }, [router]);

  return null;
}