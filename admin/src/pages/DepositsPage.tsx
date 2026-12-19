import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { api, newRequestKey, rupees, type DepositListResponse, type DepositRequestItem } from "../api";
import { Badge, Button } from "../components/atoms";
import { DataTable, Pager, Panel, SummaryStrip, paginateRows } from "../components/molecules";
import { TransactionHistoryView } from "../components/organisms";
import type { ActionProps } from "../navigation";

/**
 * App deposit requests land here. A request only reaches the wallet after an
 * admin approves it, so this list must show every request, not only credits.
 */
export function DepositsPage({ onChanged, onError }: ActionProps): ReactNode {
  const [requests, setRequests] = useState<DepositRequestItem[]>([]);
  const [page, setPage] = useState(1);
  const [busyId, setBusyId] = useState<string | null>(null);
  const busyRef = useRef(false);

  const load = useCallback(async (quiet = false): Promise<void> => {
    try {
      const res = await api<DepositListResponse>("/admin/deposits?page=1&pageSize=100");
      setRequests(res.rows);
    } catch (cause) {
      // A quiet poll keeps the last good list and shows no error popup.
      if (!quiet) onError(cause);
    }
  }, [onError]);

  useEffect(() => {
    void load();
  }, [load]);

  // New deposit requests appear on their own every 10 seconds.
  useEffect(() => {
    const timer = window.setInterval(() => {
      if (!busyRef.current) void load(true);
    }, 10_000);
    return () => window.clearInterval(timer);
  }, [load]);

  const handleReview = async (
    item: DepositRequestItem,
    approve: boolean
  ): Promise<void> => {
    const label = approve ? "Approve" : "Reject";
    if (
      !window.confirm(
        `${label} deposit of ${rupees(item.amountPaise)} for ${item.userName || item.phone || "player"}?`
      )
    ) {
      return;
    }
    if (busyRef.current) return;
    busyRef.current = true;
    setBusyId(item._id);
    try {
      await api(`/admin/deposits/${item._id}/review`, {
        method: "PATCH",
        headers: { "Idempotency-Key": newRequestKey() },
        body: JSON.stringify({ status: approve ? "paid" : "failed" }),
      });
      onChanged(
        approve
          ? `Deposit of ${rupees(item.amountPaise)} approved and added to the wallet.`
          : `Deposit of ${rupees(item.amountPaise)} rejected.`
      );
      await load();
    } catch (cause) {
      onError(cause);
    } finally {
      busyRef.current = false;
      setBusyId(null);
    }
  };

  const pending = useMemo(
    () => requests.filter((row) => row.status === "processing"),
    [requests]
  );
  const paged = paginateRows(requests, page);
  const pendingTotalPaise = pending.reduce((sum, row) => sum + row.amountPaise, 0);

  return (
    <>
      <Panel title="Deposit requests">
        <SummaryStrip label={`Pending (${pending.length})`} value={rupees(pendingTotalPaise)} />
        <DataTable
          headers={["Player", "Amount", "Method", "Status", "Requested At", "Actions"]}
          isEmpty={requests.length === 0}
          emptyText="No deposit requests yet."
        >
          {paged.items.map((row) => (
            <tr key={row._id}>
              <td>
                <strong>{row.userName || "Player"}</strong>
                <small className="cellMeta">{row.phone || "—"}</small>
              </td>
              <td className="positive">{rupees(row.amountPaise)}</td>
              <td>
                <Badge>{String(row.provider || "manual").toUpperCase()}</Badge>
              </td>
              <td>
                <Badge
                  tone={
                    row.status === "processing"
                      ? "pending"
                      : row.status === "paid"
                      ? "active"
                      : "off"
                  }
                >
                  {row.status === "processing" ? "Pending approval" : row.status}
                </Badge>
              </td>
              <td>{new Date(row.createdAt).toLocaleString("en-IN")}</td>
              <td className="actions">
                {row.status === "processing" ? (
                  <>
                    <Button
                      className="btnAccept"
                      disabled={busyId === row._id}
                      onClick={() => void handleReview(row, true)}
                    >
                      Approve
                    </Button>
                    <Button
                      className="btnReject"
                      disabled={busyId === row._id}
                      onClick={() => void handleReview(row, false)}
                    >
                      Reject
                    </Button>
                  </>
                ) : (
                  <small className="cellMeta">
                    {row.paidAt ? new Date(row.paidAt).toLocaleString("en-IN") : "Processed"}
                  </small>
                )}
              </td>
            </tr>
          ))}
        </DataTable>
        <Pager
          page={paged.safePage}
          totalPages={paged.totalPages}
          hasNext={paged.hasNext}
          onPage={setPage}
        />
      </Panel>
      <TransactionHistoryView type="deposit" onChanged={onChanged} onError={onError} />
    </>
  );
}
