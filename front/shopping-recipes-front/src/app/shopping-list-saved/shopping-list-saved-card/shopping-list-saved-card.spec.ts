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
});
