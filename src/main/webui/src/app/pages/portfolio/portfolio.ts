import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, LOCALE_ID, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Holding, NetWorthPoint, Portfolio } from '../../api/models';
import { PortfolioService } from '../../api/services';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { ChartComponent, ChartOption } from '../../shared/chart';
import {
  CHART_FONT,
  currentChartTheme,
  formatEuro,
  formatEuroShort,
  tooltipStyle,
} from '../../shared/chart-theme';

const HISTORY_MONTHS = 12;

/**
 * Portfolio holdings (from imported broker trades) and net worth: account balances plus portfolio value.
 */
@Component({
  selector: 'app-portfolio',
  imports: [ChartComponent, CurrencyPipe, DatePipe, DecimalPipe, RouterLink, TranslatePipe],
  templateUrl: './portfolio.html',
  styleUrl: './portfolio.scss',
})
export class PortfolioPage implements OnInit {
  private readonly portfolioService = inject(PortfolioService);
  private readonly i18n = inject(I18n);
  private readonly locale = inject(LOCALE_ID);
  private readonly monthNames = new Intl.DateTimeFormat(this.locale, { month: 'short' });

  protected readonly portfolio = signal<Portfolio | null>(null);
  protected readonly history = signal<NetWorthPoint[]>([]);
  protected readonly current = computed(() => this.history().at(-1) ?? null);

  protected readonly historyOption = computed<ChartOption | null>(() => {
    const points = this.history();
    if (points.length === 0) {
      return null;
    }
    const theme = currentChartTheme();
    const area = {
      type: 'line',
      stack: 'total',
      symbol: 'none',
      lineStyle: { width: 1.5 },
      areaStyle: { opacity: 0.2 },
    };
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
        axisPointer: { type: 'line', lineStyle: { color: theme.muted, type: 'dashed' } },
        valueFormatter: (value: number) => formatEuro(value, this.locale),
        ...tooltipStyle(theme),
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: points.map((point) => this.monthLabel(point.date)),
        axisLine: { lineStyle: { color: theme.grid } },
        axisTick: { show: false },
        axisLabel: { color: theme.muted },
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: theme.grid } },
        axisLabel: {
          color: theme.muted,
          formatter: (value: number) => formatEuroShort(value, this.locale),
        },
      },
      series: [
        { ...area, name: this.i18n.t('portfolio.cash'), data: points.map((point) => point.cash) },
        {
          ...area,
          name: this.i18n.t('portfolio.securities'),
          data: points.map((point) => point.securities),
        },
      ],
    };
  });

  ngOnInit(): void {
    this.reload();
  }

  protected reload(): void {
    const now = new Date();
    const from = new Date(now.getFullYear(), now.getMonth() - (HISTORY_MONTHS - 1), 1);
    this.portfolioService.getPortfolio().subscribe((portfolio) => this.portfolio.set(portfolio));
    this.portfolioService
      .getNetWorth({ from: this.yearMonth(from), to: this.yearMonth(now) })
      .subscribe((history) => this.history.set(history));
  }

  protected updatePrice(holding: Holding, value: number): void {
    if (value > 0 && value !== holding.price) {
      const today = new Date();
      const date = `${this.yearMonth(today)}-${String(today.getDate()).padStart(2, '0')}`;
      this.portfolioService
        .savePrice({ isin: holding.isin, body: { price: value, date } })
        .subscribe(() => this.reload());
    }
  }

  private monthLabel(date: string): string {
    const [year, month] = date.split('-').map(Number);
    const name = this.monthNames.format(new Date(year, month - 1, 1)).replace('.', '');
    return month === 1 ? `${name} ${String(year).slice(2)}` : name;
  }

  private yearMonth(date: Date): string {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
  }
}
