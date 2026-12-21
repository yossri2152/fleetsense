import { PageShell } from "@/components/page-shell";
import Chat from "./chat";
import WorkOrderBox from "./work-order-box";

export default function AssistantPage() {
  return (
    <PageShell title="Assistant IA">
      <div className="space-y-6">
        <Chat />
        <WorkOrderBox />
      </div>
    </PageShell>
  );
}