"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

export default function LiveRefresh() {
  const router = useRouter();

  useEffect(() => {
    const es = new EventSource("/api/alerts/stream");
    const renew = () => {
      es.close();
      window.location.href = "/api/auth/refresh?next=/alerts";
    };
    es.addEventListener("change", () => router.refresh());
    es.addEventListener("unauthorized", renew);
    // 401 au demarrage du flux : EventSource se ferme definitivement
    es.addEventListener("error", () => {
      if (es.readyState === EventSource.CLOSED) renew();
    });
    return () => es.close();
  }, [router]);

  return null;
}