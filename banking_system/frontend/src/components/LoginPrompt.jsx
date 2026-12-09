import { useEffect, useRef } from "react";

export default function LoginPrompt({ open, onClose, onLogin, unavailable = false }) {
  const firstAction = useRef(null);
  const dialog = useRef(null);

  useEffect(() => {
    if (!open) return undefined;
    const previousFocus = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    const focusTimer = window.setTimeout(() => firstAction.current?.focus(), 0);

    function handleKeyDown(event) {
      if (event.key === "Escape") {
        event.preventDefault();
        onClose();
      }
      if (event.key !== "Tab") return;
      const actions = dialog.current?.querySelectorAll("button:not(:disabled)");
      if (!actions?.length) return;
      const first = actions[0];
      const last = actions[actions.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    }

    document.addEventListener("keydown", handleKeyDown);
    return () => {
      window.clearTimeout(focusTimer);
      document.removeEventListener("keydown", handleKeyDown);
      document.body.style.overflow = previousOverflow;
      previousFocus?.focus?.();
    };
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div className="dialog-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section ref={dialog} className="dialog-card" role="dialog" aria-modal="true" aria-labelledby="prompt-title">
        <button ref={firstAction} className="dialog-close" type="button" aria-label="Close dialog" onClick={onClose}>×</button>
        <h2 id="prompt-title">{unavailable ? "Fixed deposit" : "Log in to continue"}</h2>
        <p>{unavailable ? "Fixed deposits are not available in this demo yet." : "Please log in or create an account to use this service."}</p>
        {unavailable ? <button className="secondary" type="button" onClick={onClose}>Close</button> : <div className="row dialog-actions">
          <button type="button" onClick={onLogin}>Log in</button>
          <button className="secondary" type="button" onClick={onLogin}>Create account</button>
        </div>}
      </section>
    </div>
  );
}