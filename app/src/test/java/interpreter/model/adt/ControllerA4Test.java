package interpreter.model.adt;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.stmt.IStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControllerA4Test {

    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws MyException {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        return state;
    }

    @Test
    void ex6ProducesExpectedHeapSymTableAndOutAndLogsHeap() throws Exception {
        PrgState s = run(Examples.EX6);

        assertEquals(List.of(
                new RefValue(1, new IntType()),
                new RefValue(2, new RefType(new IntType()))
        ), s.getOut().toList());

        assertEquals(Map.of(
                1, new IntValue(20),
                2, new RefValue(1, new IntType())
        ), s.getHeap().getContent());

        String log = Files.readString(dir.resolve("log.txt"));
        assertTrue(log.contains("Heap:"));
    }

    @Test
    void ex7Prints20And25() throws MyException {
        PrgState s = run(Examples.EX7);
        assertEquals(List.of(new IntValue(20), new IntValue(25)), s.getOut().toList());
    }

    @Test
    void ex8UpdatesHeapAndPrints20And35() throws MyException {
        PrgState s = run(Examples.EX8);
        assertEquals(List.of(new IntValue(20), new IntValue(35)), s.getOut().toList());
        assertEquals(Map.of(1, new IntValue(30)), s.getHeap().getContent());
    }

    @Test
    void ex9Prints20WithSafeGarbageCollector() throws MyException {
        PrgState s = run(Examples.EX9);
        assertEquals(List.of(new IntValue(20)), s.getOut().toList());
    }

    @Test
    void ex10WhileLoopPrintsCountdown() throws MyException {
        PrgState s = run(Examples.EX10);
        assertEquals(List.of(
                new IntValue(4),
                new IntValue(3),
                new IntValue(2),
                new IntValue(1),
                new IntValue(0)
        ), s.getOut().toList());
    }
}