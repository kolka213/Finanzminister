import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { map } from 'rxjs';

@Component({
  selector: 'app-placeholder',
  template: `
    <h1>{{ title() }}</h1>
    <section class="card"><p class="muted">Kommt in {{ step() }}.</p></section>
  `,
})
export class PlaceholderPage {
  private readonly route = inject(ActivatedRoute);
  protected readonly title = toSignal(this.route.data.pipe(map((data) => data['title'] as string)));
  protected readonly step = toSignal(this.route.data.pipe(map((data) => data['step'] as string)));
}
