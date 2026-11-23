import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { LucideAngularModule, Plus, RefreshCw } from 'lucide-angular';

interface Order {
  id: string;
  customer: string;
  description: string;
  quantity: number;
  createdAt: string;
}

@Component({
  selector: 'app-root',
  imports: [DatePipe, FormsModule, LucideAngularModule],
  template: `
    <section><p class="eyebrow">FULFILLMENT</p>
      <div class="section-heading"><div><h1>Orders</h1><p class="muted">{{ orders().length }} orders</p></div>
        <button class="icon-button" type="button" title="Refresh orders" aria-label="Refresh orders" [disabled]="loading()" (click)="load()"><lucide-icon [img]="refresh" /></button>
      </div>
      <form class="entry-form orders-form" #orderForm="ngForm" (ngSubmit)="save()">
        <label>Customer<input name="customer" [(ngModel)]="customer" required maxlength="120" placeholder="Customer name" /></label>
        <label>Order description<input name="description" [(ngModel)]="description" required maxlength="240" placeholder="Order details" /></label>
        <label>Quantity<input name="quantity" type="number" [(ngModel)]="quantity" required min="1" max="10000" step="1" /></label>
        <button type="submit" [disabled]="orderForm.invalid || saving()"><lucide-icon [img]="plus" />{{ saving() ? 'Creating...' : 'Create order' }}</button>
      </form>
      @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice" role="status">{{ notice() }}</p> }
      @if (loading()) { <p role="status" class="muted">Loading orders...</p> }
      <div class="table-scroll"><table><thead><tr><th>Customer</th><th>Description</th><th class="numeric">Quantity</th><th>Created</th></tr></thead>
        <tbody>@for (order of orders(); track order.id) {
          <tr><td class="strong">{{ order.customer }}</td><td>{{ order.description }}</td><td class="numeric">{{ order.quantity }}</td><td>{{ order.createdAt | date:'mediumDate' }}</td></tr>
        } @empty { @if (!loading() && !error()) { <tr><td colspan="4" class="empty">No orders yet.</td></tr> } }</tbody>
      </table></div>
    </section>
  `
})
export class App {
  private readonly http = inject(HttpClient);
  readonly orders = signal<Order[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly plus = Plus;
  readonly refresh = RefreshCw;
  customer = '';
  description = '';
  quantity: number | null = 1;

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.http.get<Order[]>('/api/orders').pipe(timeout(10000), finalize(() => this.loading.set(false))).subscribe({
      next: orders => this.orders.set(orders),
      error: () => this.error.set('Orders could not be loaded. Please try again.')
    });
  }

  save(): void {
    if (this.saving() || !this.customer.trim() || !this.description.trim() || this.quantity === null || !Number.isInteger(this.quantity) || this.quantity < 1) {
      return;
    }

    this.saving.set(true);
    this.error.set('');
    this.notice.set('');
    this.http.post<Order>('/api/orders', { customer: this.customer.trim(), description: this.description.trim(), quantity: this.quantity })
      .pipe(timeout(10000), finalize(() => this.saving.set(false))).subscribe({
        next: order => {
          this.orders.update(orders => [order, ...orders]);
          this.customer = '';
          this.description = '';
          this.quantity = 1;
          this.notice.set('Order created.');
        },
        error: () => this.error.set('Order could not be saved. Refresh the list before retrying.')
      });
  }
}
