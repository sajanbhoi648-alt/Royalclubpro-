import {
  useCallback,
  useEffect,
  useMemo,
  useRef,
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
  pollMs = 0,
}: {
  url: string;
  onData: (data: Data) => void;
  onError: (cause: unknown) => void;
  /** When above zero, the list reloads on its own at this interval. */
  pollMs?: number;
}): { loading: boolean; reload: () => Promise<void> } {
  const [loading, setLoading] = useState(false);
  // One request at a time. A quiet poll never shows the loading state and
  // never raises an error popup, so a dropped poll keeps the last good list.
  const inFlight = useRef(0);
  const reload = useCallback(async (): Promise<void> => {
    inFlight.current += 1;
    setLoading(true);
    try {
      onData(await api<Data>(url));
    } catch (cause) {
      onError(cause);
    } finally {
      inFlight.current -= 1;
      setLoading(false);
    }
  }, [url, onData, onError]);
  const poll = useCallback(async (): Promise<void> => {
    if (inFlight.current > 0) return;
    inFlight.current += 1;
    try {
      onData(await api<Data>(url));
    } catch {
      // Quiet poll: keep the last good list.
    } finally {
      inFlight.current -= 1;
    }
  }, [url, onData]);
  useEffect(() => {
    void reload();
  }, [reload]);
  useEffect(() => {
    if (pollMs <= 0) return undefined;
    const timer = window.setInterval(() => {
      void poll();
    }, pollMs);
    return () => window.clearInterval(timer);
  }, [pollMs, poll]);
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
