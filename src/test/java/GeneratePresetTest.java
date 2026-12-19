import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;
import programs.GeneratePresetImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class GeneratePresetTest {

    @Test
    void generate_shouldRespectBudgetAndUnitLimits() {
        // 1. Подготовка: создаём список юнитов-прототипов
        List<Unit> prototypes = List.of(
                new Unit("Archer", "Archer", 100, 20, 100, "Ranged", null, null, 0, 0),
                new Unit("Knight", "Knight", 200, 30, 150, "Melee", null, null, 0, 0)
        );
        int maxPoints = 1500;

        // 2. Действие: вызываем тестируемый метод
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army army = generator.generate(prototypes, maxPoints);

        // 3. Проверки (утверждения)
        assertNotNull(army, "Армия не должна быть null");
        assertFalse(army.getUnits().isEmpty(), "Армия не должна быть пустой");

        // Бюджет не превышен
        int totalCost = army.getUnits().stream().mapToInt(Unit::getCost).sum();
        assertTrue(totalCost <= maxPoints, "Суммарная стоимость превышает maxPoints");

        // Лимит в 11 юнитов на тип соблюдён
        long archerCount = army.getUnits().stream()
                .filter(u -> u.getUnitType().equals("Archer")).count();
        assertTrue(archerCount <= 11, "Превышен лимит для Archer");

    }
}
