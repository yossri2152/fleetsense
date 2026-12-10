const STYLES: Record<string, string> = {
  CRITICAL: "bg-danger text-white",
  WARNING: "bg-accent text-black",
  INFO: "bg-muted text-white",
  OPEN: "border border-danger text-danger",
  ACKNOWLEDGED: "border border-success text-success",
  RESOLVED: "border border-line text-muted",
};
const LABELS: Record<string, string> = {
  CRITICAL: "! Critique",
  WARNING: "Attention",
  INFO: "Info",
  OPEN: "Ouverte",
  ACKNOWLEDGED: "Prise en charge",
  RESOLVED: "Resolue",
};

// Toujours couleur + libelle : jamais la couleur seule (accessibilite).
export function StatusBadge({ value }: { value: string }) {
  return (
    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${STYLES[value] ?? "border border-line"}`}>
      {LABELS[value] ?? value}
    </span>
  );
}