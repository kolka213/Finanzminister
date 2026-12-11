import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AccountDto, BookingDto, BookingPage, CategoryDto } from '../../api/models';
import { AccountsService, BookingsService, CategoriesService } from '../../api/services';
import { I18n } from '../../i18n/i18n';
import { CategoryNamePipe, TranslatePipe } from '../../i18n/translate.pipe';
import { RefundChange, RefundDialog } from './refund-dialog';

const UNCATEGORIZED = 'none';
const PAGE_SIZE = 50;

@Component({
  selector: 'app-bookings',
  imports: [FormsModule, CurrencyPipe, DatePipe, TranslatePipe, CategoryNamePipe, RefundDialog],
  templateUrl: './bookings.html',
  styleUrl: './bookings.scss',
})
export class BookingsPage implements OnInit {
  private readonly bookingService = inject(BookingsService);
  private readonly accountService = inject(AccountsService);
  private readonly categoryService = inject(CategoriesService);
  private readonly route = inject(ActivatedRoute);
  private readonly i18n = inject(I18n);

  protected readonly uncategorizedValue = UNCATEGORIZED;
  protected readonly accounts = signal<AccountDto[]>([]);
  protected readonly categories = signal<CategoryDto[]>([]);
  protected readonly result = signal<BookingPage | null>(null);
  protected readonly notice = signal<string | null>(null);
  protected readonly filtersOpen = signal(false);
  /** Booking whose refund dialog is open. */
  protected readonly refundBooking = signal<BookingDto | null>(null);

  protected accountId: number | null = null;
  protected contractId: number | null = null;
  protected category: string = '';
  protected month: string = '';
  protected search: string = '';
  protected page = 0;

  protected readonly pageCount = computed(() => {
    const current = this.result();
    return current ? Math.max(1, Math.ceil(current.totalCount / current.size)) : 1;
  });

  ngOnInit(): void {
    this.accountService.listAccounts().subscribe((accounts) => this.accounts.set(accounts));
    this.categoryService
      .listCategories()
      .subscribe((categories) => this.categories.set(categories));
    const params = this.route.snapshot.queryParamMap;
    this.accountId = params.has('accountId') ? Number(params.get('accountId')) : null;
    this.category = params.get('category') ?? '';
    this.contractId = params.has('contractId') ? Number(params.get('contractId')) : null;
    const from = params.get('from');
    if (from) {
      this.month = from.slice(0, 7);
    }
    this.reload();
  }

  /** Number of active filters besides the search, for the filter button on phones. */
  protected activeFilters(): number {
    return [
      this.accountId !== null,
      this.category !== '',
      this.month !== '',
      this.contractId !== null,
    ].filter(Boolean).length;
  }

  protected resetFilters(): void {
    this.accountId = null;
    this.category = '';
    this.month = '';
    this.contractId = null;
    this.filterChanged();
  }

  protected filterChanged(): void {
    this.page = 0;
    this.reload();
  }

  protected clearContract(): void {
    this.contractId = null;
    this.filterChanged();
  }

  protected goTo(page: number): void {
    this.page = page;
    this.reload();
  }

  protected changeCategory(booking: BookingDto, value: string): void {
    const categoryId = value === '' ? null : Number(value);
    const request = { categoryId, createRule: categoryId !== null };
    this.bookingService
      .assignBookingCategory({ id: booking.id, body: request })
      .subscribe((result) => {
        if (result.rule) {
          const others =
            result.recategorized > 0
              ? this.i18n.t('bookings.recategorized', { count: result.recategorized })
              : '';
          const category = this.i18n.categoryName(
            result.rule.categoryName,
            result.rule.categoryCode,
          );
          this.notice.set(
            this.i18n.t('bookings.ruleSaved', { pattern: result.rule.pattern, category }) + others,
          );
        } else {
          this.notice.set(null);
        }
        this.reload();
      });
  }

  protected refundClosed(change: RefundChange | null): void {
    this.refundBooking.set(null);
    if (change !== null) {
      this.notice.set(
        this.i18n.t(change === 'saved' ? 'bookings.refundSaved' : 'bookings.refundRemoved'),
      );
      this.reload();
    }
  }

  /** Transfers between own accounts never count, so they cannot be linked as refunds. */
  protected isTransfer(booking: BookingDto): boolean {
    return this.categories().some(
      (cat) => cat.id === booking.categoryId && cat.kind === 'TRANSFER',
    );
  }

  protected title(booking: BookingDto): string {
    return booking.counterpartyName ?? booking.bookingText ?? this.i18n.t('common.unknown');
  }

  private reload(): void {
    const [from, to] = this.monthRange();
    this.bookingService
      .searchBookings({
        accountId: this.accountId ?? undefined,
        categoryId:
          this.category && this.category !== UNCATEGORIZED ? Number(this.category) : undefined,
        contractId: this.contractId ?? undefined,
        uncategorized: this.category === UNCATEGORIZED || undefined,
        from: from ?? undefined,
        to: to ?? undefined,
        search: this.search || undefined,
        page: this.page,
        size: PAGE_SIZE,
      })
      .subscribe((page) => this.result.set(page));
  }

  private monthRange(): [string | null, string | null] {
    if (!this.month) {
      return [null, null];
    }
    const [year, month] = this.month.split('-').map(Number);
    const lastDay = new Date(year, month, 0).getDate();
    return [`${this.month}-01`, `${this.month}-${String(lastDay).padStart(2, '0')}`];
  }
}
