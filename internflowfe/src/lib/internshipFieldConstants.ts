/**
 * Canonical list of internship field values.
 * The `value` must match exactly the Java enum name in InternshipField.java.
 * The `label` is the human-readable string shown in the UI.
 *
 * When adding a new field:
 *   1. Add it here.
 *   2. Add it to the Java enum InternshipField.java.
 *   That's it — the statistics page picks it up automatically.
 */
export const INTERNSHIP_FIELDS: { value: string; label: string }[] = [
  { value: "FRONTEND",        label: "Frontend Development" },
  { value: "BACKEND",         label: "Backend Development" },
  { value: "FULL_STACK",      label: "Full Stack Development" },
  { value: "MOBILE",          label: "Mobile Development" },
  { value: "DATA_SCIENCE",    label: "Data Science" },
  { value: "AI_ML",           label: "Artificial Intelligence / Machine Learning" },
  { value: "CYBERSECURITY",   label: "Cybersecurity" },
  { value: "DEVOPS",          label: "DevOps" },
  { value: "DATA_ENGINEERING",label: "Database / Data Engineering" },
  { value: "QA",              label: "QA / Software Testing" },
  { value: "EMBEDDED",        label: "Embedded Systems" },
  { value: "GAME_DEV",        label: "Game Development" },
  { value: "OTHER",           label: "Other" },
];

/**
 * Returns the human-readable label for a given field value.
 * Falls back to the raw value itself for legacy / unknown entries,
 * so old DB records never cause a crash.
 */
export function getFieldLabel(value: string | null | undefined): string {
  if (!value) return "Other";
  const found = INTERNSHIP_FIELDS.find((f) => f.value === value);
  return found ? found.label : value;
}
