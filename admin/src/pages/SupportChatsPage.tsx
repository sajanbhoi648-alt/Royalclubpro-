import {
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  type FormEvent,
  type ReactNode,
} from "react";
import {
  api,
  baseUrl,
  type SupportChatDetail,
  type SupportChatListRow,
  type SupportChatMessageItem,
} from "../api";
import { Button } from "../components/atoms";
import { Panel } from "../components/molecules";

const CATEGORY_LABELS: Record<string, string> = {
  TECHNICAL: "Deposit / Withdraw",
  ACCOUNT_ACCESS: "Account help",
  SECURITY_MPIN: "Security / MPIN",
  NOTIFICATIONS: "Notifications",
  MEMBERSHIP: "Membership",
};

function categoryLabel(category: string): string {
  return CATEGORY_LABELS[category] ?? category;
}

function attachmentUrl(path: string): string {
  if (!path) return "";
  if (/^https?:\/\//i.test(path)) return path;
  return `${baseUrl.replace(/\/$/, "")}/${path.replace(/^\//, "")}`;
}

function SupportAttachment({
  attachment,
}: {
  attachment: NonNullable<SupportChatMessageItem["attachment"]>;
}): ReactNode {
  const url = attachmentUrl(attachment.url);
  if (attachment.kind === "IMAGE") {
    return (
      <a href={url} target="_blank" rel="noreferrer">
        <img
          className="supportMsgImage"
          src={url}
          alt={attachment.fileName || "Chat photo"}
        />
      </a>
    );
  }
  if (attachment.kind === "VIDEO") {
    return (
      <div className="supportMsgMedia">
        <video className="supportMsgVideo" controls preload="metadata" src={url} />
        <a href={url} target="_blank" rel="noreferrer">
          Open video{attachment.fileName ? ` (${attachment.fileName})` : ""}
        </a>
      </div>
    );
  }
  // Voice notes play right inside the chat with the browser audio player.
  return (
    <div className="supportMsgMedia">
      <audio className="supportMsgAudio" controls preload="none" src={url} />
      <a href={url} target="_blank" rel="noreferrer">
        Open audio{attachment.fileName ? ` (${attachment.fileName})` : ""}
      </a>
    </div>
  );
}

function SupportMessage({
  message,
  memberName,
}: {
  message: SupportChatMessageItem;
  memberName: string;
}): ReactNode {
  const fromAdmin = message.sender === "ADMIN";
  const who = fromAdmin ? message.senderName || "Support Team" : memberName || "Member";
  return (
    <div className={fromAdmin ? "supportMsg admin" : "supportMsg user"}>
      <div className="supportMsgMeta">
        <strong>{who}</strong>
        <small>{message.createdAt}</small>
      </div>
      {message.body ? <p>{message.body}</p> : null}
      {message.attachment ? <SupportAttachment attachment={message.attachment} /> : null}
    </div>
  );
}

export function SupportChatsPage({
  onError,
}: {
  onError: (cause: unknown) => void;
}): ReactNode {
  const [threads, setThreads] = useState<SupportChatListRow[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detail, setDetail] = useState<SupportChatDetail | null>(null);
  const [statusFilter, setStatusFilter] = useState<"ALL" | "OPEN" | "RESOLVED">("ALL");
  const [search, setSearch] = useState("");
  const [draft, setDraft] = useState("");
  const [sending, setSending] = useState(false);
  const [closing, setClosing] = useState(false);
  const [loadingList, setLoadingList] = useState(true);
  const [loadingDetail, setLoadingDetail] = useState(false);
  const [notice, setNotice] = useState("");
  const selectedRef = useRef<string | null>(null);
  const messagesRef = useRef<HTMLDivElement | null>(null);

  const loadThreads = useCallback(
    async (silent = false): Promise<void> => {
      try {
        if (!silent) setLoadingList(true);
        const rows = await api<SupportChatListRow[]>("/admin/support/chats");
        setThreads(rows);
      } catch (cause) {
        if (!silent) onError(cause);
      } finally {
        if (!silent) setLoadingList(false);
      }
    },
    [onError]
  );

  const loadDetail = useCallback(
    async (id: string, silent = false): Promise<void> => {
      try {
        if (!silent) setLoadingDetail(true);
        const data = await api<SupportChatDetail>(`/admin/support/chats/${id}`);
        if (selectedRef.current !== id) return;
        setDetail(data);
        setThreads((prev) =>
          prev.map((row) =>
            row.id === id
              ? {
                  ...row,
                  unread: 0,
                  status: data.thread.status,
                  rating: data.rating,
                  lastMessage: data.thread.lastMessage || row.lastMessage,
                  lastMessageAt: data.thread.lastMessageAt || row.lastMessageAt,
                }
              : row
          )
        );
      } catch (cause) {
        if (!silent) onError(cause);
      } finally {
        if (!silent) setLoadingDetail(false);
      }
    },
    [onError]
  );

  useEffect(() => {
    void loadThreads();
  }, [loadThreads]);

  // Quiet poll so new member messages show up while the console is open.
  useEffect(() => {
    const timer = window.setInterval(() => {
      void loadThreads(true);
      const current = selectedRef.current;
      if (current) void loadDetail(current, true);
    }, 3000);
    return () => window.clearInterval(timer);
  }, [loadThreads, loadDetail]);

  const messageCount = detail?.thread.messages.length ?? 0;
  useEffect(() => {
    const box = messagesRef.current;
    if (box) box.scrollTop = box.scrollHeight;
  }, [messageCount, selectedId]);

  function openThread(id: string): void {
    selectedRef.current = id;
    setSelectedId(id);
    setDetail(null);
    setDraft("");
    setNotice("");
    void loadDetail(id);
  }

  const visibleThreads = useMemo(() => {
    const query = search.trim().toLowerCase();
    return threads.filter((row) => {
      if (statusFilter !== "ALL" && row.status !== statusFilter) return false;
      if (!query) return true;
      return [row.userName, row.userPhone, row.userEmail, row.reason, row.lastMessage]
        .some((value) => (value || "").toLowerCase().includes(query));
    });
  }, [threads, statusFilter, search]);

  async function sendReply(event?: FormEvent<HTMLFormElement>): Promise<void> {
    event?.preventDefault();
    const id = selectedId;
    const text = draft.trim();
    if (!id || !text || sending) return;
    setSending(true);
    setNotice("");
    try {
      const data = await api<SupportChatDetail>(`/admin/support/chats/${id}/messages`, {
        method: "POST",
        body: JSON.stringify({ body: text }),
      });
      if (selectedRef.current === id) {
        setDetail(data);
        setDraft("");
        setNotice("Reply sent. The app shows it on its next refresh.");
      }
      setThreads((prev) =>
        prev.map((row) =>
          row.id === id
            ? {
                ...row,
                unread: 0,
                status: data.thread.status,
                rating: data.rating,
                lastMessage: text,
                lastMessageAt: data.thread.lastMessageAt,
              }
            : row
        )
      );
    } catch (cause) {
      onError(cause);
    } finally {
      setSending(false);
    }
  }

  async function closeChat(): Promise<void> {
    const id = selectedId;
    if (!id || closing) return;
    if (!window.confirm("Close this chat? The member cannot send new messages in it.")) {
      return;
    }
    setClosing(true);
    try {
      const data = await api<SupportChatDetail>(`/admin/support/chats/${id}/close`, {
        method: "POST",
        body: JSON.stringify({}),
      });
      if (selectedRef.current === id) {
        setDetail(data);
        setNotice("Chat closed.");
      }
      setThreads((prev) =>
        prev.map((row) =>
          row.id === id
            ? { ...row, status: "RESOLVED", unread: 0, lastMessageAt: data.thread.lastMessageAt }
            : row
        )
      );
    } catch (cause) {
      onError(cause);
    } finally {
      setClosing(false);
    }
  }

  return (
    <Panel title="Support Chats">
      <div className="supportConsoleToolbar">
        <div className="supportFilters">
          {(["ALL", "OPEN", "RESOLVED"] as const).map((value) => (
            <button
              key={value}
              type="button"
              className={statusFilter === value ? "active" : ""}
              onClick={() => setStatusFilter(value)}
            >
              {value === "ALL" ? "All" : value === "OPEN" ? "Open" : "Closed"}
            </button>
          ))}
        </div>
        <input
          className="supportSearch"
          type="search"
          placeholder="Search name, phone, topic or message"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />
        <Button onClick={() => void loadThreads()}>Refresh</Button>
      </div>

      <div className="supportConsole">
        <aside className="supportThreadList">
          {loadingList && threads.length === 0 ? (
            <p className="supportEmpty">Loading chats…</p>
          ) : visibleThreads.length === 0 ? (
            <p className="supportEmpty">
              {threads.length === 0
                ? "No chats yet. New member chats show here."
                : "No chats match this filter."}
            </p>
          ) : (
            visibleThreads.map((row) => (
              <button
                key={row.id}
                type="button"
                className={
                  selectedId === row.id
                    ? "supportThreadItem active"
                    : "supportThreadItem"
                }
                onClick={() => openThread(row.id)}
              >
                <div className="supportThreadTop">
                  <strong>{row.userName || "Member"}</strong>
                  {row.unread > 0 ? (
                    <span className="supportUnread">{row.unread}</span>
                  ) : null}
                </div>
                <div className="supportThreadMeta">
                  <span>{row.reason || "Support"}</span>
                  <span className={row.status === "OPEN" ? "supportStatus open" : "supportStatus closed"}>
                    {row.status === "OPEN" ? "Open" : "Closed"}
                  </span>
                </div>
                <div className="supportThreadPreview">
                  {row.lastMessage || "No messages yet"}
                </div>
                <small>{row.lastMessageAt}</small>
              </button>
            ))
          )}
        </aside>

        <section className="supportConversation">
          {!selectedId ? (
            <div className="supportEmpty">
              Pick a chat from the list to read messages and reply.
            </div>
          ) : loadingDetail && !detail ? (
            <div className="supportEmpty">Loading chat…</div>
          ) : detail ? (
            <>
              <header className="supportConversationHeader">
                <div>
                  <strong>{detail.user.name || "Member"}</strong>
                  <small>
                    {[detail.user.phone, detail.user.email].filter(Boolean).join(" • ") ||
                      "No contact details"}
                  </small>
                  <small>
                    {categoryLabel(detail.thread.category)} • {detail.thread.reason || "Support"} •{" "}
                    {detail.thread.createdAt}
                    {detail.rating ? ` • Rating ${detail.rating}/5` : ""}
                  </small>
                </div>
                <div className="supportConversationActions">
                  <span className={detail.thread.status === "OPEN" ? "badge" : "badge off"}>
                    {detail.thread.status === "OPEN" ? "Open" : "Closed"}
                  </span>
                  {detail.thread.status === "OPEN" ? (
                    <Button className="danger" disabled={closing} onClick={() => void closeChat()}>
                      {closing ? "Closing…" : "Close chat"}
                    </Button>
                  ) : null}
                </div>
              </header>

              <div className="supportMessages" ref={messagesRef}>
                {detail.thread.messages.length === 0 ? (
                  <div className="supportEmpty">No messages in this chat yet.</div>
                ) : (
                  detail.thread.messages.map((message) => (
                    <SupportMessage
                      key={message.id}
                      message={message}
                      memberName={detail.user.name}
                    />
                  ))
                )}
              </div>

              {detail.thread.status === "OPEN" ? (
                <form className="supportReplyBox" onSubmit={(event) => void sendReply(event)}>
                  <textarea
                    value={draft}
                    onChange={(event) => setDraft(event.target.value)}
                    placeholder="Type your reply to the member…"
                    rows={3}
                    maxLength={4000}
                    aria-label="Reply message"
                  />
                  <div className="supportReplyFoot">
                    <small>
                      {notice || `${draft.length} / 4000 • The app shows your reply on its next refresh.`}
                    </small>
                    <Button
                      className="primary"
                      type="submit"
                      disabled={sending || draft.trim().length === 0}
                    >
                      {sending ? "Sending…" : "Send reply"}
                    </Button>
                  </div>
                </form>
              ) : (
                <div className="supportClosedNote">
                  {notice || "This chat is closed. The member can start a new chat from the app."}
                </div>
              )}
            </>
          ) : (
            <div className="supportEmpty">Could not open this chat. Pick it again from the list.</div>
          )}
        </section>
      </div>
    </Panel>
  );
}
