import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, errorMessage } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import "./assistant.css";

function getConversationId() {
  try {
    const stored = sessionStorage.getItem("bank.ai.conversationId");
    if (stored) return stored;
    const id = crypto.randomUUID();
    sessionStorage.setItem("bank.ai.conversationId", id);
    return id;
  } catch {
    return crypto.randomUUID();
  }
}

export default function AssistantWidget() {
  const { session } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [text, setText] = useState("");
  const [messages, setMessages] = useState([{ from: "bot", text: "Hi! How can I help?" }]);
  const [busy, setBusy] = useState(false);
  const [conversationId] = useState(getConversationId);

  function add(message) {
    setMessages((current) => [...current, message]);
  }

  async function send(event) {
    event.preventDefault();
    const message = text.trim();
    if (!message || busy) return;

    setText("");
    setBusy(true);
    add({ from: "me", text: message });
    try {
      const { data } = await api.post("/api/ai/chat", { message, conversationId }, { _retries: 0, timeout: 60000 });
      if (session && data.role === "GUEST") {
        add({ from: "bot", text: "Your session has expired. Please log in again." });
      } else {
        add({ from: "bot", text: data.reply, links: data.links });
        if (data.navigateTo) navigate(data.navigateTo);
      }
    } catch (error) {
      add({ from: "bot", text: errorMessage(error) });
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      {open && (
        <section className="ai-panel" aria-label="Banking assistant" role="dialog">
          <div className="ai-panel-heading">
            <strong>Demo Bank Assistant</strong>
            <button type="button" className="ai-close" aria-label="Close assistant" onClick={() => setOpen(false)}>×</button>
          </div>
          <div className="ai-log" aria-live="polite">
            {messages.map((message, index) => (
              <div key={index} className={`ai-msg ${message.from}`}>
                <span>{message.text}</span>
                {message.links?.map((link) => (
                  <button key={link.path} type="button" className="ai-link" onClick={() => navigate(link.path)}>
                    {link.label}
                  </button>
                ))}
              </div>
            ))}
            {busy && <div className="ai-msg bot" role="status">Thinking…</div>}
          </div>
          <small className="ai-privacy-note">Don't type passwords or personal details.</small>
          <form onSubmit={send} className="ai-form">
            <label className="visually-hidden" htmlFor="ai-message">Ask the banking assistant</label>
            <input id="ai-message" value={text} onChange={(event) => setText(event.target.value)}
              maxLength={300} placeholder="Ask something" autoComplete="off" />
            <button type="submit" disabled={busy || !text.trim()}>Send</button>
          </form>
        </section>
      )}
      <button type="button" className="ai-fab" aria-label={open ? "Close assistant" : "Open assistant"}
        aria-expanded={open} onClick={() => setOpen((current) => !current)}>
        {open ? "×" : "💬"}
      </button>
    </>
  );
}