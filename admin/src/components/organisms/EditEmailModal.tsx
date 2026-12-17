import { useState, type FormEvent, type ReactNode } from "react";
import { api, type User } from "../../api";
import { Button, Input } from "../atoms";
import { ModalDialog } from "../molecules";
import { Spacer } from "../atoms/Spacer";

export function EditEmailModal({
  user,
  onClose,
  onChanged,
  onError,
}: {
  user: User;
  onClose: () => void;
  onChanged: (message: string) => void;
  onError: (cause: unknown) => void;
}): ReactNode {
  const [email, setEmail] = useState(user.email ?? "");
  const [saving, setSaving] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    const trimmed = email.trim();
    if (!/^[^\s@]+@[^\s@]+\.[A-Za-z]{2,}$/.test(trimmed)) {
      onError(new Error("Enter a valid email address."));
      return;
    }
    setSaving(true);
    try {
      await api(`/admin/users/${user._id}`, {
        method: "PATCH",
        body: JSON.stringify({ email: trimmed }),
      });
      onClose();
      onChanged(`Email updated to ${trimmed}. It is marked verified.`);
    } catch (cause) {
      onError(cause);
    } finally {
      setSaving(false);
    }
  }

  return (
    <ModalDialog
      title="Edit Player Email"
      onClose={onClose}
      closeDisabled={saving}
    >
      <p>
        <strong>{user.name ?? user.phone ?? "Player"}</strong> ({user.phone ?? "—"})
      </p>
      <p className="auditNotice">
        The member cannot change the withdrawal email in the app. Only admin can
        change it here. The new email is marked verified for withdrawal OTP.
      </p>
      <form className="stack" onSubmit={(event) => void submit(event)}>
        <Input
          label="Email address"
          type="email"
          value={email}
          required
          placeholder="player@example.com"
          onChange={(event) => setEmail(event.target.value)}
        />
        <Spacer size={12} />
        <div className="actions">
          <Button type="submit" className="btnAccept" disabled={saving}>
            {saving ? "Saving…" : "Save Email"}
          </Button>
          <Button onClick={onClose} disabled={saving}>
            Cancel
          </Button>
        </div>
      </form>
    </ModalDialog>
  );
}
