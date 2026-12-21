import { PageShell } from "@/components/page-shell";
import Chat from "./chat";

export default function AssistantPage() {
  return (
    <PageShell title="Assistant IA">
      <Chat />
    </PageShell>
  );
}