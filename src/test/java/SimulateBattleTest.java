import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import programs.SimulateBattleImpl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SimulateBattleTest {

    /** Тестовая программа: атакует первого живого врага, нанося baseAttack урона. */
    static class TestProgram extends Program {
        static final List<String> actionLog = new ArrayList<>();

        TestProgram(Unit unit, Army allyArmy, Army enemyArmy, GameSpeedUtil simSpeed) {
            super(unit, allyArmy, enemyArmy, simSpeed);
        }

        @Override
        public Unit attack() {
            Unit target = null;
            for (Unit e : enemyArmy.getUnits()) {
                if (e.isAlive()) {
                    target = e;
                    break;
                }
            }
            if (target == null) {
                return null;
            }
            actionLog.add(unit.getName() + ">" + target.getName());
            target.setHealth(target.getHealth() - unit.getBaseAttack());
            if (target.getHealth() <= 0) {
                target.setAlive(false);
            }
            return target;
        }
    }

    /** Фейковый лог для проверки, что printBattleLog вызывается после каждой атаки. */
    static class RecordingLog implements PrintBattleLog {
        final List<String> log = new ArrayList<>();

        @Override
        public void printBattleLog(Unit attackingUnit, Unit target) {
            log.add(attackingUnit.getName() + "->" + (target == null ? "null" : target.getName()));
        }
    }

    private Unit unit(String name, int attack, int health) {
        return new Unit(name, "Knight", health, attack, 50, "Close combat", null, null, 0, 0);
    }

    private void attachPrograms(Army ally, Army enemy) {
        for (Unit u : ally.getUnits()) {
            u.setProgram(new TestProgram(u, ally, enemy, new GameSpeedUtil(0)));
        }
    }

    private void injectLog(SimulateBattleImpl sim, PrintBattleLog log) throws Exception {
        Field f = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        f.setAccessible(true);
        f.set(sim, log);
    }

    @BeforeEach
    void resetActionLog() {
        TestProgram.actionLog.clear();
    }

    @Test
    void battleEndsWhenOneArmyIsWipedOut() throws Exception {
        Unit p1 = unit("P1", 100, 1000);
        Unit c1 = unit("C1", 1, 10);
        Unit c2 = unit("C2", 1, 10);
        Army player = new Army(List.of(p1));
        Army computer = new Army(List.of(c1, c2));
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        new SimulateBattleImpl().simulate(player, computer);

        assertFalse(c1.isAlive(), "C1 должен быть убит");
        assertFalse(c2.isAlive(), "C2 должен быть убит");
        assertTrue(p1.isAlive(), "P1 должен выжить");
    }

    @Test
    void strongestUnitsActFirst() throws Exception {
        Unit pStrong = unit("P_strong", 10, 1000);
        Unit pWeak = unit("P_weak", 1, 1000);
        Unit c1 = unit("C1", 5, 1000);
        Unit c2 = unit("C2", 4, 1000);
        Army player = new Army(List.of(pWeak, pStrong)); // намеренно не по убыванию атаки
        Army computer = new Army(List.of(c2, c1));       // намеренно не по убыванию атаки
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        new SimulateBattleImpl().simulate(player, computer);

        // В первом раунде ходят: P_strong, C1, P_weak, C2 (по убыванию атаки в каждой армии),
        // несмотря на исходный порядок в списках армий.
        // TestProgram бьёт по первому живому врагу в списке: игрок -> C2, компьютер -> P_weak.
        assertEquals("P_strong>C2", TestProgram.actionLog.get(0), "Самый сильный игрок ходит первым");
        assertEquals("C1>P_weak", TestProgram.actionLog.get(1), "Самый сильный компьютер — вторым");
        assertEquals("P_weak>C2", TestProgram.actionLog.get(2));
        assertEquals("C2>P_weak", TestProgram.actionLog.get(3));
    }

    @Test
    void unitKilledBeforeItsTurnIsSkipped() throws Exception {
        Unit p1 = unit("P1", 100, 10000);
        Unit p2 = unit("P2", 1, 10000);
        Unit c1 = unit("C1", 50, 10);   // будет убит P1 до своего хода
        Unit c2 = unit("C2", 1, 10000);
        Army player = new Army(List.of(p1, p2));
        Army computer = new Army(List.of(c1, c2));
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        new SimulateBattleImpl().simulate(player, computer);

        // C1 погиб от P1 до своего хода — он не должен атаковать
        for (String action : TestProgram.actionLog) {
            assertFalse(action.startsWith("C1>"), "Убитый до хода C1 не должен атаковать");
        }
    }

    @Test
    void survivingArmyFinishesRoundWhenEnemyIsWipedOut() throws Exception {
        Unit p1 = unit("P1", 100, 10000);
        Unit p2 = unit("P2", 1, 10000);
        Unit c1 = unit("C1", 1, 10);
        Army player = new Army(List.of(p1, p2));
        Army computer = new Army(List.of(c1));
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        SimulateBattleImpl sim = new SimulateBattleImpl();
        RecordingLog log = new RecordingLog();
        injectLog(sim, log);
        sim.simulate(player, computer);

        // P1 убивает C1, затем P2 всё равно доходит до своего хода (цели нет -> null)
        assertEquals(1, TestProgram.actionLog.size());
        assertEquals("P1>C1", TestProgram.actionLog.get(0));
        assertEquals(2, log.log.size(), "P2 должен дойти до своего хода");
        assertEquals("P1->C1", log.log.get(0));
        assertEquals("P2->null", log.log.get(1), "У P2 не осталось целей — лог с null");
    }

    @Test
    void battleLogIsCalledAfterEveryAttack() throws Exception {
        Unit p1 = unit("P1", 10, 100);
        Unit c1 = unit("C1", 8, 100);
        Army player = new Army(List.of(p1));
        Army computer = new Army(List.of(c1));
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        SimulateBattleImpl sim = new SimulateBattleImpl();
        RecordingLog log = new RecordingLog();
        injectLog(sim, log);
        sim.simulate(player, computer);

        assertEquals(TestProgram.actionLog.size(), log.log.size(),
                "Лог должен вызываться после каждой атаки");
        for (int i = 0; i < log.log.size(); i++) {
            String action = TestProgram.actionLog.get(i);
            String expected = action.replace(">", "->");
            assertEquals(expected, log.log.get(i), "Запись лога не совпадает с атакой #" + i);
        }
    }

    @Test
    void turnsAlternatePlayerThenComputer() throws Exception {
        Unit p1 = unit("P1", 10, 100);
        Unit p2 = unit("P2", 5, 100);
        Unit c1 = unit("C1", 8, 100);
        Unit c2 = unit("C2", 3, 100);
        Army player = new Army(List.of(p1, p2));
        Army computer = new Army(List.of(c1, c2));
        attachPrograms(player, computer);
        attachPrograms(computer, player);

        new SimulateBattleImpl().simulate(player, computer);

        // Первые 8 ходов (2 раунда): P1, C1, P2, C2, P1, C1, P2, C2
        String[] expected = {
                "P1>C1", "C1>P1", "P2>C1", "C2>P1",
                "P1>C1", "C1>P1", "P2>C1", "C2>P1"
        };
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], TestProgram.actionLog.get(i), "Ход #" + (i + 1));
        }
    }
}
