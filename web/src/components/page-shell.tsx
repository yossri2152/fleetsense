import type { ReactNode } from "react";

export function PageShell({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="min-h-screen">
      <header className="bg-primary text-white">
        <div className="mx-auto flex max-w-3xl items-center justify-between px-8 py-3">
          <span className="font-bold">FleetSense</span>
          <nav className="flex gap-4 text-sm">
            <a href="/alerts" className="underline-offset-4 hover:underline">Alertes</a>
            <a href="/orders" className="underline-offset-4 hover:underline">Commandes</a>
            <a href="/logout" className="underline-offset-4 hover:underline">Deconnexion</a>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-3xl p-8">
        <h1 className="mb-6 text-2xl font-bold">{title}</h1>
        {children}
      </main>
    </div>
  );
}