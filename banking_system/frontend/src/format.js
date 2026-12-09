const inr = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" });

export const money = (value) => inr.format(Number(value));
export const when = (value) => (value ? new Date(value).toLocaleString() : "");