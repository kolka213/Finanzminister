import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  AfterViewInit,
  Component,
  ElementRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { BookingDto, RefundLinkDto } from '../../api/models';
import { RefundLinksService } from '../../api/services';
import { I18n } from '../../i18n/i18n';
import { TranslatePipe } from '../../i18n/translate.pipe';

/** What the dialog changed: a link was saved or removed. */
export type RefundChange = 'saved' | 'removed';

/**
 * Links a booking with the expenses or refunds that offset it ("Refund for …"). Suggested exact matches are
 * preselected; an existing link can be changed or removed.
 */
@Component({
  selector: 'app-refund-dialog',
  imports: [FormsModule, CurrencyPipe, DatePipe, TranslatePipe],
  templateUrl: './refund-dialog.html',
  styleUrl: './refund-dialog.scss',
})
export class RefundDialog implements OnInit, AfterViewInit {
  private readonly refundService = inject(RefundLinksService);
  private readonly i18n = inject(I18n);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  /** The booking the dialog was opened for. */
  readonly booking = input.required<BookingDto>();
  /** Emits the change when a link was saved or removed, null when the dialog was closed without changes. */
  readonly closed = output<RefundChange | null>();

  protected readonly candidates = signal<BookingDto[]>([]);
  protected readonly suggested = signal<ReadonlySet<number>>(new Set());
  protected readonly selected = signal<ReadonlySet<number>>(new Set());
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly filter = signal('');

  protected readonly visibleCandidates = computed(() => {
    const text = this.filter().trim().toLowerCase();
    const selected = this.selected();
    return this.candidates().filter(
      (candidate) =>
        !text ||
        selected.has(candidate.id) ||
        [
          candidate.counterpartyName,
          candidate.purpose,
          candidate.bookingText,
          candidate.accountName,
        ]
          .filter((value): value is string => !!value)
          .some((value) => value.toLowerCase().includes(text)),
    );
  });

  /** All bookings of the link as it would be saved: the dialog's booking plus the selected ones. */
  private readonly linked = computed(() => [
    this.booking(),
    ...this.candidates().filter((candidate) => this.selected().has(candidate.id)),
  ]);

  protected readonly expenses = computed(() =>
    this.linked()
      .filter((booking) => booking.amount < 0)
      .reduce((sum, booking) => sum - booking.amount, 0),
  );
  protected readonly refunds = computed(() =>
    this.linked()
      .filter((booking) => booking.amount > 0)
      .reduce((sum, booking) => sum + booking.amount, 0),
  );
  /** Refunds minus expenses, rounded to cents: negative when part of the expenses is not refunded. */
  protected readonly remainder = computed(
    () => Math.round((this.refunds() - this.expenses()) * 100) / 100,
  );
  protected readonly valid = computed(() => this.expenses() > 0 && this.refunds() > 0);

  ngAfterViewInit(): void {
    this.dialog().nativeElement.showModal();
  }

  ngOnInit(): void {
    const linkId = this.booking().refundLinkId;
    this.refundService.refundCandidates({ bookingId: this.booking().id }).subscribe({
      next: (result) => {
        this.suggested.set(new Set(result.suggestedBookingIds));
        if (linkId === null) {
          this.candidates.set(result.candidates);
          this.selected.set(new Set(result.suggestedBookingIds));
          this.loading.set(false);
        } else {
          this.refundService.getRefundLink({ id: linkId }).subscribe({
            next: (link) => this.showLink(link, result.candidates),
            error: (err: HttpErrorResponse) => this.fail(err),
          });
        }
      },
      error: (err: HttpErrorResponse) => this.fail(err),
    });
  }

  protected isLinked(): boolean {
    return this.booking().refundLinkId !== null;
  }

  protected toggle(id: number): void {
    const next = new Set(this.selected());
    if (next.has(id)) {
      next.delete(id);
    } else {
      next.add(id);
    }
    this.selected.set(next);
  }

  protected title(booking: BookingDto): string {
    return booking.counterpartyName ?? booking.bookingText ?? this.i18n.t('common.unknown');
  }

  protected save(): void {
    const body = { bookingIds: this.linked().map((booking) => booking.id) };
    const linkId = this.booking().refundLinkId;
    this.run(
      linkId === null
        ? this.refundService.createRefundLink({ body })
        : this.refundService.updateRefundLink({ id: linkId, body }),
      'saved',
    );
  }

  protected unlink(): void {
    const linkId = this.booking().refundLinkId;
    if (linkId !== null) {
      this.run(this.refundService.deleteRefundLink({ id: linkId }), 'removed');
    }
  }

  protected close(change: RefundChange | null = null): void {
    this.dialog().nativeElement.close();
    this.closed.emit(change);
  }

  private run(request: Observable<unknown>, change: RefundChange): void {
    this.saving.set(true);
    this.error.set(null);
    request.subscribe({
      next: () => this.close(change),
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.error.set(this.i18n.errorMessage(err, 'refunds.saveFailed'));
      },
    });
  }

  private showLink(link: RefundLinkDto, candidates: BookingDto[]): void {
    const others = link.bookings.filter((booking) => booking.id !== this.booking().id);
    this.candidates.set([...others, ...candidates]);
    this.selected.set(new Set(others.map((booking) => booking.id)));
    this.loading.set(false);
  }

  private fail(err: HttpErrorResponse): void {
    this.loading.set(false);
    this.error.set(this.i18n.errorMessage(err, 'refunds.loadFailed'));
  }
}
