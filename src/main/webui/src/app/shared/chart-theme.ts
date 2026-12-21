/**
 * Colors for charts. Categorical series follow a fixed order that has been checked for color vision deficiencies.
 * Text always uses the UI text colors, never the series color.
 */
export interface ChartTheme {
  dark: boolean;
  series: string[];
  text: string;
  muted: string;
  grid: string;
  surface: string;
}

const LIGHT_SERIES = ['#257de0', '#f47230', '#00b894', '#f2a600'];
const DARK_SERIES = ['#338ced', '#e76624', '#00a888', '#d28e05'];

export function currentChartTheme(): ChartTheme {
  const dark = window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false;
  const styles = getComputedStyle(document.documentElement);
  const read = (name: string, fallback: string) => styles.getPropertyValue(name).trim() || fallback;
  return {
    dark,
    series: dark ? DARK_SERIES : LIGHT_SERIES,
    text: read('--text', dark ? '#e8eaed' : '#1c1f24'),
    muted: read('--muted', dark ? '#9aa0a6' : '#6b7280'),
    grid: read('--border', dark ? '#2c3036' : '#e3e6eb'),
    surface: read('--surface', dark ? '#1b1e22' : '#ffffff'),
  };
}

const formatters = new Map<string, Intl.NumberFormat>();

/** Cached number formats per locale and kind, so charts format numbers like the rest of the UI. */
function euroFormat(locale: string, kind: 'full' | 'whole' | 'compact'): Intl.NumberFormat {
  const id = `${locale}|${kind}`;
  const cached = formatters.get(id);
  if (cached) {
    return cached;
  }
  const options: Intl.NumberFormatOptions =
    kind === 'full'
      ? { style: 'currency', currency: 'EUR' }
      : kind === 'whole'
        ? { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 }
        : { style: 'currency', currency: 'EUR', notation: 'compact', maximumFractionDigits: 1 };
  const created = new Intl.NumberFormat(locale, options);
  formatters.set(id, created);
  return created;
}

/** Same font as the UI, so ECharts measures labels correctly. */
export const CHART_FONT = "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif";

export function formatEuro(value: number, locale: string): string {
  return euroFormat(locale, 'full').format(value);
}

export function formatEuroShort(value: number, locale: string): string {
  return euroFormat(locale, Math.abs(value) >= 100000 ? 'compact' : 'whole').format(value);
}

const HTML_ESCAPES: Record<string, string> = {
  '&': '&amp;',
  '<': '&lt;',
  '>': '&gt;',
  '"': '&quot;',
  "'": '&#39;',
};

/**
 * ECharts renders tooltip formatter results as HTML, so every text from data must be escaped before it is put into
 * such a string; otherwise a name like `<img onerror=...>` would run as script.
 */
export function escapeHtml(text: string): string {
  return text.replace(/[&<>"']/g, (character) => HTML_ESCAPES[character]);
}

export function tooltipStyle(theme: ChartTheme): Record<string, unknown> {
  return {
    backgroundColor: theme.surface,
    borderColor: theme.grid,
    textStyle: { color: theme.text, fontSize: 12 },
    extraCssText: 'box-shadow: 0 4px 12px rgba(0,0,0,0.12); border-radius: 8px;',
  };
}
