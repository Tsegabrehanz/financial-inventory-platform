// currency.js
//
// Responsibility: the one place that knows how to format a money amount
// given its currency, and the list of currencies offered in dropdowns.
// Previously every page hardcoded `currency: "USD"` in
// Intl.NumberFormat regardless of the actual item/transaction currency -
// a real display bug now that the backend supports multiple currencies
// per record. money(amount, currency) fixes that by always formatting
// with the value's own currency.

export const CURRENCIES = ["EUR", "USD", "GBP", "CHF", "JPY"];

export function money(value, currency) {
  return new Intl.NumberFormat(undefined, {
    style: "currency",
    currency: currency || "EUR",
  }).format(value);
}
