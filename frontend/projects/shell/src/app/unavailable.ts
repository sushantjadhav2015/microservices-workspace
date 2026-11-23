import { Component } from '@angular/core';

@Component({
  selector: 'app-unavailable',
  template: `<section><p class="eyebrow">CONNECTION INTERRUPTED</p><h1>Page unavailable</h1>
    <p role="alert">This part of the workspace could not be loaded.</p>
    <button type="button" (click)="reload()">Try again</button></section>`
})
export class Unavailable {
  reload(): void {
    window.location.reload();
  }
}