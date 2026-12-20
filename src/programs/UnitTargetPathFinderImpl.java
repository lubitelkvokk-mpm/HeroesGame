package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    // 8 направлений: движение по диагонали разрешено
    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();

        // Шаг 1: собираем множество препятствий — живые юниты, кроме атакующего и цели.
        // Сложность: O(U), где U — число юнитов на поле.
        Set<Long> obstacles = new HashSet<>();
        for (Unit unit : existingUnitList) {
            if (unit != attackUnit && unit != targetUnit && unit.isAlive()) {
                obstacles.add(cell(unit.getxCoordinate(), unit.getyCoordinate()));
            }
        }

        // Шаг 2: BFS от клетки атакующего. Все рёбра имеют вес 1, поэтому BFS даёт
        // кратчайший путь. Каждая клетка обрабатывается не более одного раза.
        // Сложность: O(WIDTH * HEIGHT).
        int[][] dist = new int[WIDTH][HEIGHT];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }
        int[][] prevX = new int[WIDTH][HEIGHT];
        int[][] prevY = new int[WIDTH][HEIGHT];
        for (int[] row : prevX) {
            Arrays.fill(row, -1);
        }

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[startX][startY] = 0;
        queue.add(new int[]{startX, startY});

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int cx = cur[0];
            int cy = cur[1];
            if (cx == targetX && cy == targetY) {
                break;
            }
            for (int[] d : DIRECTIONS) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) {
                    continue;
                }
                if (dist[nx][ny] != -1) {
                    continue;
                }
                boolean isTarget = (nx == targetX && ny == targetY);
                if (!isTarget && obstacles.contains(cell(nx, ny))) {
                    continue;
                }
                dist[nx][ny] = dist[cx][cy] + 1;
                prevX[nx][ny] = cx;
                prevY[nx][ny] = cy;
                queue.add(new int[]{nx, ny});
            }
        }

        // Если цель недостижима — возвращаем пустой список.
        if (dist[targetX][targetY] == -1) {
            return new ArrayList<>();
        }

        // Шаг 3: восстанавливаем путь от цели к старту по prev-ссылкам и разворачиваем.
        // Сложность: O(WIDTH * HEIGHT) — длина пути не превышает числа клеток.
        List<Edge> path = new ArrayList<>(dist[targetX][targetY] + 1);
        int cx = targetX;
        int cy = targetY;
        while (!(cx == startX && cy == startY)) {
            path.add(new Edge(cx, cy));
            int px = prevX[cx][cy];
            int py = prevY[cx][cy];
            cx = px;
            cy = py;
        }
        path.add(new Edge(startX, startY));
        Collections.reverse(path);
        return path;
    }

    private static long cell(int x, int y) {
        return x * (long) HEIGHT + y;
    }
}
