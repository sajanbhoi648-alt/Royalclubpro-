import type { KeyboardEvent, ReactNode } from "react";
import { Panel } from "./Panel";

export function StatCard({
  title,
  value,
  subtitle,
  onClick,
}: {
  title: string;
  value?: string;
  subtitle?: string;
  /** When set, the whole card is clickable and opens the related page. */
  onClick?: () => void;
}): ReactNode {
  const body = (
    <>
      <strong className="statValue">{value ?? "—"}</strong>
      {subtitle ? <small className="statSubValue">{subtitle}</small> : null}
    </>
  );
  if (!onClick) return <Panel title={title}>{body}</Panel>;

  const handleKeyDown = (event: KeyboardEvent<HTMLElement>): void => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      onClick();
    }
  };

  return (
    <section
      className="panel statCardClickable"
      role="button"
      tabIndex={0}
      aria-label={`Open ${title}`}
      onClick={onClick}
      onKeyDown={handleKeyDown}
    >
      <h2>
        {title}
        <span className="statCardArrow" aria-hidden="true">
          {" "}
          ›
        </span>
      </h2>
      {body}
    </section>
  );
}
