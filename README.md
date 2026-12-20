# Heroes — итоговый проект «Алгоритмы и структуры данных»

Реализованы 4 алгоритма боевой системы пошаговой стратегии (интерфейсы библиотеки `heroes_task_lib`):

| Метод | Класс | Алгоритм | Сложность |
|---|---|---|---|
| `generate` — генерация армии компьютера | `src/programs/GeneratePresetImpl.java` | сортировка типов по attack/cost + жадный выбор (лимит 11 юнитов типа, бюджет maxPoints) | O(T·log T + M) |
| `getSuitableUnits` — отбор целей для атаки | `src/programs/SuitableForAttackUnitsFinderImpl.java` | юнит допустим, если не закрыт союзником в соседнем столбце со стороны атакующего; проверка через множества y-координат рядов | O(M) |
| `getTargetPath` — кратчайший путь на поле | `src/programs/UnitTargetPathFinderImpl.java` | BFS по сетке 27×21 с 8 направлениями (диагонали разрешены), все живые юниты кроме атакующего и цели — препятствия; нет пути → пустой список | O(W·H + U) |
| `simulate` — симуляция боя | `src/programs/SimulateBattleImpl.java` | раунды: сортировка живых юнитов по убыванию атаки, чередование ходов армий, погибшие исключаются, бой до уничтожения одной армии; атака — через `unit.getProgram().attack()` + `printBattleLog` | O(K·N²), на раунд O(N²) |

Обозначения: T — число типов юнитов, M — число юнитов в армии, N — юниты обеих армий, W×H — поле (27×21), U — юниты в `existingUnitList`, K — число раундов.

Расчёт и доказательство сложности по этапам каждого алгоритма — в [COMPLEXITY.md](COMPLEXITY.md).

## Структура

- `src/programs/` — реализации четырёх интерфейсов;
- `src/test/java/` — юнит- и интеграционные тесты;
- `libs/heroes_task_lib-1.0-SNAPSHOT.jar` — библиотека игры;
- `heroes/` — сама игра; `heroes/jars/obf.jar` — собранный jar с реализациями (игровой загрузчик подхватывает его вместо obf.jar);
- `heroes/origininal_obf/obf.jar` — исходный obf.jar из архива.

## Сборка и запуск

Требуется Java 17+ и Gradle (или использовать wrapper).

```bash
./gradlew test      # тесты
./gradlew obfJar    # сборка build/libs/obf.jar
cp build/libs/obf.jar heroes/jars/obf.jar
java -jar "heroes/Heroes Battle-1.0.0.jar"
```

Внешние библиотеки не используются — только JUnit 5 для тестов (подтягивается Gradle'ом из Maven Central).
