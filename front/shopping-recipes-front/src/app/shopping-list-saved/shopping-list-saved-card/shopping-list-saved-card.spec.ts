import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ShoppingListSavedCard } from './shopping-list-saved-card';

describe('ShoppingListSavedCard', () => {
  let component: ShoppingListSavedCard;
  let fixture: ComponentFixture<ShoppingListSavedCard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ShoppingListSavedCard],
    }).compileComponents();

    fixture = TestBed.createComponent(ShoppingListSavedCard);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('list', {
      id: 1,
      status: 'EN_COURS',
      items: [],
      recipes: [],
      createdAt: '2026-11-20T10:00:00',
      updatedAt: '2026-11-20T10:00:00',
    });

    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display the list number, the creation date and the counters', () => {
    const text = (fixture.nativeElement as HTMLElement).textContent;

    expect(text).toContain('Liste #1');
    expect(text).toContain('Créée le : 20/11/26');
    expect(text).toContain('Nombre de repas : 0');
    expect(text).toContain("Nombre d'ingrédients : 0");
  });

  it('should emit the list id when clicking on the detail button', () => {
    const emitted: number[] = [];
    component.openDetail.subscribe((id) => emitted.push(id));

    const button = (fixture.nativeElement as HTMLElement).querySelector('app-ui-button') as HTMLElement;
    button.click();

    expect(emitted).toEqual([1]);
  });
});
