import { useRef, useState, type ReactNode } from "react";
import { api, newRequestKey, rupees } from "../../api";
import { Button } from "../atoms";

type WithdrawalStatus = "pending" | "approved" | "rejected";

export function withdrawalStatusTone(
  status: WithdrawalStatus
): "pending" | "off" | "active" {
  return status === "pending"
    ? "pending"
    : status === "rejected"
    ? "off"
    : "active";
}

export function useWithdrawalAction<
  Item extends { _id: string; amountPaise: number; userName: string },
>({
  reload,
  onChanged,
  onError,
  rejectReasonPrompt = "Optional rejection reason (shown in notification):",
  approvedText = "approved and debited.",
}: {
  reload: () => Promise<void>;
  onChanged: (message: string) => void;
  onError: (cause: unknown) => void;
  rejectReasonPrompt?: string;
  approvedText?: string;
}): {
  busyId: string | null;
  handleAction: (item: Item, action: "accept" | "reject") => Promise<void>;
} {
  const [busyId, setBusyId] = useState<string | null>(null);
  const busyRef = useRef(false);

  const handleAction = async (
    item: Item,
    action: "accept" | "reject"
  ): Promise<void> => {
    const promptLabel =
      action === "accept"
        ? `Approve withdrawal of ${rupees(item.amountPaise)} for ${item.userName}?`
        : `Reject withdrawal of ${rupees(item.amountPaise)} for ${item.userName}? Any held amount will be refunded to their wallet.`;
    if (!window.confirm(promptLabel)) return;
    const note =
      action === "reject" ? window.prompt(rejectReasonPrompt, "") ?? "" : "";
    if (busyRef.current) return;
    busyRef.current = true;
    setBusyId(item._id);
    try {
      await api(`/admin/withdrawals/${item._id}/${action}`, {
        method: "POST",
        headers: { "Idempotency-Key": newRequestKey() },
        body: JSON.stringify(note.trim() ? { note: note.trim() } : {}),
      });
      onChanged(
        `Withdrawal of ${rupees(item.amountPaise)} ${
          action === "accept" ? approvedText : "rejected."
        }`
      );
      await reload();
    } catch (cause) {
      onError(cause);
    } finally {
      busyRef.current = false;
      setBusyId(null);
    }
  };

  return { busyId, handleAction };
}

export function WithdrawalActionCell<
  Item extends { _id: string; status: WithdrawalStatus },
>({
  row,
  canApprove,
  busyId,
  handleAction,
  fallback,
}: {
  row: Item;
  canApprove: boolean;
  busyId: string | null;
  handleAction: (item: Item, action: "accept" | "reject") => Promise<void>;
  fallback: ReactNode;
}): ReactNode {
  return (
    <td className="actions">
      {row.status === "pending" && canApprove ? (
        <>
          <Button
            className="btnAccept"
            disabled={busyId === row._id}
            onClick={() => void handleAction(row, "accept")}
          >
            Accept
          </Button>
          <Button
            className="btnReject"
            disabled={busyId === row._id}
            onClick={() => void handleAction(row, "reject")}
          >
            Reject
          </Button>
        </>
      ) : (
        fallback
      )}
    </td>
  );
}
