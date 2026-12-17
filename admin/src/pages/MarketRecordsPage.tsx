import { useCallback, useState, type FormEvent, type ReactNode } from "react";
import {
  api,
  type MarketRecordItem,
  type MarketRecordsResponse,
} from "../api";
import { Badge, Button, Input } from "../components/atoms";
import {
  DataTable,
  InlineSearchForm,
  ModalDialog,
  Pager,
  Panel,
  buildListQuery,
  compareDates,
  compareNumbers,
  compareText,
  formatPaise,
  useAdminList,
  useSearchState,
  useTableSort,
} from "../components/molecules";
import type { ActionProps } from "../navigation";

type RecordSortKey =
  | "displayId"
  | "marketName"
  | "userName"
  | "userPhone"
  | "session"
  | "numberLabel"
  | "amountPaise"
  | "winningPaise"
  | "status"
  | "createdAt";

export function MarketRecordsPage({
  onChanged,
  onError,
}: ActionProps): ReactNode {
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [total, setTotal] = useState(0);
  const [rows, setRows] = useState<MarketRecordItem[]>([]);

  const { searchInput, setSearchInput, appliedSearch, handleSearch } =
    useSearchState(() => setPage(1));

  const [editing, setEditing] = useState<MarketRecordItem | null>(null);
  const [editValue, setEditValue] = useState("");
  const [saving, setSaving] = useState(false);

  const applyRecords = useCallback((data: MarketRecordsResponse): void => {
    setRows(data.rows);
    setTotal(data.total);
    setPageSize(data.pageSize);
  }, []);

  const { loading, reload } = useAdminList<MarketRecordsResponse>({
    url: `/admin/market/records?${buildListQuery({
      page,
      search: appliedSearch,
    })}`,
    onData: applyRecords,
    onError,
  });

  const { sortedRows, sortHeader } = useTableSort<
    MarketRecordItem,
    RecordSortKey
  >({
    rows,
    initialKey: "createdAt",
    compare: (a, b, key) => {
      if (key === "amountPaise") {
        return compareNumbers(a.amountPaise, b.amountPaise);
      }
      if (key === "winningPaise") {
        return compareNumbers(a.winningPaise ?? -1, b.winningPaise ?? -1);
      }
      if (key === "createdAt") return compareDates(a.createdAt, b.createdAt);
      return compareText(a[key], b[key]);
    },
  });

  const openEdit = (row: MarketRecordItem): void => {
    setEditing(row);
    setEditValue(row.editValue);
  };

  const submitEdit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    if (!editing) return;
    setSaving(true);
    try {
      await api(
        `/admin/market/records/${editing.betId}/${editing.slipIndex}`,
        {
          method: "PATCH",
          body: JSON.stringify({ value: editValue.trim() }),
        }
      );
      setEditing(null);
      onChanged("Market record updated.");
      await reload();
    } catch (cause) {
      onError(cause);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Panel title="General Markets Record">
      <InlineSearchForm
        value={searchInput}
        onChange={setSearchInput}
        onSubmit={handleSearch}
        placeholder="Search by ID, market, user, phone, number..."
        loading={loading}
      />

      <DataTable
        headers={[
          sortHeader("displayId", "ID"),
          sortHeader("marketName", "Market Name"),
          sortHeader("userName", "User Name"),
          sortHeader("userPhone", "User Phone"),
          sortHeader("session", "Session"),
          sortHeader("numberLabel", "Number"),
          sortHeader("amountPaise", "Amount"),
          sortHeader("winningPaise", "Win Amount"),
          sortHeader("status", "Status"),
          sortHeader("createdAt", "Created At"),
          "Actions",
        ]}
        isEmpty={sortedRows.length === 0}
        emptyText="No market records found."
      >
        {sortedRows.map((row) => (
          <tr key={`${row.betId}-${row.slipIndex}`}>
            <td>{row.displayId}</td>
            <td>{row.marketName}</td>
            <td>{row.userName}</td>
            <td>{row.userPhone}</td>
            <td>{row.session || ""}</td>
            <td>{row.numberLabel}</td>
            <td>{formatPaise(row.amountPaise)}</td>
            <td>
              {row.winningPaise === null
                ? "NULL"
                : formatPaise(row.winningPaise)}
            </td>
            <td>
              <Badge
                tone={
                  row.status === "WON"
                    ? "active"
                    : row.status === "PENDING"
                    ? "pending"
                    : "off"
                }
              >
                {row.status}
              </Badge>
            </td>
            <td>{new Date(row.createdAt).toLocaleString("en-IN")}</td>
            <td className="actions">
              <Button
                className="btnEditIcon"
                disabled={!row.editable}
                title={
                  row.editable
                    ? "Edit slip number"
                    : "Only pending slips can be edited"
                }
                onClick={() => openEdit(row)}
              >
                ✎
              </Button>
            </td>
          </tr>
        ))}
      </DataTable>

      <Pager
        page={page}
        hasNext={page * pageSize < total}
        onPage={setPage}
      />

      {editing && (
        <ModalDialog
          title={`Edit Record (${editing.displayId})`}
          onClose={() => setEditing(null)}
          closeDisabled={saving}
        >
          <p>
            <strong>{editing.marketName}</strong> • {editing.userName} (
            {editing.numberLabel})
          </p>
          {editing.editHint ? <p>{editing.editHint}</p> : null}
          <form className="stack" onSubmit={(event) => void submitEdit(event)}>
            <Input
              label="New Number / Digit / Panna"
              required
              inputMode="numeric"
              pattern={
                editing.slipType === "halfSangam"
                  ? "[0-9]{4}"
                  : editing.slipType === "fullSangam"
                  ? "[0-9]{6}"
                  : undefined
              }
              maxLength={
                editing.slipType === "halfSangam"
                  ? 4
                  : editing.slipType === "fullSangam"
                  ? 6
                  : undefined
              }
              value={editValue}
              onChange={(event) =>
                setEditValue(event.target.value.replace(/\D/g, ""))
              }
            />
            <div className="actions">
              <Button type="submit" className="primary" disabled={saving}>
                {saving ? "Saving…" : "Save"}
              </Button>
              <Button onClick={() => setEditing(null)} disabled={saving}>
                Cancel
              </Button>
            </div>
          </form>
        </ModalDialog>
      )}
    </Panel>
  );
}
