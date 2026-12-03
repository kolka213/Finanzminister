/**
 * Farben für Diagramme. Kategorische Reihen folgen einer festen, auf Farbsehschwächen geprüften Reihenfolge.
 * Texte nutzen immer die Texttöne der Oberfläche, nie die Reihenfarbe.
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

const euro = new Intl.NumberFormat('de-DE', { style: 'currency', currency: 'EUR' });
const euroWhole = new Intl.NumberFormat('de-DE', { maximumFractionDigits: 0 });
const euroCompact = new Intl.NumberFormat('de-DE', { notation: 'compact', maximumFractionDigits: 1 });

/** Gleiche Schrift wie die Oberfläche, damit ECharts Beschriftungen korrekt vermisst. */
export const CHART_FONT = "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif";

export function formatEuro(value: number): string {
  return euro.format(value);
}

export function formatEuroShort(value: number): string {
  const formatted = Math.abs(value) >= 100000 ? euroCompact.format(value) : euroWhole.format(value);
  return `${formatted} €`;
}

export function tooltipStyle(theme: ChartTheme): Record<string, unknown> {
  return {
    backgroundColor: theme.surface,
    borderColor: theme.grid,
    textStyle: { color: theme.text, fontSize: 12 },
    extraCssText: 'box-shadow: 0 4px 12px rgba(0,0,0,0.12); border-radius: 8px;',
  };
}
