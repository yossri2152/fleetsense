import type { ReactNode } from "react";

const LINK = "underline-offset-4 hover:underline";

export function PageShell({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="min-h-screen">
      <header className="bg-primary text-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-8 py-3">
          <span className="font-bold">FleetSense</span>
          <nav className="flex gap-4 text-sm">
            <a href="/alerts" className={LINK}>Alertes</a>
            <a href="/orders" className={LINK}>Commandes</a>
            <a href="/map" className={LINK}>Carte</a>
            <a href="/assistant" className={LINK}>Assistant</a>
            <a href="/logout" className={LINK}>Deconnexion</a>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-5xl p-8">
        <h1 className="mb-6 text-2xl font-bold">{title}</h1>
        {children}
      </main>
    </div>
  );
}