package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {

    private static final int MAX_UNITS_BY_TYPE = 11;
    // Армия компьютера занимает левые 3 столбца поля (x = 0..2),
    // как этого ожидают программы юнитов игрока (User*Program) и отладочный пресет игры.
    private static final int FIELD_COLUMNS = 3;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        // Шаг 1: сортируем типы юнитов по убыванию attack/cost,
        // при равенстве — по убыванию health/cost.
        // Сложность: O(T log T), где T — число типов юнитов.
        List<Unit> sorted = new ArrayList<>(unitList);
        Comparator<Unit> byEfficiency = Comparator
                .comparingDouble((Unit u) -> (double) u.getBaseAttack() / u.getCost())
                .reversed()
                .thenComparing((Unit u) -> (double) u.getHealth() / u.getCost(), Comparator.reverseOrder());
        sorted.sort(byEfficiency);

        // Шаг 2: жадный выбор. Идём по отсортированному списку и для каждого типа
        // берём min(11, remaining / cost) юнитов, пока хватает очков.
        // Сложность: O(T + M), где M — итоговое число юнитов в армии.
        List<Unit> armyUnits = new ArrayList<>();
        int remaining = maxPoints;
        for (Unit prototype : sorted) {
            if (prototype.getCost() <= 0) {
                continue; // защита от деления на ноль
            }
            int count = Math.min(MAX_UNITS_BY_TYPE, remaining / prototype.getCost());
            for (int i = 0; i < count; i++) {
                armyUnits.add(copyOf(prototype, prototype.getName() + " " + (i + 1)));
                remaining -= prototype.getCost();
            }
        }

        // Шаг 3: расстановка по полю. Армия компьютера стоит в левых 3 столбцах (x = 0..2),
        // ряды заполняются по 3 юнита: (x, y) = (i % 3, i / 3). Никакие юниты при этом
        // не удаляются — состав и потраченные очки не меняются.
        // Максимум 4 × 11 = 44 юнита → y ≤ 14, что укладывается в высоту поля (21).
        // Сложность: O(M).
        for (int i = 0; i < armyUnits.size(); i++) {
            Unit unit = armyUnits.get(i);
            unit.setxCoordinate(i % FIELD_COLUMNS);
            unit.setyCoordinate(i / FIELD_COLUMNS);
        }

        // points = суммарная стоимость всех юнитов армии в очках.
        Army army = new Army();
        army.setUnits(armyUnits);
        army.setPoints(maxPoints - remaining);
        return army;
    }

    private Unit copyOf(Unit prototype, String name) {
        return new Unit(
                name,
                prototype.getUnitType(),
                prototype.getHealth(),
                prototype.getBaseAttack(),
                prototype.getCost(),
                prototype.getAttackType(),
                prototype.getAttackBonuses() != null ? new HashMap<>(prototype.getAttackBonuses()) : null,
                prototype.getDefenceBonuses() != null ? new HashMap<>(prototype.getDefenceBonuses()) : null,
                0, 0
        );
    }
}
