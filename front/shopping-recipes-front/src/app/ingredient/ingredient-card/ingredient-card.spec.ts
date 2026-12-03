import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { IngredientCard } from './ingredient-card';

describe('IngredientCard', () => {
  let component: IngredientCard;
  let fixture: ComponentFixture<IngredientCard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [IngredientCard],
    }).compileComponents();

    fixture = TestBed.createComponent(IngredientCard);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('ingredient', {
      id: 1,
      name: 'Tomate',
      unit: 'PIECE',
    });
    fixture.componentRef.setInput('units', ['PIECE', 'GRAMME']);

    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
