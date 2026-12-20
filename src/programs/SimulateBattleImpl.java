package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    // Поле называется именно так, потому что игра инжектит сюда PrintBattleLogImpl
    // через рефлексию: simulateBattle.getClass().getDeclaredField("printBattleLog").
    private PrintBattleLog printBattleLog;

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        int round = 0;
        while (true) {
            // Шаг 1: собираем живых юнитов обеих армий. O(N)
            List<Unit> playerTurnOrder = livingUnits(playerArmy);
            List<Unit> computerTurnOrder = livingUnits(computerArmy);

            // Симуляция завершается, когда у одной из армий не осталось живых юнитов.
            if (playerTurnOrder.isEmpty() || computerTurnOrder.isEmpty()) {
                break;
            }

            round++;
            System.out.println("--- Round " + round
                    + " | player: " + playerTurnOrder.size()
                    + ", computer: " + computerTurnOrder.size() + " ---");
            // Шаг 2: на каждом раунде юниты сортируются по убыванию атаки,
            // чтобы первыми ходили самые сильные. O(N log N)
            playerTurnOrder.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
            computerTurnOrder.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());

            // Шаг 3: ходы по очереди — игрок, компьютер, игрок, ...
            // Юнит, погибший до своего хода, исключается из очереди (пропускается).
            // Если армия выбыла раньше, оставшиеся юниты противника доходят до конца раунда.
            // Каждый живой юнит атакует ровно один раз за раунд: O(N) атак,
            // каждая атака — O(N) по условию, итого O(N^2) на раунд.
            int pi = 0;
            int ci = 0;
            while (pi < playerTurnOrder.size() || ci < computerTurnOrder.size()) {
                if (pi < playerTurnOrder.size()) {
                    Unit unit = playerTurnOrder.get(pi++);
                    if (unit.isAlive()) {
                        doAttack(unit);
                    }
                }
                if (ci < computerTurnOrder.size()) {
                    Unit unit = computerTurnOrder.get(ci++);
                    if (unit.isAlive()) {
                        doAttack(unit);
                    }
                }
            }
        }
        System.out.println("Battle is over!");
    }

    private void doAttack(Unit unit) throws InterruptedException {
        Unit target = unit.getProgram().attack();
        if (printBattleLog != null) {
            printBattleLog.printBattleLog(unit, target);
        }
    }

    private static List<Unit> livingUnits(Army army) {
        List<Unit> result = new ArrayList<>();
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) {
                result.add(unit);
            }
        }
        return result;
    }
}
