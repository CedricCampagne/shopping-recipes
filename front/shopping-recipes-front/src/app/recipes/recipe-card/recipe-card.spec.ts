import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RecipeCard } from './recipe-card';

describe('RecipeCard', () => {
  let component: RecipeCard;
  let fixture: ComponentFixture<RecipeCard>;

beforeEach(async () => {
  await TestBed.configureTestingModule({
    imports: [RecipeCard],
  }).compileComponents();

  fixture = TestBed.createComponent(RecipeCard);
  component = fixture.componentInstance;

  // On joue le rôle du parent : l'input required doit avoir une valeur
  // avant le premier rendu du template.
  fixture.componentRef.setInput('recipe', {
    id: 1,
    name: 'Salade tomate',
    description: 'Une salade simple aux tomates',
    servings: 4,
  });

  await fixture.whenStable();
});

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
