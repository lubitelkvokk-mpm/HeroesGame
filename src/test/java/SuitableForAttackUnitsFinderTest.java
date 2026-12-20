import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;
import programs.SuitableForAttackUnitsFinderImpl;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SuitableForAttackUnitsFinderTest {

    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

    private Unit unit(String name, int x, int y, boolean alive) {
        Unit u = new Unit(name, "Knight", 30, 5, 50, "Close combat", null, null, x, y);
        u.setAlive(alive);
        return u;
    }

    @Test
    void computerAttacker_frontRowAlwaysSuitable() {
        // isLeftArmyTarget = false: цели — правая армия игрока (x = 24..26),
        // unitsByRow[i] <-> x = 24 + i. Передний ряд (x = 24) всегда подходит.
        Unit front1 = unit("P1", 24, 0, true);
        Unit front2 = unit("P2", 24, 5, true);
        Unit mid1 = unit("P3", 25, 0, true);   // закрыт front1 (та же y = 0)
        Unit mid2 = unit("P4", 25, 7, true);   // не закрыт — в x = 24 на y = 7 никого
        Unit back1 = unit("P5", 26, 7, true);  // закрыт mid2 (та же y = 7)
        Unit back2 = unit("P6", 26, 9, true);  // не закрыт

        List<List<Unit>> unitsByRow = List.of(
                List.of(front1, front2),
                List.of(mid1, mid2),
                List.of(back1, back2)
        );

        List<Unit> suitable = finder.getSuitableUnits(unitsByRow, false);

        assertSame(front1, suitable.get(0));
        assertSame(front2, suitable.get(1));
        assertSame(mid2, suitable.get(2));
        assertSame(back2, suitable.get(3));
        assertEquals(4, suitable.size());
        assertFalse(suitable.contains(mid1), "mid1 закрыт юнитом front1");
        assertFalse(suitable.contains(back1), "back1 закрыт юнитом mid2");
    }

    @Test
    void playerAttacker_frontRowAlwaysSuitable() {
        // isLeftArmyTarget = true: цели — левая армия компьютера (x = 0..2),
        // unitsByRow[i] <-> x = i. Передний ряд (x = 2, индекс 2) всегда подходит.
        Unit back1 = unit("C1", 0, 3, true);   // закрыт mid1 (x = 1, y = 3)
        Unit back2 = unit("C2", 0, 8, true);   // не закрыт
        Unit mid1 = unit("C3", 1, 3, true);    // закрыт front1 (x = 2, y = 3)
        Unit mid2 = unit("C4", 1, 10, true);   // не закрыт
        Unit front1 = unit("C5", 2, 3, true);  // передний ряд — всегда подходит
        Unit front2 = unit("C6", 2, 12, true); // передний ряд — всегда подходит

        List<List<Unit>> unitsByRow = List.of(
                List.of(back1, back2),
                List.of(mid1, mid2),
                List.of(front1, front2)
        );

        List<Unit> suitable = finder.getSuitableUnits(unitsByRow, true);

        assertEquals(4, suitable.size());
        assertTrue(suitable.contains(back2));
        assertTrue(suitable.contains(mid2));
        assertTrue(suitable.contains(front1));
        assertTrue(suitable.contains(front2));
        assertFalse(suitable.contains(back1), "back1 закрыт юнитом mid1");
        assertFalse(suitable.contains(mid1), "mid1 закрыт юнитом front1");
    }

    @Test
    void deadUnitsAreExcludedAndDoNotBlock() {
        // Мёртвый юнит не подходит в качестве цели и не закрывает юниты за собой.
        Unit front = unit("P1", 24, 0, false); // мёртв — не цель и не блокирует
        Unit mid = unit("P2", 25, 0, true);    // НЕ закрыт: front (x=24, y=0) мёртв
        Unit back = unit("P3", 26, 0, true);   // закрыт: mid (x=25, y=0) жив

        List<List<Unit>> unitsByRow = List.of(
                List.of(front),
                List.of(mid),
                List.of(back)
        );

        List<Unit> suitable = finder.getSuitableUnits(unitsByRow, false);

        assertEquals(1, suitable.size());
        assertSame(mid, suitable.get(0), "mid должен быть доступен: front мёртв");
        assertFalse(suitable.contains(back), "back закрыт живым mid");
    }

    @Test
    void emptyInput_returnsEmptyList() {
        assertTrue(finder.getSuitableUnits(List.of(), false).isEmpty());
        assertTrue(finder.getSuitableUnits(List.of(), true).isEmpty());
    }

    @Test
    void allUnitsDead_returnsEmptyList() {
        List<List<Unit>> unitsByRow = List.of(
                List.of(unit("P1", 24, 0, false)),
                List.of(unit("P2", 25, 0, false)),
                List.of(unit("P3", 26, 0, false))
        );
        assertTrue(finder.getSuitableUnits(unitsByRow, false).isEmpty());
    }

    @Test
    void singleRowOnly() {
        // Если в unitsByRow только один ряд — все живые юниты подходят
        Unit a = unit("P1", 24, 0, true);
        Unit b = unit("P2", 24, 1, true);
        List<Unit> suitable = finder.getSuitableUnits(List.of(new ArrayList<>(List.of(a, b))), false);
        assertEquals(2, suitable.size());
    }
}
