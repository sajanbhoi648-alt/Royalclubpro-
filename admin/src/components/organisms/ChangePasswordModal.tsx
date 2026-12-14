import { useState, type FormEvent, type ReactNode } from "react";
import { api, type User } from "../../api";
import { Button, Input } from "../atoms";
import { ModalDialog } from "../molecules";
import { Spacer } from "../atoms/Spacer";

const MIN_PASSWORD_LENGTH = 8;

export function ChangePasswordModal({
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
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [saving, setSaving] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    if (password.length < MIN_PASSWORD_LENGTH) {
      onError(new Error(`Password must be at least ${MIN_PASSWORD_LENGTH} characters.`));
      return;
    }
    if (password !== confirm) {
      onError(new Error("Passwords do not match."));
      return;
    }
    setSaving(true);
    try {
      await api(`/admin/users/${user._id}/password`, {
        method: "POST",
        body: JSON.stringify({ newPassword: password }),
      });
      onClose();
      onChanged("Password changed. The player has been signed out everywhere.");
    } catch (cause) {
      onError(cause);
    } finally {
      setSaving(false);
    }
  }

  return (
    <ModalDialog title="Change Player Password" onClose={onClose} closeDisabled={saving}>
      <p>
        <strong>{user.name ?? user.email ?? "Player"}</strong> ({user.phone ?? "—"})
      </p>
      <p className="auditNotice">
        Sets a new password and signs the player out of all devices. Share the
        new password with the player securely.
      </p>
      <form className="stack" onSubmit={(event) => void submit(event)}>
        <Input
          label="New password"
          type="password"
          autoComplete="new-password"
          minLength={MIN_PASSWORD_LENGTH}
          maxLength={128}
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        <Input
          label="Confirm password"
          type="password"
          autoComplete="new-password"
          minLength={MIN_PASSWORD_LENGTH}
          maxLength={128}
          required
          value={confirm}
          onChange={(event) => setConfirm(event.target.value)}
        />
        <Spacer size={12} />
        <div className="actions">
          <Button type="submit" className="primary" disabled={saving}>
            {saving ? "Saving…" : "Change Password"}
          </Button>
          <Button onClick={onClose} disabled={saving}>
            Cancel
          </Button>
        </div>
      </form>
    </ModalDialog>
  );
}
