import { money } from "./format";

export function sentenceCase(value) {
  return String(value ?? "")
    .toLowerCase()
    .replace(/(^|[\s_-])([a-z])/g, (_, boundary, letter) => `${boundary}${letter.toUpperCase()}`)
    .replace(/[_-]/g, " ");
}

export function statusClass(status) {
  switch (String(status ?? "").toUpperCase()) {
    case "ACTIVE":
    case "APPROVED":
    case "REDEEMED":
      return "status-success";
    case "PENDING":
    case "FROZEN":
    case "MATURED":
      return "status-warning";
    case "REJECTED":
      return "status-danger";
    default:
      return "status-neutral";
  }
}

export function signedMoney(value, direction) {
  return `${direction === "CREDIT" ? "+" : "-"}${money(value)}`;
}

export function initials(name) {
  return String(name ?? "")
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase();
}