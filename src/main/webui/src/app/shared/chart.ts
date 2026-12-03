import { Component, ElementRef, OnDestroy, afterNextRender, effect, inject, input, output } from '@angular/core';
import { BarChart, LineChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import * as echarts from 'echarts/core';
import { SVGRenderer } from 'echarts/renderers';

echarts.use([BarChart, LineChart, GridComponent, LegendComponent, TooltipComponent, SVGRenderer]);

export type ChartOption = echarts.EChartsCoreOption;

/**
 * Thin wrapper around ECharts: renders the given options and resizes automatically.
 */
@Component({
  selector: 'app-chart',
  template: '',
  styles: [':host { display: block; width: 100%; }'],
})
export class ChartComponent implements OnDestroy {
  readonly option = input.required<ChartOption>();
  readonly height = input<number>(280);
  /** Index of the clicked data point. */
  readonly pointClick = output<number>();

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private chart: echarts.ECharts | null = null;
  private resizeObserver: ResizeObserver | null = null;

  constructor() {
    afterNextRender(() => {
      this.host.nativeElement.style.height = `${this.height()}px`;
      this.chart = echarts.init(this.host.nativeElement, null, { renderer: 'svg' });
      this.chart.setOption(this.option(), true);
      this.chart.on('click', (params) => this.pointClick.emit(params.dataIndex));
      this.resizeObserver = new ResizeObserver(() => this.chart?.resize());
      this.resizeObserver.observe(this.host.nativeElement);
    });
    effect(() => {
      const option = this.option();
      const height = this.height();
      if (this.chart) {
        this.host.nativeElement.style.height = `${height}px`;
        this.chart.setOption(option, true);
        this.chart.resize();
      }
    });
  }

  ngOnDestroy(): void {
    this.resizeObserver?.disconnect();
    this.chart?.dispose();
  }
}
