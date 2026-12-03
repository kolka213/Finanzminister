import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContractService } from '../../api/contract.service';
import { Contract, ContractOverview } from '../../api/models';
import { CategoryNamePipe, TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-contracts',
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink, TranslatePipe, CategoryNamePipe],
  templateUrl: './contracts.html',
  styleUrl: './contracts.scss',
})
export class ContractsPage implements OnInit {
  private readonly contractService = inject(ContractService);

  protected readonly overview = signal<ContractOverview | null>(null);
  protected readonly showHidden = signal(false);
  protected readonly editingId = signal<number | null>(null);
  protected editName = '';

  protected readonly visible = computed(() =>
    (this.overview()?.contracts ?? []).filter((contract) => this.showHidden() || !contract.ignored),
  );
  protected readonly hiddenCount = computed(
    () => (this.overview()?.contracts ?? []).filter((contract) => contract.ignored).length,
  );

  ngOnInit(): void {
    this.contractService.overview().subscribe((overview) => this.overview.set(overview));
  }

  protected detect(): void {
    this.contractService.detect().subscribe((overview) => this.overview.set(overview));
  }

  protected startEdit(contract: Contract): void {
    this.editingId.set(contract.id);
    this.editName = contract.name;
  }

  protected saveName(contract: Contract): void {
    const name = this.editName.trim();
    if (!name || name === contract.name) {
      this.editingId.set(null);
      return;
    }
    this.contractService.update(contract.id, { name }).subscribe(() => {
      this.editingId.set(null);
      this.ngOnInit();
    });
  }

  protected toggleHidden(contract: Contract): void {
    this.contractService.update(contract.id, { ignored: !contract.ignored }).subscribe(() => this.ngOnInit());
  }
}
