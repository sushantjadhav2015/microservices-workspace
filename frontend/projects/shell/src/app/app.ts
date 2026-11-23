import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LucideAngularModule, Layers, Package, ShoppingBag } from 'lucide-angular';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, LucideAngularModule],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/catalog"><lucide-icon [img]="layers" />Workspace<span> / Operations</span></a>
      <span class="environment">LOCAL</span>
    </header>
    <div class="workspace-layout">
      <nav aria-label="Main navigation">
        <p class="nav-label">WORKSPACE</p>
        <a routerLink="/catalog" routerLinkActive="active"><lucide-icon [img]="package" />Catalog</a>
        <a routerLink="/orders" routerLinkActive="active"><lucide-icon [img]="shoppingBag" />Orders</a>
      </nav>
      <main><router-outlet /></main>
    </div>
  `
})
export class App {
  readonly layers = Layers;
  readonly package = Package;
  readonly shoppingBag = ShoppingBag;
}
