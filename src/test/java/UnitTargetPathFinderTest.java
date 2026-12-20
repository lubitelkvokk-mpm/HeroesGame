import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;
import programs.UnitTargetPathFinderImpl;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class UnitTargetPathFinderTest {

    private final UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();

    private Unit unit(String name, int x, int y, boolean alive) {
        Unit u = new Unit(name, "Knight", 30, 5, 50, "Close combat", null, null, x, y);
        u.setAlive(alive);
        return u;
    }

    @Test
    void straightPathWithoutObstacles() {
        Unit attacker = unit("A", 0, 0, true);
        Unit target = unit("T", 3, 0, true);
        List<Unit> existing = List.of(attacker, target);

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        assertEquals(4, path.size(), "Путь из 4 клеток: (0,0) (1,0) (2,0) (3,0)");
        assertEquals(0, path.get(0).getX());
        assertEquals(0, path.get(0).getY());
        assertEquals(3, path.get(3).getX());
        assertEquals(0, path.get(3).getY());
    }

    @Test
    void diagonalMovementIsAllowedAndShorter() {
        Unit attacker = unit("A", 0, 0, true);
        Unit target = unit("T", 3, 3, true);
        List<Unit> existing = List.of(attacker, target);

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        // По диагонали: (0,0) -> (1,1) -> (2,2) -> (3,3) = 4 клетки
        assertEquals(4, path.size(), "Диагональ короче обхода по осям");
    }

    @Test
    void pathDetoursAroundObstacle() {
        Unit attacker = unit("A", 0, 0, true);
        Unit target = unit("T", 2, 0, true);
        Unit wall = unit("W", 1, 0, true);
        List<Unit> existing = List.of(attacker, target, wall);

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        assertFalse(path.isEmpty(), "Путь должен быть найден в обход препятствия");
        // Путь не должен проходить через клетку препятствия
        for (Edge e : path) {
            assertFalse(e.getX() == 1 && e.getY() == 0, "Путь проходит через препятствие");
        }
        // Кратчайший обход: (0,0) -> (1,1) -> (2,0) = 3 клетки
        assertEquals(3, path.size());
    }

    @Test
    void unreachableTarget_returnsEmptyList() {
        // Цель полностью окружена живыми юнитами (все 8 соседей заняты)
        Unit attacker = unit("A", 0, 0, true);
        Unit target = unit("T", 10, 10, true);
        List<Unit> existing = new ArrayList<>();
        existing.add(attacker);
        existing.add(target);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                existing.add(unit("W" + dx + dy, 10 + dx, 10 + dy, true));
            }
        }

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        assertTrue(path.isEmpty(), "Окружённая цель недостижима — пустой список");
    }

    @Test
    void deadUnitsAreNotObstacles() {
        Unit attacker = unit("A", 0, 0, true);
        Unit target = unit("T", 2, 0, true);
        Unit deadWall = unit("W", 1, 0, false); // мёртв — не препятствие
        List<Unit> existing = List.of(attacker, target, deadWall);

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        assertEquals(3, path.size(), "Мёртвый юнит не блокирует путь");
    }

    @Test
    void pathContainsStartAndEndAndOnlyAdjacentSteps() {
        Unit attacker = unit("A", 2, 2, true);
        Unit target = unit("T", 20, 15, true);
        List<Unit> existing = List.of(attacker, target);

        List<Edge> path = finder.getTargetPath(attacker, target, existing);

        assertFalse(path.isEmpty());
        assertEquals(2, path.get(0).getX());
        assertEquals(2, path.get(0).getY(), "Путь начинается с клетки атакующего");
        assertEquals(20, path.get(path.size() - 1).getX());
        assertEquals(15, path.get(path.size() - 1).getY(), "Путь заканчивается клеткой цели");

        for (int i = 1; i < path.size(); i++) {
            int dx = Math.abs(path.get(i).getX() - path.get(i - 1).getX());
            int dy = Math.abs(path.get(i).getY() - path.get(i - 1).getY());
            assertTrue(dx <= 1 && dy <= 1, "Соседние точки пути должны быть в шаге (вкл. диагональ)");
        }
        // Кратчайшее расстояние с диагоналями: max(|dx|, |dy|) = max(18, 13) = 18 шагов = 19 клеток
        assertEquals(19, path.size());
    }

    @Test
    void attackerAndTargetSameCell() {
        Unit a = unit("A", 5, 5, true);
        Unit t = unit("T", 5, 5, true);
        List<Edge> path = finder.getTargetPath(a, t, List.of(a, t));
        // Атакующий уже на клетке цели — путь из одной клетки
        assertEquals(1, path.size());
        assertEquals(5, path.get(0).getX());
        assertEquals(5, path.get(0).getY());
    }
}
