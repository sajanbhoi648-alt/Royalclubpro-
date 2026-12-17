import type { ReactNode } from "react";

type BadgeTone = "active" | "off" | "pending";

export function Badge({
  tone = "active",
  children,
}: {
  tone?: BadgeTone;
  children: ReactNode;
}): ReactNode {
  const className =
    tone === "off" ? "badge off" : tone === "pending" ? "badge pending" : "badge";
  return <span className={className}>{children}</span>;
}
