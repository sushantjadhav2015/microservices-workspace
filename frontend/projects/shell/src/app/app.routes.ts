import { Routes } from '@angular/router';
import { loadRemoteModule } from '@angular-architects/native-federation';

export const routes: Routes = [
	{ path: '', pathMatch: 'full', redirectTo: 'catalog' },
	{
		path: 'catalog',
		title: 'Catalog | Workspace',
		loadComponent: () => loadRemoteModule('catalog', './Component')
			.then(remote => remote.App)
			.catch(() => import('./unavailable').then(module => module.Unavailable))
	},
	{
		path: 'orders',
		title: 'Orders | Workspace',
		loadComponent: () => loadRemoteModule('orders', './Component')
			.then(remote => remote.App)
			.catch(() => import('./unavailable').then(module => module.Unavailable))
	},
	{ path: '**', redirectTo: 'catalog' }
];
