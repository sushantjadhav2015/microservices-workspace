import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { LucideAngularModule, Plus, RefreshCw, Package } from 'lucide-angular';

interface Product {
  id: string;
  name: string;
  price: number;
}

@Component({
  selector: 'app-root',
  imports: [CurrencyPipe, FormsModule, LucideAngularModule],
  template: `
    <section>
      <p class="eyebrow">INVENTORY</p>
      <div class="section-heading"><div><h1>Product catalog</h1><p class="muted">{{ products().length }} products</p></div>
        <button class="icon-button" type="button" title="Refresh products" aria-label="Refresh products" [disabled]="loading()" (click)="load()"><lucide-icon [img]="refresh" /></button>
      </div>
      <form class="entry-form" #productForm="ngForm" (ngSubmit)="save()">
        <label>Product name<input name="name" [(ngModel)]="name" required maxlength="120" placeholder="e.g. Studio headphones" /></label>
        <label>Price (USD)<input name="price" type="number" [(ngModel)]="price" required min="0.01" max="9999999.99" step="0.01" /></label>
        <button type="submit" [disabled]="productForm.invalid || saving()"><lucide-icon [img]="plus" />{{ saving() ? 'Adding...' : 'Add product' }}</button>
      </form>
      @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice" role="status">{{ notice() }}</p> }
      @if (loading()) { <p role="status" class="muted">Loading products...</p> }
      <div class="table-scroll"><table><thead><tr><th>Product</th><th>Reference</th><th class="numeric">Price</th></tr></thead>
        <tbody>@for (product of products(); track product.id) {
          <tr><td><div class="product-name"><span class="product-icon"><lucide-icon [img]="package" /></span>{{ product.name }}</div></td><td class="reference">{{ product.id.slice(0, 8) }}</td><td class="numeric">{{ product.price | currency:'USD' }}</td></tr>
        } @empty { @if (!loading() && !error()) { <tr><td colspan="3" class="empty">No products yet.</td></tr> } }</tbody>
      </table></div>
      <div class="catalog-footer"><img src="https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=320&auto=format&fit=crop&q=80" alt="Laptop on a work desk" width="160" height="100" /><div><p class="eyebrow">YOUR COLLECTION</p><h2>Every detail, in one place.</h2></div></div>
    </section>
  `
})
export class App {
  private readonly http = inject(HttpClient);
  readonly products = signal<Product[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly plus = Plus;
  readonly refresh = RefreshCw;
  readonly package = Package;
  name = '';
  price: number | null = null;

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.http.get<Product[]>('/api/catalog/products').pipe(timeout(10000), finalize(() => this.loading.set(false))).subscribe({
      next: products => this.products.set(products),
      error: () => this.error.set('Products could not be loaded. Please try again.')
    });
  }

  save(): void {
    if (this.saving() || !this.name.trim() || this.price === null || this.price <= 0) {
      return;
    }

    this.saving.set(true);
    this.error.set('');
    this.notice.set('');
    this.http.post<Product>('/api/catalog/products', { name: this.name.trim(), price: this.price })
      .pipe(timeout(10000), finalize(() => this.saving.set(false))).subscribe({
        next: product => {
          this.products.update(products => [product, ...products]);
          this.name = '';
          this.price = null;
          this.notice.set('Product added.');
        },
        error: () => this.error.set('Product could not be saved. Refresh the list before retrying.')
      });
  }
}
