import { Pipe, PipeTransform, inject } from '@angular/core';
import { I18n, Params } from './i18n';

/** {{ 'accounts.title' | t }} or {{ 'bookings.pageOf' | t: { page: 1, pages: 3 } }} */
@Pipe({ name: 't' })
export class TranslatePipe implements PipeTransform {
  private readonly i18n = inject(I18n);

  transform(key: string, params?: Params): string {
    return this.i18n.t(key, params);
  }
}

/** {{ booking.categoryName | categoryName: booking.categoryCode }} */
@Pipe({ name: 'categoryName' })
export class CategoryNamePipe implements PipeTransform {
  private readonly i18n = inject(I18n);

  transform(name: string | null | undefined, code: string | null | undefined): string {
    return this.i18n.categoryName(name, code);
  }
}
