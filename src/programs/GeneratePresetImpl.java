package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.*;

public class GeneratePresetImpl implements GeneratePreset {

    private int MAX_UNITS_BY_TYPE = 11;

    private static final int FIELD_COLUMNS = 3;
    private static final int ROWS_PER_ARMY = 21;      // всего строк в поле

    private void placeUnitsRandomly(List<Unit> units) {
        if (units.isEmpty()) return;

        // Перемешиваем порядок — чтобы случайно было, кто куда попадёт
        List<Unit> shuffled = new ArrayList<>(units);
        Collections.shuffle(shuffled);

        // Упаковываем в полные ряды по 3: (x, y) = (i%3, i/3)
        for (int i = 0; i < shuffled.size(); i++) {
            shuffled.get(i).setxCoordinate(i % FIELD_COLUMNS);
            shuffled.get(i).setyCoordinate(i / FIELD_COLUMNS);
        }

        // Если количество не кратно 3 — последний ряд был бы неполным.
        // Убираем «хвост», чтобы снова не словить IndexOutOfBounds.
        int remainder = shuffled.size() % FIELD_COLUMNS;
        if (remainder != 0) {
            for (int i = 0; i < remainder; i++) {
                shuffled.remove(shuffled.size() - 1);
            }
        }

        units.clear();
        units.addAll(shuffled);
    }

    // Нужно узнать наиболее эффективный состав юнитов
    // Определяется:
    // 1) Урон
    // 2) Здоровье
    // Ограничение <= 11 юнитов каждого типа (всего 4 типа - перечислены в unitList, имеют поля
    // урон, здоровье, стоимость в поинтах)
    // maxPoints - банк поинтов, на которые нужно составить армию
    // Алгоритм: формируем кортеж (damage / unitCost, health / unitCost) и сортируем по убыванию
    // Пока что звучит как жадный алгоритм, где после сортировки мы пытаемся покупать юнитов из начала
    // отсортированного по убыванию списка, пока на это хватает денег и имеется ограничение в 11 юнитов каждого типа
    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        System.out.println("generate called: unitList=" + unitList.size()
                + ", maxPoints=" + maxPoints);

        List<Unit> sortedUnits = unitList.stream()
                .sorted((u1, u2) -> {
                            var attPerCost1 = (double) u1.getBaseAttack() / u1.getCost();
                            var healthPerCost1 = (double) u1.getHealth() / u1.getCost();
                            var attPerCost2 = (double) u2.getBaseAttack() / u2.getCost();
                            var healthPerCost2 = (double) u2.getHealth() / u2.getCost();

                            if (attPerCost1 != attPerCost2) return Double.compare(attPerCost2, attPerCost1);
                            return Double.compare(healthPerCost2, healthPerCost1);
                        }
                ).toList();

        List<Unit> unitsForArmy = new ArrayList<>();
        int remainingPoints = maxPoints;

        for (Unit prototype : sortedUnits) {
            int taken = 0;
            while (taken < MAX_UNITS_BY_TYPE && remainingPoints >= prototype.getCost()) {
                String name = prototype.getName() + "_" + (taken + 1);

                Unit copy = new Unit(
                        name,
                        prototype.getUnitType(),
                        prototype.getHealth(),
                        prototype.getBaseAttack(),
                        prototype.getCost(),
                        prototype.getAttackType(),
                        // копируем мапы, чтобы не разделять ссылку с прототипом
                        prototype.getAttackBonuses() != null
                                ? new HashMap<>(prototype.getAttackBonuses()) : null,
                        prototype.getDefenceBonuses() != null
                                ? new HashMap<>(prototype.getDefenceBonuses()) : null,
                        prototype.getxCoordinate(),
                        prototype.getyCoordinate()
                );
                unitsForArmy.add(copy);

                remainingPoints -= prototype.getCost();
                taken++;
            }
        }

        Army army = new Army();
        placeUnitsRandomly(unitsForArmy);
        army.setUnits(unitsForArmy);

        int spent = maxPoints - remainingPoints;
        army.setPoints(spent);

        System.out.println("army built: " + unitsForArmy.size() + " units, points=" + spent);
        unitsForArmy.forEach(u -> System.out.println(
                "  " + u.getName() + " @(" + u.getxCoordinate() + "," + u.getyCoordinate() + ")"));
        return army;
    }
}