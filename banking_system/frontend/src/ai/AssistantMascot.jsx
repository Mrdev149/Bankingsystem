import { useEffect, useRef, useState } from "react";
import "./assistant-mascot.css";

const HINT_DURATION_MS = 6000;

export default function AssistantMascot({ open, onClick }) {
  const [hintVisible, setHintVisible] = useState(false);
  const hintTimer = useRef(null);

  function clearHintTimer() {
    if (hintTimer.current !== null) {
      window.clearTimeout(hintTimer.current);
      hintTimer.current = null;
    }
  }

  function showHint() {
    if (open) return;
    clearHintTimer();
    setHintVisible(true);
    hintTimer.current = window.setTimeout(() => {
      setHintVisible(false);
      hintTimer.current = null;
    }, HINT_DURATION_MS);
  }

  useEffect(() => {
    showHint();
    return clearHintTimer;
  }, []);

  useEffect(() => {
    if (!open) return;
    clearHintTimer();
    setHintVisible(false);
  }, [open]);

  return (
    <div className="ai-mascot-dock">
      <div className={`ai-mascot-bubble${hintVisible && !open ? " is-visible" : ""}`} aria-hidden={!hintVisible || open}>
        <strong>Need help? Click here!</strong>
        <span>I&apos;m your AI banking assistant.</span>
        <i aria-hidden="true" />
      </div>
      <button
        type="button"
        className="ai-mascot-launcher"
        aria-label={open ? "Close AI banking assistant" : "Open AI banking assistant"}
        aria-expanded={open}
        aria-controls="ai-assistant-panel"
        onClick={onClick}
        onMouseEnter={showHint}
        onFocus={showHint}
      >
        <svg className="ai-mascot-illustration" viewBox="0 0 180 190" role="img" aria-hidden="true">
          <defs>
            <linearGradient id="mascot-shell" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stopColor="#ffffff" />
              <stop offset="1" stopColor="#c8e5ff" />
            </linearGradient>
            <linearGradient id="mascot-blue" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stopColor="#69c3ff" />
              <stop offset="1" stopColor="#2573d5" />
            </linearGradient>
            <linearGradient id="mascot-screen" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#203e70" />
              <stop offset="1" stopColor="#122a50" />
            </linearGradient>
            <radialGradient id="mascot-cheek" cx="50%" cy="50%" r="50%">
              <stop offset="0" stopColor="#ff9a9a" stopOpacity=".8" />
              <stop offset="1" stopColor="#ff9a9a" stopOpacity="0" />
            </radialGradient>
          </defs>

          <ellipse className="ai-mascot-shadow" cx="91" cy="178" rx="48" ry="7" />
          <g className="ai-mascot-float">
            <path d="M88 37V24" fill="none" stroke="#4089dc" strokeWidth="6" strokeLinecap="round" />
            <circle cx="88" cy="19" r="8" fill="url(#mascot-blue)" />
            <circle cx="85" cy="16" r="2.5" fill="#fff" opacity=".8" />

            <rect x="27" y="72" width="19" height="25" rx="9" fill="url(#mascot-blue)" />
            <rect x="137" y="72" width="19" height="25" rx="9" fill="url(#mascot-blue)" />

            <path d="M50 119c-13 1-21 10-22 22l-1 14c0 5 4 9 9 9s9-4 9-9v-7l10-4Z" fill="url(#mascot-shell)" stroke="#74aee8" strokeWidth="3" />
            <path d="M55 111h67c10 0 18 8 18 18v27c0 11-9 20-20 20H58c-11 0-20-9-20-20v-25c0-11 7-20 17-20Z" fill="url(#mascot-shell)" stroke="#74aee8" strokeWidth="3" />
            <path d="M68 117h40" stroke="#fff" strokeWidth="4" strokeLinecap="round" opacity=".9" />
            <circle cx="89" cy="147" r="13" fill="url(#mascot-blue)" />
            <path d="m84 147 4 4 7-8" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />

            <rect x="36" y="37" width="108" height="79" rx="34" fill="url(#mascot-shell)" stroke="#74aee8" strokeWidth="3" />
            <path d="M53 45c13-6 55-7 70 1" fill="none" stroke="#fff" strokeWidth="5" strokeLinecap="round" opacity=".9" />
            <rect x="48" y="51" width="84" height="53" rx="22" fill="url(#mascot-screen)" />
            <path d="M57 57c13-5 40-6 53-2" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" opacity=".12" />

            <ellipse cx="68" cy="77" rx="7" ry="9" fill="#9ce7ff" className="ai-mascot-eye" />
            <ellipse cx="112" cy="77" rx="7" ry="9" fill="#9ce7ff" className="ai-mascot-eye" />
            <circle cx="70" cy="74" r="2.5" fill="#fff" />
            <circle cx="114" cy="74" r="2.5" fill="#fff" />
            <ellipse cx="57" cy="87" rx="9" ry="5" fill="url(#mascot-cheek)" />
            <ellipse cx="123" cy="87" rx="9" ry="5" fill="url(#mascot-cheek)" />
            <path d="M79 88c5 6 17 6 22 0" fill="none" stroke="#9ce7ff" strokeWidth="3" strokeLinecap="round" />

            <g className="ai-mascot-wave-arm">
              <path d="M119 130c9-3 15-10 17-20l4-16c2-7-2-12-7-13s-9 3-11 9l-4 12c-2 5-6 7-12 8" fill="url(#mascot-shell)" stroke="#74aee8" strokeWidth="3" strokeLinejoin="round" />
              <path d="m133 88 3-31c0-5 3-8 7-8s7 3 7 8l-1 16c5-5 10-4 12 0s-1 8-5 11c5-2 9 1 9 5s-4 7-9 7c4 1 6 5 4 8s-7 4-11 2l-8 7Z" fill="url(#mascot-shell)" stroke="#74aee8" strokeWidth="3" strokeLinejoin="round" />
              <path d="m143 55-1 18m10-1-2 8" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" />
            </g>
          </g>
        </svg>
      </button>
    </div>
  );
}