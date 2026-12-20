package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> result = new ArrayList<>();
        if (unitsByRow == null || unitsByRow.isEmpty()) {
            return result;
        }

        // Шаг 1: для каждого ряда заранее собираем множество y-координат живых юнитов.
        // Это превращает проверку «закрыт ли юнит» в O(1) вместо перебора ряда.
        // Сложность шага: O(M), где M — общее число юнитов во всех рядах.
        List<Set<Integer>> aliveYByRow = new ArrayList<>(unitsByRow.size());
        for (List<Unit> row : unitsByRow) {
            Set<Integer> ys = new HashSet<>();
            for (Unit unit : row) {
                if (unit.isAlive()) {
                    ys.add(unit.getyCoordinate());
                }
            }
            aliveYByRow.add(ys);
        }

        // Шаг 2: проходим по всем рядам и юнитам.
        // unitsByRow[i] — юниты противника в i-м столбце (для правой армии x = 24 + i,
        // для левой x = i). Юнит закрыт, если со стороны атакующего в соседнем столбце
        // на той же y стоит живой юнит его же армии:
        //   isLeftArmyTarget = true  -> цели левая армия (x = 0..2), атакующий справа,
        //                               закрывает столбец с БОЛЬШИМ индексом (i + 1);
        //   isLeftArmyTarget = false -> цели правая армия (x = 24..26), атакующий слева,
        //                               закрывает столбец с МЕНЬШИМ индексом (i - 1).
        // Сложность шага: O(M) — каждый юнит проверяется один раз, проверка O(1).
        int side = isLeftArmyTarget ? 1 : -1;
        int rows = unitsByRow.size();
        for (int i = 0; i < rows; i++) {
            int blockingRow = i + side;
            Set<Integer> blockingYs = (blockingRow >= 0 && blockingRow < rows)
                    ? aliveYByRow.get(blockingRow)
                    : null;
            for (Unit unit : unitsByRow.get(i)) {
                if (!unit.isAlive()) {
                    continue;
                }
                if (blockingYs == null || !blockingYs.contains(unit.getyCoordinate())) {
                    result.add(unit);
                }
            }
        }
        return result;
    }
}
