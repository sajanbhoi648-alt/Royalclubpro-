import { useCallback, useState, type ReactNode } from "react";
import {
  api,
  rupees,
  type WithdrawHistoryItem,
  type WithdrawHistoryResponse,
} from "../api";
import { Badge } from "../components/atoms";
import {
  DataTable,
  InlineSearchForm,
  Pager,
  Panel,
  SummaryStrip,
  buildListQuery,
  compareDates,
  compareNumbers,
  compareText,
  formatPaise,
  useAdminList,
  useSearchState,
  useTableSort,
} from "../components/molecules";
import {
  WithdrawalActionCell,
  useWithdrawalAction,
  withdrawalStatusTone,
} from "../components/organisms";
import type { ActionProps } from "../navigation";

type WithdrawSortKey =
  | "displayId"
  | "userName"
  | "userPhone"
  | "amountPaise"
  | "payableAmountPaise"
  | "requestType"
  | "method"
  | "upiName"
  | "upiId"
  | "bankName"
  | "bankNumber"
  | "bankIfsc"
  | "statusLabel"
  | "failedReason"
  | "createdAt";

export function WithdrawalsPage({
  canApprove = true,
  onChanged,
  onError,
}: ActionProps & { canApprove?: boolean }): ReactNode {
  const [rows, setRows] = useState<WithdrawHistoryItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [todayTotal, setTodayTotal] = useState(0);

  const { searchInput, setSearchInput, appliedSearch, handleSearch } =
    useSearchState(() => setPage(1));

  const applyHistory = useCallback((res: WithdrawHistoryResponse): void => {
    setRows(res.rows);
    setTotal(res.total);
    setPageSize(res.pageSize);
    setTodayTotal(res.todayTotalPaise);
  }, []);

  const { loading, reload } = useAdminList<WithdrawHistoryResponse>({
    url: `/admin/withdrawals/history?${buildListQuery({
      page,
      search: appliedSearch,
    })}`,
    onData: applyHistory,
    onError,
    // Status and totals stay fresh on their own every 10 seconds.
    pollMs: 10_000,
  });

  const { busyId, handleAction } = useWithdrawalAction<WithdrawHistoryItem>({
    reload,
    onChanged,
    onError,
    rejectReasonPrompt: "Optional failed/rejection reason:",
    approvedText: "approved.",
  });

  const { sortedRows, sortHeader } = useTableSort<
    WithdrawHistoryItem,
    WithdrawSortKey
  >({
    rows,
    initialKey: "createdAt",
    compare: (a, b, key) => {
      if (key === "amountPaise" || key === "payableAmountPaise") {
        return compareNumbers(a[key], b[key]);
      }
      if (key === "createdAt") return compareDates(a.createdAt, b.createdAt);
      return compareText(a[key], b[key]);
    },
  });

  const totalPages = Math.max(1, Math.ceil(total / pageSize));

  return (
    <Panel title="Withdrawal history">
      <SummaryStrip label="Today's approved withdrawals" value={rupees(todayTotal)} />
      <InlineSearchForm
        value={searchInput}
        onChange={setSearchInput}
        onSubmit={handleSearch}
        placeholder="Search ID, name, phone, mode, UPI, bank, status..."
        loading={loading}
      />
      <DataTable
        headers={[
          sortHeader("displayId", "ID"),
          sortHeader("userName", "Name"),
          sortHeader("userPhone", "Phone"),
          sortHeader("amountPaise", "Amount"),
          sortHeader("payableAmountPaise", "Payable Amount"),
          sortHeader("requestType", "Request Type"),
          sortHeader("method", "Withdraw Mode"),
          sortHeader("upiName", "UPI Name"),
          sortHeader("upiId", "UPI ID"),
          sortHeader("bankName", "Bank Name"),
          sortHeader("bankNumber", "Bank Number"),
          sortHeader("bankIfsc", "Bank IFSC"),
          sortHeader("statusLabel", "Status"),
          sortHeader("failedReason", "Failed Reason"),
          "Action",
          sortHeader("createdAt", "Created At"),
        ]}
        isEmpty={!loading && sortedRows.length === 0}
        emptyText="No withdrawal records found."
      >
        {sortedRows.map((row) => (
          <tr key={row._id}>
            <td>{row.displayId}</td>
            <td>{row.userName}</td>
            <td>
              {row.userPhone ? (
                <a className="phoneLink" href={`tel:${row.userPhone}`}>
                  {row.userPhone}
                </a>
              ) : (
                "—"
              )}
            </td>
            <td>{formatPaise(row.amountPaise)}</td>
            <td>{formatPaise(row.payableAmountPaise)}</td>
            <td>{row.requestType}</td>
            <td>{row.method}</td>
            <td>{row.upiName || ""}</td>
            <td>{row.upiId || ""}</td>
            <td>{row.bankName || ""}</td>
            <td>{row.bankNumber || ""}</td>
            <td>{row.bankIfsc || ""}</td>
            <td>
              <Badge tone={withdrawalStatusTone(row.status)}>
                {row.statusLabel}
              </Badge>
            </td>
            <td>{row.failedReason || ""}</td>
            <WithdrawalActionCell
              row={row}
              canApprove={canApprove}
              busyId={busyId}
              handleAction={handleAction}
              fallback={
                <span className="cellMetaInline">
                  {row.status === "pending" ? "View only" : "No Action"}
                </span>
              }
            />
            <td>{new Date(row.createdAt).toLocaleString("en-IN")}</td>
          </tr>
        ))}
      </DataTable>
      <Pager
        page={page}
        totalPages={totalPages}
        hasNext={page < totalPages}
        onPage={setPage}
      />
    </Panel>
  );
}
