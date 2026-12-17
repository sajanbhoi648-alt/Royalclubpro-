import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type FormEvent,
  type ReactNode,
} from "react";
import { api } from "../../api";
import { Button } from "../atoms";
import type { DataTableHeader } from "./DataTable";

export function formatPaise(paise: number): string {
  return (paise / 100).toLocaleString("en-IN", {
    minimumFractionDigits: paise % 100 === 0 ? 0 : 2,
    maximumFractionDigits: 2,
  });
}

export function buildListQuery({
  page,
  search,
  date,
}: {
  page?: number;
  search?: string;
  date?: string;
}): string {
  const params = new URLSearchParams();
  if (page !== undefined) params.set("page", String(page));
  if (date) params.set("date", date);
  if (search?.trim()) params.set("search", search.trim());
  return params.toString();
}

export function compareNumbers(a: number, b: number): number {
  return a - b;
}

export function compareDates(
  a: string | undefined,
  b: string | undefined
): number {
  return new Date(a ?? 0).getTime() - new Date(b ?? 0).getTime();
}

export function compareText(a: unknown, b: unknown): number {
  return String(a ?? "").localeCompare(String(b ?? ""));
}

export function useAdminList<Data>({
  url,
  onData,
  onError,
}: {
  url: string;
  onData: (data: Data) => void;
  onError: (cause: unknown) => void;
}): { loading: boolean; reload: () => Promise<void> } {
  const [loading, setLoading] = useState(false);
  const reload = useCallback(async (): Promise<void> => {
    setLoading(true);
    try {
      onData(await api<Data>(url));
    } catch (cause) {
      onError(cause);
    } finally {
      setLoading(false);
    }
  }, [url, onData, onError]);
  useEffect(() => {
    void reload();
  }, [reload]);
  return { loading, reload };
}

export function InlineSearchForm({
  value,
  onChange,
  onSubmit,
  placeholder,
  loading = false,
}: {
  value: string;
  onChange: (value: string) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
  placeholder: string;
  loading?: boolean;
}): ReactNode {
  return (
    <form className="inlineSearchBar" onSubmit={onSubmit}>
      <input
        type="search"
        placeholder={placeholder}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
      <Button type="submit" disabled={loading}>
        {loading ? "…" : "🔍 Search"}
      </Button>
    </form>
  );
}

export function useSearchState(onApply: () => void): {
  searchInput: string;
  setSearchInput: (value: string) => void;
  appliedSearch: string;
  handleSearch: (event: FormEvent<HTMLFormElement>) => void;
} {
  const [searchInput, setSearchInput] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");
  const handleSearch = (event: FormEvent<HTMLFormElement>): void => {
    event.preventDefault();
    onApply();
    setAppliedSearch(searchInput);
  };
  return { searchInput, setSearchInput, appliedSearch, handleSearch };
}

export function useTableSort<
  Row,
  Key extends Extract<keyof Row, string>,
>({
  rows,
  initialKey,
  compare,
}: {
  rows: readonly Row[];
  initialKey: Key;
  compare: (a: Row, b: Row, key: Key) => number;
}): {
  sortedRows: Row[];
  sortHeader: (key: Key, label: string) => DataTableHeader;
} {
  const [sortBy, setSortBy] = useState<Key>(initialKey);
  const [sortDir, setSortDir] = useState<"asc" | "desc">("desc");

  const toggleSort = (key: Key): void => {
    if (sortBy === key) {
      setSortDir((current) => (current === "desc" ? "asc" : "desc"));
    } else {
      setSortBy(key);
      setSortDir("desc");
    }
  };

  const sortedRows = useMemo(() => {
    const copy = [...rows];
    copy.sort((a, b) => {
      const cmp = compare(a, b, sortBy);
      return sortDir === "asc" ? cmp : -cmp;
    });
    return copy;
  }, [rows, sortBy, sortDir, compare]);

  const sortHeader = (key: Key, label: string): DataTableHeader => {
    const active = sortBy === key;
    return {
      key,
      content: (
        <button
          type="button"
          className={active ? "sortHeaderBtn active" : "sortHeaderBtn"}
          onClick={() => toggleSort(key)}
        >
          <span>{label}</span>
          <span className="sortIndicator" aria-hidden="true">
            {!active ? "↕" : sortDir === "asc" ? "▲" : "▼"}
          </span>
        </button>
      ),
    };
  };

  return { sortedRows, sortHeader };
}
