import { TestBed } from '@angular/core/testing';
import { PageHeader } from './page-header';

describe('PageHeader', () => {
  it('should render eyebrow, title and subtitle', async () => {
    const fixture = TestBed.createComponent(PageHeader);
    fixture.componentRef.setInput('eyebrow', 'Fase 7');
    fixture.componentRef.setInput('title', 'UniCine');
    fixture.componentRef.setInput('subtitle', 'Angular 22');
    fixture.detectChanges();
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('UniCine');
    expect(compiled.textContent).toContain('Fase 7');
    expect(compiled.textContent).toContain('Angular 22');
  });
});
