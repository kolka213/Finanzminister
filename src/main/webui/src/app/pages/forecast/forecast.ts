import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, LOCALE_ID, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Forecast } from '../../api/models';
import { ForecastService } from '../../api/services';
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

@Component({
  selector: 'app-forecast',
  imports: [ChartComponent, CurrencyPipe, DatePipe, RouterLink, TranslatePipe],
  templateUrl: './forecast.html',
  styleUrl: './forecast.scss',
})
export class ForecastPage implements OnInit {
  private readonly forecastService = inject(ForecastService);
  private readonly i18n = inject(I18n);
  private readonly locale = inject(LOCALE_ID);
  private readonly dayFormat = new Intl.DateTimeFormat(this.locale, {
    day: 'numeric',
    month: 'short',
  });

  protected readonly periods = [1, 3, 6, 12].map((months) => ({
    months,
    label: this.i18n.t('forecast.months', { count: months }),
  }));
  protected readonly months = signal(3);
  protected readonly data = signal<Forecast | null>(null);

  protected readonly chartOption = computed<ChartOption | null>(() => {
    const data = this.data();
    if (!data || data.points.length === 0) {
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
        data: data.points.map((point) => this.dayFormat.format(this.parseDate(point.date))),
        axisLine: { lineStyle: { color: theme.grid } },
        axisTick: { show: false },
        axisLabel: { color: theme.muted },
      },
      yAxis: {
        type: 'value',
        scale: true,
        splitLine: { lineStyle: { color: theme.grid } },
        axisLabel: {
          color: theme.muted,
          formatter: (value: number) => formatEuroShort(value, this.locale),
        },
      },
      series: [
        {
          name: this.i18n.t('forecast.chartTitle'),
          type: 'line',
          step: 'end',
          data: data.points.map((point) => point.balance),
          lineStyle: { width: 2 },
          showSymbol: false,
          areaStyle: { opacity: 0.08 },
        },
      ],
    };
  });

  ngOnInit(): void {
    this.reload();
  }

  protected select(months: number): void {
    this.months.set(months);
    this.reload();
  }

  private reload(): void {
    this.forecastService.getForecast({ months: this.months() }).subscribe((data) => this.data.set(data));
  }

  /** Parses an ISO date as a local date, so the day does not shift with the time zone. */
  private parseDate(value: string): Date {
    const [year, month, day] = value.split('-').map(Number);
    return new Date(year, month - 1, day);
  }
}
