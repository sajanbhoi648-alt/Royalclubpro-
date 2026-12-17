import { useCallback, useState, type ReactNode } from "react";
import { api, type Winner } from "../api";
import { Input } from "../components/atoms";
import {
  DataTable,
  InlineSearchForm,
  Pager,
  Panel,
  buildListQuery,
  compareDates,
  compareNumbers,
  compareText,
  formatPaise,
  paginateRows,
  useAdminList,
  useSearchState,
  useTableSort,
} from "../components/molecules";
import type { ActionProps } from "../navigation";

type WinnerSortKey =
  | "displayId"
  | "marketName"
  | "userName"
  | "session"
  | "amountPaise"
  | "numberLabel"
  | "winningPaise"
  | "createdAt";

export function WinHistoryPage({ onError }: ActionProps): ReactNode {
  const [date, setDate] = useState("");
  const [winners, setWinners] = useState<Winner[]>([]);
  const [page, setPage] = useState(1);

  const { searchInput, setSearchInput, appliedSearch, handleSearch } =
    useSearchState(() => setPage(1));

  const applyWinners = useCallback((rows: Winner[]): void => {
    setWinners(rows);
  }, []);
  const query = buildListQuery({ date, search: appliedSearch });
  const { loading } = useAdminList<Winner[]>({
    url: query ? `/admin/reports/winners?${query}` : "/admin/reports/winners",
    onData: applyWinners,
    onError,
  });

  const { sortedRows: sortedWinners, sortHeader } = useTableSort<
    Winner,
    WinnerSortKey
  >({
    rows: winners,
    initialKey: "createdAt",
    compare: (a, b, key) => {
      if (key === "amountPaise") {
        return compareNumbers(a.amountPaise ?? 0, b.amountPaise ?? 0);
      }
      if (key === "winningPaise") {
        return compareNumbers(a.winningPaise, b.winningPaise);
      }
      if (key === "createdAt") {
        return compareDates(a.createdAt ?? a.date, b.createdAt ?? b.date);
      }
      return compareText(a[key], b[key]);
    },
  });

  const pagedWinners = paginateRows(sortedWinners, page);

  return (
    <Panel title="General Markets Record (Win History)">
      <div className="toolbar">
        <Input
          label="Market date (all recent if blank)"
          type="date"
          value={date}
          onChange={(event) => {
            setPage(1);
            setDate(event.target.value);
          }}
        />
        <InlineSearchForm
          value={searchInput}
          onChange={setSearchInput}
          onSubmit={handleSearch}
          placeholder="Search winner, market, number..."
          loading={loading}
        />
      </div>

      <DataTable
        headers={[
          sortHeader("displayId", "ID"),
          sortHeader("marketName", "Market Name"),
          sortHeader("userName", "Winner Name"),
          sortHeader("session", "Session"),
          sortHeader("amountPaise", "Amount"),
          sortHeader("numberLabel", "Number"),
          sortHeader("winningPaise", "Win Amount"),
          sortHeader("createdAt", "Created At"),
        ]}
        isEmpty={!loading && sortedWinners.length === 0}
        emptyText="No winning records found."
      >
        {pagedWinners.items.map((row) => (
          <tr key={row._id}>
            <td>{row.displayId ?? row._id.slice(-6).toUpperCase()}</td>
            <td>{row.marketName}</td>
            <td>
              {row.userName}
              {row.userPhone ? (
                <small className="cellMeta">{row.userPhone}</small>
              ) : null}
            </td>
            <td>{row.session ?? "—"}</td>
            <td>{formatPaise(row.amountPaise ?? 0)}</td>
            <td>{row.numberLabel ?? "—"}</td>
            <td className="positive">{formatPaise(row.winningPaise)}</td>
            <td>
              {row.createdAt
                ? new Date(row.createdAt).toLocaleString("en-IN")
                : row.date}
            </td>
          </tr>
        ))}
      </DataTable>
      <Pager
        page={pagedWinners.safePage}
        totalPages={pagedWinners.totalPages}
        hasNext={pagedWinners.hasNext}
        onPage={setPage}
      />
    </Panel>
  );
}
