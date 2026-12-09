import { useEffect, useState } from "react";
import { onWaking, warmUp } from "../api/client";

export default function WakeUpBanner() {
  const [waking, setWaking] = useState(false);
  useEffect(() => {
    warmUp();
    return onWaking(setWaking);
  }, []);
  return waking ? <div className="banner" role="status">The server is waking up. This can take up to a minute…</div> : null;
}