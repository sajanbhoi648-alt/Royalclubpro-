import { useCallback, useMemo, useState, type ReactNode } from "react";
import { api, rupees, type WithdrawalRequestItem } from "../api";
import { Badge } from "../components/atoms";
import {
  DataTable,
  Pager,
  Panel,
  SummaryStrip,
  paginateRows,
  useAdminList,
} from "../components/molecules";
import {
  WithdrawalActionCell,
  useWithdrawalAction,
  withdrawalStatusTone,
} from "../components/organisms";
import type { ActionProps } from "../navigation";

export function WithdrawalRequestsPage({
  canApprove = true,
  onChanged,
  onError,
}: ActionProps & { canApprove?: boolean }): ReactNode {
  const [requests, setRequests] = useState<WithdrawalRequestItem[]>([]);
  const [page, setPage] = useState(1);

  const applyRequests = useCallback((rows: WithdrawalRequestItem[]): void => {
    setRequests(rows);
  }, []);
  const { reload } = useAdminList<WithdrawalRequestItem[]>({
    url: "/admin/withdrawals",
    onData: applyRequests,
    onError,
    // New requests appear on their own every 10 seconds.
    pollMs: 10_000,
  });

  const { busyId, handleAction } =
    useWithdrawalAction<WithdrawalRequestItem>({
      reload,
      onChanged,
      onError,
    });

  const pendingCount = useMemo(
    () => requests.filter((row) => row.status === "pending").length,
    [requests]
  );
  const pagedRequests = paginateRows(requests, page);

  return (
    <Panel title="Withdrawal requests">
      <SummaryStrip label="Pending requests" value={pendingCount} />
      <DataTable
        headers={[
          "Player",
          "Amount",
          "Method",
          "Account Holder",
          "Bank / IFSC",
          "Account No. / UPI ID",
          "Status",
          "Requested At",
          "Actions",
        ]}
        isEmpty={requests.length === 0}
        emptyText="No withdrawal requests found."
      >
        {pagedRequests.items.map((row) => (
          <tr key={row._id}>
            <td>
              <strong>{row.userName}</strong>
              <small className="cellMeta">
                {row.userPhone || row.userEmail || "—"} • Bal:{" "}
                {rupees(row.userBalancePaise)}
              </small>
            </td>
            <td className="negative">{rupees(row.amountPaise)}</td>
            <td>
              <Badge>{row.method.toUpperCase()}</Badge>
            </td>
            <td>
              {row.method === "bank"
                ? row.paymentDetails.accountHolder || "—"
                : row.paymentDetails.upiName || "—"}
              {row.paymentDetails.verifiedName ? (
                <small className="cellMeta">
                  ✓ {row.method === "bank" ? "Bank verified" : "UPI verified"}: {row.paymentDetails.verifiedName}
                </small>
              ) : null}
            </td>
            <td>
              {row.method === "bank" ? (
                <>
                  {row.paymentDetails.bankName || "Bank"}
                  <small className="cellMeta">
                    IFSC: {row.paymentDetails.ifscCode || "—"}
                  </small>
                </>
              ) : (
                row.paymentDetails.upiBank || "—"
              )}
            </td>
            <td>
              {row.method === "bank"
                ? row.paymentDetails.accountNumber || "—"
                : row.paymentDetails.upiId || "—"}
            </td>
            <td>
              <Badge tone={withdrawalStatusTone(row.status)}>{row.status}</Badge>
              {row.adminNote ? (
                <small className="cellMeta">{row.adminNote}</small>
              ) : null}
            </td>
            <td>{new Date(row.createdAt).toLocaleString("en-IN")}</td>
            <WithdrawalActionCell
              row={row}
              canApprove={canApprove}
              busyId={busyId}
              handleAction={handleAction}
              fallback={
                <small className="cellMeta">
                  {row.status === "pending"
                    ? "View only"
                    : row.reviewedAt
                    ? new Date(row.reviewedAt).toLocaleString("en-IN")
                    : "Processed"}
                </small>
              }
            />
          </tr>
        ))}
      </DataTable>
      <Pager
        page={pagedRequests.safePage}
        totalPages={pagedRequests.totalPages}
        hasNext={pagedRequests.hasNext}
        onPage={setPage}
      />
    </Panel>
  );
}
