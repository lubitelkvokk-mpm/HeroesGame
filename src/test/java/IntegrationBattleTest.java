import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.computer.ComputerArcherProgram;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserArcherProgram;
import com.battle.heroes.army.programs.user.UserKnightProgram;
import com.battle.heroes.army.programs.user.UserSwordsmanProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Интеграционный тест: полный бой с реальными программами юнитов из библиотеки игры.
 * Проверяет совместимость наших четырёх реализаций с программами Computer* и User*.
 */
public class IntegrationBattleTest {

    private final GameSpeedUtil speed = new GameSpeedUtil(0);
    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
    private final UnitTargetPathFinderImpl pathFinder = new UnitTargetPathFinderImpl();
    private final List<String> logLines = new ArrayList<>();

    private Unit unit(String name, String type, int health, int attack, int cost, String attackType, int x, int y) {
        return new Unit(name, type, health, attack, cost, attackType, null, null, x, y);
    }

    @Test
    void fullBattleWithRealPrograms_completesAndOneArmyWins() throws Exception {
        // Армия компьютера (x = 0..2): 2 всадника + 1 лучник
        List<Unit> computerUnits = new ArrayList<>();
        computerUnits.add(unit("CK1", "Knight", 30, 5, 50, "Close combat", 0, 5));
        computerUnits.add(unit("CA1", "Archer", 10, 2, 20, "Range combat", 0, 6));
        computerUnits.add(unit("CK2", "Knight", 30, 5, 50, "Close combat", 0, 7));

        // Армия игрока (x = 24..26): 2 всадника + 1 мечник
        List<Unit> playerUnits = new ArrayList<>();
        playerUnits.add(unit("PK1", "Knight", 30, 5, 50, "Close combat", 24, 5));
        playerUnits.add(unit("PS1", "Swordsman", 20, 3, 40, "Close combat", 24, 6));
        playerUnits.add(unit("PK2", "Knight", 30, 5, 50, "Close combat", 24, 7));

        Army computer = new Army(computerUnits);
        Army player = new Army(playerUnits);

        for (Unit u : computerUnits) {
            if (u.getUnitType().equals("Knight")) {
                u.setProgram(new ComputerKnightProgram(u, computer, player, speed, finder, pathFinder));
            } else {
                u.setProgram(new ComputerArcherProgram(u, computer, player, speed));
            }
        }
        for (Unit u : playerUnits) {
            if (u.getUnitType().equals("Knight")) {
                u.setProgram(new UserKnightProgram(u, player, computer, speed, finder, pathFinder));
            } else if (u.getUnitType().equals("Swordsman")) {
                u.setProgram(new UserSwordsmanProgram(u, player, computer, speed, finder, pathFinder));
            } else {
                u.setProgram(new UserArcherProgram(u, player, computer, speed));
            }
        }

        SimulateBattleImpl sim = new SimulateBattleImpl();
        injectLog(sim, (attacker, target) ->
                logLines.add(attacker.getName() + " -> " + (target == null ? "null" : target.getName())));
        sim.simulate(player, computer);

        boolean playerAlive = playerUnits.stream().anyMatch(Unit::isAlive);
        boolean computerAlive = computerUnits.stream().anyMatch(Unit::isAlive);
        assertTrue(playerAlive ^ computerAlive,
                "Бой должен завершиться полным уничтожением одной из армий");
        assertFalse(logLines.isEmpty(), "Лог боя должен быть заполнен");
    }

    @Test
    void generatedPresetBattle_completes() throws Exception {
        // Армия компьютера — из generate(), армия игрока — вручную.
        List<Unit> prototypes = List.of(
                unit("Archer", "Archer", 10, 2, 20, "Range combat", 0, 0),
                unit("Swordsman", "Swordsman", 20, 3, 40, "Close combat", 0, 0),
                unit("Pikeman", "Pikeman", 15, 4, 30, "Close combat", 0, 0),
                unit("Knight", "Knight", 30, 5, 50, "Close combat", 0, 0)
        );
        programs.GeneratePresetImpl generator = new programs.GeneratePresetImpl();
        Army computer = generator.generate(prototypes, 1500);

        List<Unit> playerUnits = new ArrayList<>();
        playerUnits.add(unit("PK1", "Knight", 30, 5, 50, "Close combat", 24, 5));
        playerUnits.add(unit("PA1", "Archer", 10, 2, 20, "Range combat", 24, 6));
        playerUnits.add(unit("PK2", "Knight", 30, 5, 50, "Close combat", 24, 7));
        playerUnits.add(unit("PS1", "Swordsman", 20, 3, 40, "Close combat", 25, 5));
        playerUnits.add(unit("PP1", "Pikeman", 15, 4, 30, "Close combat", 25, 6));
        Army player = new Army(playerUnits);

        for (Unit u : computer.getUnits()) {
            switch (u.getUnitType()) {
                case "Knight" -> u.setProgram(new ComputerKnightProgram(u, computer, player, speed, finder, pathFinder));
                case "Archer" -> u.setProgram(new ComputerArcherProgram(u, computer, player, speed));
                case "Pikeman" -> u.setProgram(new com.battle.heroes.army.programs.computer.ComputerPikemanProgram(u, computer, player, speed, finder, pathFinder));
                case "Swordsman" -> u.setProgram(new com.battle.heroes.army.programs.computer.ComputerSwordsmanProgram(u, computer, player, speed, finder, pathFinder));
                default -> fail("Неизвестный тип юнита: " + u.getUnitType());
            }
        }
        for (Unit u : playerUnits) {
            switch (u.getUnitType()) {
                case "Knight" -> u.setProgram(new UserKnightProgram(u, player, computer, speed, finder, pathFinder));
                case "Archer" -> u.setProgram(new UserArcherProgram(u, player, computer, speed));
                case "Swordsman" -> u.setProgram(new UserSwordsmanProgram(u, player, computer, speed, finder, pathFinder));
                case "Pikeman" -> u.setProgram(new com.battle.heroes.army.programs.user.UserPikemanProgram(u, player, computer, speed, finder, pathFinder));
                default -> fail("Неизвестный тип юнита: " + u.getUnitType());
            }
        }

        SimulateBattleImpl sim = new SimulateBattleImpl();
        injectLog(sim, (attacker, target) ->
                logLines.add(attacker.getName() + " -> " + (target == null ? "null" : target.getName())));
        long start = System.currentTimeMillis();
        sim.simulate(player, computer);
        long elapsed = System.currentTimeMillis() - start;

        boolean playerAlive = playerUnits.stream().anyMatch(Unit::isAlive);
        boolean computerAlive = computer.getUnits().stream().anyMatch(Unit::isAlive);
        assertTrue(playerAlive ^ computerAlive,
                "Бой должен завершиться полным уничтожением одной из армий");
        assertFalse(logLines.isEmpty(), "Лог боя должен быть заполнен");
        System.out.println("Integration battle finished in " + elapsed + " ms, log lines: " + logLines.size());
    }

    private void injectLog(SimulateBattleImpl sim, PrintBattleLog log) throws Exception {
        Field f = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        f.setAccessible(true);
        f.set(sim, log);
    }
}
