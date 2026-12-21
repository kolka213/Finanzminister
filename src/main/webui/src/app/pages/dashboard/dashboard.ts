import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, LOCALE_ID, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { CategorySpending, Dashboard } from '../../api/models';
import { DashboardService } from '../../api/services';
import { ChartComponent, ChartOption } from '../../shared/chart';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';
import {
  CHART_FONT,
  currentChartTheme,
  escapeHtml,
  formatEuro,
  formatEuroShort,
  tooltipStyle,
} from '../../shared/chart-theme';

const MAX_CATEGORIES = 10;

interface Period {
  id: string;
  label: string;
  months: number;
}

@Component({
  selector: 'app-dashboard',
  imports: [ChartComponent, CurrencyPipe, DatePipe, FormsModule, RouterLink, TranslatePipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class DashboardPage implements OnInit {
  private readonly dashboardService = inject(DashboardService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18n);
  private readonly locale = inject(LOCALE_ID);
  private readonly monthNames = new Intl.DateTimeFormat(this.locale, { month: 'short' });

  protected readonly periods: Period[] = [
    { id: '3', label: this.i18n.t('dashboard.months', { count: 3 }), months: 3 },
    { id: '6', label: this.i18n.t('dashboard.months', { count: 6 }), months: 6 },
    { id: '12', label: this.i18n.t('dashboard.months', { count: 12 }), months: 12 },
    { id: 'year', label: this.i18n.t('dashboard.thisYear'), months: new Date().getMonth() + 1 },
  ];
  protected period = '12';
  protected readonly data = signal<Dashboard | null>(null);
  protected readonly showTable = signal(false);

  protected readonly categoryRows = computed<CategorySpending[]>(() => {
    const categories = (this.data()?.categories ?? []).map((category) => ({
      ...category,
      name: this.i18n.categoryName(category.categoryId === null ? null : category.name, category.code),
    }));
    if (categories.length <= MAX_CATEGORIES) {
      return categories;
    }
    const rest = categories.slice(MAX_CATEGORIES - 1);
    const other: CategorySpending = {
      categoryId: -1,
      name: this.i18n.t('dashboard.more', { count: rest.length }),
      code: null,
      color: '#BDBDBD',
      amount: rest.reduce((sum, item) => sum + item.amount, 0),
    };
    return [...categories.slice(0, MAX_CATEGORIES - 1), other];
  });

  protected readonly cashflowOption = computed<ChartOption | null>(() => {
    const data = this.data();
    if (!data) {
      return null;
    }
    const theme = currentChartTheme();
    const labels = data.months.map((month) => this.monthLabel(month.month, data.months.length > 12));
    const bar = { type: 'bar', barMaxWidth: 18, barGap: '15%', itemStyle: { borderRadius: [4, 4, 0, 0] } };
    return {
      color: theme.series,
      textStyle: { fontFamily: CHART_FONT },
      grid: { left: 8, right: 8, top: 36, bottom: 4, containLabel: true },
      legend: {
        top: 0,
        left: 0,
        icon: 'roundRect',
        itemWidth: 10,
        itemHeight: 10,
        itemGap: 20,
        textStyle: { color: theme.text, fontFamily: CHART_FONT },
      },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow', shadowStyle: { color: theme.dark ? 'rgba(255,255,255,0.05)' : 'rgba(0,0,0,0.04)' } },
        valueFormatter: (value: number) => formatEuro(value, this.locale),
        ...tooltipStyle(theme),
      },
      xAxis: {
        type: 'category',
        data: labels,
        axisLine: { lineStyle: { color: theme.grid } },
        axisTick: { show: false },
        axisLabel: { color: theme.muted },
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: theme.grid } },
        axisLabel: { color: theme.muted, formatter: (value: number) => formatEuroShort(value, this.locale) },
      },
      series: [
        { ...bar, name: this.i18n.t('common.income'), data: data.months.map((month) => month.income) },
        { ...bar, name: this.i18n.t('common.expenses'), data: data.months.map((month) => month.expenses) },
      ],
    };
  });

  protected readonly categoryOption = computed<ChartOption | null>(() => {
    const rows = this.categoryRows();
    if (rows.length === 0) {
      return null;
    }
    const theme = currentChartTheme();
    const ordered = [...rows].reverse();
    return {
      textStyle: { fontFamily: CHART_FONT },
      grid: { left: 8, right: 72, top: 4, bottom: 4, containLabel: true },
      tooltip: {
        trigger: 'item',
        formatter: (params: { name: string; value: number }) => `${escapeHtml(params.name)}<br/><b>${formatEuro(params.value, this.locale)}</b>`,
        ...tooltipStyle(theme),
      },
      xAxis: { type: 'value', show: false },
      yAxis: {
        type: 'category',
        data: ordered.map((row) => row.name),
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: theme.text },
      },
      series: [
        {
          type: 'bar',
          barMaxWidth: 16,
          cursor: 'pointer',
          data: ordered.map((row) => ({ value: row.amount, itemStyle: { color: theme.series[0] } })),
          itemStyle: { borderRadius: [0, 4, 4, 0] },
          label: {
            show: true,
            position: 'right',
            color: theme.muted,
            formatter: (params: { value: number }) => formatEuroShort(params.value, this.locale),
          },
        },
      ],
    };
  });

  protected readonly balanceOption = computed<ChartOption | null>(() => {
    const data = this.data();
    if (!data || data.balances.length === 0) {
      return null;
    }
    const theme = currentChartTheme();
    return {
      color: [theme.series[0]],
      textStyle: { fontFamily: CHART_FONT },
      grid: { left: 8, right: 8, top: 12, bottom: 4, containLabel: true },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'line', lineStyle: { color: theme.muted, type: 'dashed' } },
        valueFormatter: (value: number) => formatEuro(value, this.locale),
        ...tooltipStyle(theme),
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: data.balances.map((point) => this.monthLabel(point.date.slice(0, 7), data.balances.length > 12)),
        axisLine: { lineStyle: { color: theme.grid } },
        axisTick: { show: false },
        axisLabel: { color: theme.muted },
      },
      yAxis: {
        type: 'value',
        scale: true,
        splitLine: { lineStyle: { color: theme.grid } },
        axisLabel: { color: theme.muted, formatter: (value: number) => formatEuroShort(value, this.locale) },
      },
      series: [
        {
          name: this.i18n.t('dashboard.balance'),
          type: 'line',
          data: data.balances.map((point) => point.balance),
          lineStyle: { width: 2 },
          symbol: 'circle',
          symbolSize: 8,
          showSymbol: false,
          areaStyle: { opacity: 0.08 },
        },
      ],
    };
  });

  ngOnInit(): void {
    this.reload();
  }

  protected reload(): void {
    const months = this.periods.find((period) => period.id === this.period)?.months ?? 12;
    const now = new Date();
    const to = this.yearMonth(now.getFullYear(), now.getMonth());
    const start = new Date(now.getFullYear(), now.getMonth() - (months - 1), 1);
    const from = this.yearMonth(start.getFullYear(), start.getMonth());
    this.dashboardService.getDashboard({ from, to }).subscribe((data) => this.data.set(data));
  }

  protected openCategory(row: CategorySpending): void {
    if (row.categoryId === -1) {
      return;
    }
    this.router.navigate(['/umsaetze'], {
      queryParams: { category: row.categoryId ?? 'none' },
    });
  }

  protected chartClick(index: number): void {
    const ordered = [...this.categoryRows()].reverse();
    const row = ordered[index];
    if (row) {
      this.openCategory(row);
    }
  }

  protected monthLabel(month: string, withYear: boolean): string {
    const [year, number] = month.split('-').map(Number);
    const name = this.monthNames.format(new Date(year, number - 1, 1)).replace('.', '');
    return withYear || number === 1 ? `${name} ${String(year).slice(2)}` : name;
  }

  private yearMonth(year: number, monthIndex: number): string {
    return `${year}-${String(monthIndex + 1).padStart(2, '0')}`;
  }
}
