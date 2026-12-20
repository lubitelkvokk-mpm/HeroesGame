import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;
import programs.GeneratePresetImpl;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

public class GeneratePresetTest {

    private static final int MAX_POINTS = 1500;

    // Прототипы юнитов с реальными характеристиками игры:
    // Archer (10/2/20), Swordsman (20/3/40), Pikeman (15/4/30), Knight (30/5/50)
    private List<Unit> standardPrototypes() {
        return List.of(
                new Unit("Archer", "Archer", 10, 2, 20, "Range combat", null, null, 0, 0),
                new Unit("Swordsman", "Swordsman", 20, 3, 40, "Close combat", null, null, 0, 0),
                new Unit("Pikeman", "Pikeman", 15, 4, 30, "Close combat", null, null, 0, 0),
                new Unit("Knight", "Knight", 30, 5, 50, "Close combat", null, null, 0, 0)
        );
    }

    @Test
    void generate_shouldRespectBudgetAndUnitLimits() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(standardPrototypes(), MAX_POINTS);

        assertNotNull(army, "Армия не должна быть null");
        assertFalse(army.getUnits().isEmpty(), "Армия не должна быть пустой");

        // Бюджет не превышен
        int totalCost = army.getUnits().stream().mapToInt(Unit::getCost).sum();
        assertTrue(totalCost <= MAX_POINTS, "Суммарная стоимость превышает maxPoints");

        // Лимит в 11 юнитов на тип соблюдён
        Map<String, Long> countByType = army.getUnits().stream()
                .collect(Collectors.groupingBy(Unit::getUnitType, Collectors.counting()));
        for (Map.Entry<String, Long> e : countByType.entrySet()) {
            assertTrue(e.getValue() <= 11, "Превышен лимит для " + e.getKey() + ": " + e.getValue());
        }
    }

    @Test
    void generate_shouldSpendBudgetFullyWithStandardTypes() {
        // attack/cost: Pikeman 0.1333 > Knight 0.1 = Archer 0.1 > Swordsman 0.075
        // health/cost (тай-брейк): Knight 0.6 > Archer 0.5
        // Ожидаемый состав: 11 Pikeman (330) + 11 Knight (550) + 11 Archer (220) + 10 Swordsman (400) = 1500
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(standardPrototypes(), MAX_POINTS);

        Map<String, Long> countByType = army.getUnits().stream()
                .collect(Collectors.groupingBy(Unit::getUnitType, Collectors.counting()));

        assertEquals(11, countByType.getOrDefault("Pikeman", 0L), "Pikeman");
        assertEquals(11, countByType.getOrDefault("Knight", 0L), "Knight");
        assertEquals(11, countByType.getOrDefault("Archer", 0L), "Archer");
        assertEquals(10, countByType.getOrDefault("Swordsman", 0L), "Swordsman");

        int totalCost = army.getUnits().stream().mapToInt(Unit::getCost).sum();
        assertEquals(MAX_POINTS, totalCost, "Бюджет должен быть потрачен полностью");
        assertEquals(MAX_POINTS, army.getPoints(), "army.points должно равняться потраченным очкам");
    }

    @Test
    void generate_withRealGamePrototypeStats() {
        // Реальные прототипы из ArmyCreationScreen.createAvailableUnits():
        // Knight (30/5/50), Swordsman (20/4/40), Pikeman (15/3/30), Archer (10/2/20).
        // У всех attack/cost = 0.1, поэтому решает health/cost:
        // Knight 0.6 > Swordsman = Pikeman = Archer = 0.5 (при равенстве — исходный порядок).
        List<Unit> realPrototypes = List.of(
                new Unit("Knight", "Knight", 30, 5, 50, "Close combat", null, null, 0, 0),
                new Unit("Swordsman", "Swordsman", 20, 4, 40, "Close combat", null, null, 0, 0),
                new Unit("Pikeman", "Pikeman", 15, 3, 30, "Close combat", null, null, 0, 0),
                new Unit("Archer", "Archer", 10, 2, 20, "Ranged combat", null, null, 0, 0)
        );
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(realPrototypes, MAX_POINTS);

        Map<String, Long> countByType = army.getUnits().stream()
                .collect(Collectors.groupingBy(Unit::getUnitType, Collectors.counting()));

        // 11 Knight (550) + 11 Swordsman (440) + 11 Pikeman (330) + 9 Archer (180) = 1500
        assertEquals(11, countByType.getOrDefault("Knight", 0L), "Knight");
        assertEquals(11, countByType.getOrDefault("Swordsman", 0L), "Swordsman");
        assertEquals(11, countByType.getOrDefault("Pikeman", 0L), "Pikeman");
        assertEquals(9, countByType.getOrDefault("Archer", 0L), "Archer");
        assertEquals(MAX_POINTS, army.getUnits().stream().mapToInt(Unit::getCost).sum());
    }

    @Test
    void generate_shouldRespectSmallBudget() {
        // Бюджет меньше стоимости самого дешёвого юнита — армия пуста
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(standardPrototypes(), 19);
        assertTrue(army.getUnits().isEmpty(), "При бюджете 19 юнитов быть не должно");
        assertEquals(0, army.getPoints());
    }

    @Test
    void generate_shouldStopAtTypeLimitEvenIfBudgetRemains() {
        // Один тип: максимум 11 юнитов, даже если очков хватает на больше
        List<Unit> oneType = List.of(
                new Unit("Knight", "Knight", 30, 5, 50, "Close combat", null, null, 0, 0));
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(oneType, 10000);

        assertEquals(11, army.getUnits().size(), "Лимит 11 юнитов типа должен соблюдаться");
        assertEquals(550, army.getPoints());
    }

    @Test
    void generate_shouldPlaceUnitsInLeftColumnsWithoutOverlap() {
        // Армия компьютера должна стоять в левых 3 столбцах (x = 0..2),
        // юниты не должны накладываться друг на друга и укладываться в поле.
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(standardPrototypes(), MAX_POINTS);

        Set<String> cells = new HashSet<>();
        for (Unit u : army.getUnits()) {
            int x = u.getxCoordinate();
            int y = u.getyCoordinate();
            assertTrue(x >= 0 && x < 3, "x юнита должен быть в 0..2, получено " + x);
            assertTrue(y >= 0 && y < 21, "y юнита должен быть в 0..20, получено " + y);
            String cell = x + "," + y;
            assertTrue(cells.add(cell), "Два юнита на одной клетке: " + cell);
        }
    }
}
