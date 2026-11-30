import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Вариант 7, часть 1. МПА для языка L7 = { w in {a,b,c}* : n_a(w) = n_b(w) + 1 }.
 *
 * МПА задан семёркой P = (Q, Sigma, Gamma, delta, q0, Z, F).
 * Критерий принятия: по финальному состоянию (вход прочитан целиком, состояние из F).
 */
public final class Variant7 {
    static final String[] STATES = {"q0", "q1"};
    static final char[] INPUT_ALPHABET = {'a', 'b', 'c'};
    static final char[] STACK_ALPHABET = {'Z', 'A', 'a', 'b'};
    static final int START_STATE = 0;
    static final char START_STACK_SYMBOL = 'Z';
    static final boolean[] FINAL_STATES = {false, true};

    /** Символ, обозначающий пустую строку (lambda) в чтении и в записи в магазин. */
    static final char LAMBDA = 0;

    /** Одна строка таблицы переходов: (from, read, pop) -> (to, push). */
    record Transition(int from, char read, char pop, int to, String push) {
    }

    /**
     * Таблица переходов delta. Строка push записывается вершиной влево, как в JFLAP:
     * первый символ строки становится вершиной магазина.
     * Магазинные символы: Z - дно, A - ровно одно лишнее a (разность n_a - n_b = 1),
     * a - лишние a сверх первого, b - лишние b.
     */
    static final Transition[] DELTA = {
        new Transition(0, 'a', 'Z', 0, "AZ"),
        new Transition(0, 'a', 'A', 0, "aA"),
        new Transition(0, 'a', 'a', 0, "aa"),
        new Transition(0, 'a', 'b', 0, ""),
        new Transition(0, 'b', 'Z', 0, "bZ"),
        new Transition(0, 'b', 'A', 0, ""),
        new Transition(0, 'b', 'a', 0, ""),
        new Transition(0, 'b', 'b', 0, "bb"),
        new Transition(0, 'c', 'Z', 0, "Z"),
        new Transition(0, 'c', 'A', 0, "A"),
        new Transition(0, 'c', 'a', 0, "a"),
        new Transition(0, 'c', 'b', 0, "b"),
        new Transition(0, LAMBDA, 'A', 1, "A"),
    };

    /** Конфигурация МПА: состояние, позиция во входе, магазин (вершина - первый символ). */
    record Config(int state, int pos, String stack) {
    }

    /** Результат поиска: найдена ли принимающая конфигурация и путь до неё. */
    record Result(boolean accepted, List<Config> path, int explored) {
    }

    static boolean inInputAlphabet(char symbol) {
        for (char known : INPUT_ALPHABET) {
            if (known == symbol) return true;
        }
        return false;
    }

    static boolean isAccepting(Config config, int inputLength) {
        return config.pos() == inputLength && FINAL_STATES[config.state()];
    }

    /** Все конфигурации, достижимые из данной за один переход. */
    static List<Config> successors(Config config, char[] input) {
        List<Config> next = new ArrayList<>();
        if (config.stack().isEmpty()) return next;
        char top = config.stack().charAt(0);
        String rest = config.stack().substring(1);
        for (Transition t : DELTA) {
            if (t.from() != config.state() || t.pop() != top) continue;
            if (t.read() == LAMBDA) {
                next.add(new Config(t.to(), config.pos(), t.push() + rest));
            } else if (config.pos() < input.length && input[config.pos()] == t.read()) {
                next.add(new Config(t.to(), config.pos() + 1, t.push() + rest));
            }
        }
        return next;
    }

    /** Поиск в ширину по конфигурациям недетерминированного МПА. */
    static Result run(char[] input) {
        Config start = new Config(START_STATE, 0, String.valueOf(START_STACK_SYMBOL));
        Map<Config, Config> parent = new HashMap<>();
        Set<Config> seen = new HashSet<>();
        Deque<Config> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            Config current = queue.poll();
            if (isAccepting(current, input.length)) {
                List<Config> path = new ArrayList<>();
                for (Config c = current; c != null; c = parent.get(c)) path.add(0, c);
                return new Result(true, path, seen.size());
            }
            for (Config next : successors(current, input)) {
                if (seen.add(next)) {
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }
        return new Result(false, List.of(), seen.size());
    }

    static String describe(Config config, char[] input) {
        StringBuilder unread = new StringBuilder();
        for (int i = config.pos(); i < input.length; i++) unread.append(input[i]);
        return "(" + STATES[config.state()] + ", " + (unread.length() == 0 ? "λ" : unread)
            + ", " + (config.stack().isEmpty() ? "λ" : config.stack()) + ")";
    }

    static void printDefinition() {
        System.out.println("Variant 7 | PDA | L7 = { w : n_a(w) = n_b(w) + 1 } | alphabet {a, b, c}");
        System.out.println("Acceptance criterion: final state (F = {q1}), stack bottom Z.");
        System.out.println("Table delta: state, read, pop -> state, push (top first, λ = empty)");
        for (Transition t : DELTA) {
            System.out.println(STATES[t.from()] + ", " + (t.read() == LAMBDA ? "λ" : String.valueOf(t.read()))
                + ", " + t.pop() + " -> " + STATES[t.to()] + ", " + (t.push().isEmpty() ? "λ" : t.push()));
        }
        System.out.println("One input per line. Empty line = λ. EOF = exit.");
        System.out.println();
    }

    public static void main(String[] args) throws IOException {
        printDefinition();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while ((line = reader.readLine()) != null) {
            char[] input = line.toCharArray();
            boolean valid = true;
            for (char symbol : input) {
                if (!inInputAlphabet(symbol)) valid = false;
            }
            System.out.println("Input: " + (input.length == 0 ? "λ" : line));
            if (!valid) {
                System.out.println("Invalid symbol: alphabet is {a, b, c}.");
                System.out.println("Reject");
                System.out.println();
                continue;
            }
            Result result = run(input);
            if (result.accepted()) {
                System.out.println("Step\tConfiguration (state, unread input, stack)");
                for (int step = 0; step < result.path().size(); step++) {
                    System.out.println(step + "\t" + describe(result.path().get(step), input));
                }
            } else {
                System.out.println("No accepting configuration among " + result.explored() + " reachable.");
            }
            System.out.println(result.accepted() ? "Accept" : "Reject");
            System.out.println();
        }
    }
}
