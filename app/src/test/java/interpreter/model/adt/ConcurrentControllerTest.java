package interpreter.model.adt;

import interpreter.controller.Controller;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentControllerTest {

    @TempDir
    Path dir;

    @Test
    void removeCompletedPrgKeepsOnlyRunningStates() throws Exception {
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();
        PrgState running = PrgState.of(new NopStmt());

        var repo = new Repository(running, dir.resolve("log.txt").toString());
        var controller = new Controller(repo, false);

        List<PrgState> filtered = controller.removeCompletedPrg(List.of(completed, running));
        assertEquals(1, filtered.size());
        assertSame(running, filtered.getFirst());
    }

    @Test
    void ex12RunsConcurrentlyAndProducesExpectedStateAndOutput() throws Exception {
        PrgState main = PrgState.of(Examples.EX12);
        var repo = new Repository(main, dir.resolve("log12.txt").toString());
        new Controller(repo, false).allStep();

        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));
        assertEquals(Map.of(1, new IntValue(30)), main.getHeap().getContent());

        var out = main.getOut().toList();
        assertEquals(4, out.size());
        assertTrue(out.containsAll(List.of(new IntValue(10), new IntValue(32), new IntValue(30))));
    }

    @Test
    void garbageCollectorKeepsLocationReachableOnlyFromChildSymTable() throws Exception {
        PrgState main = PrgState.of(new NopStmt());
        new VarDeclStmt("a", new RefType(new IntType())).execute(main);
        new NewStmt("a", new ValueExp(new IntValue(99))).execute(main);

        // Copilul primește o copie a SymTable-ului (a -> (1, int))
        PrgState child = new ForkStmt(new NopStmt()).execute(main).orElseThrow();

        // Părintele suprascrie 'a' cu adresa 2; adresa 1 rămâne accesibilă doar din copil
        new NewStmt("a", new ValueExp(new IntValue(50))).execute(main);

        var repo = new Repository(main, dir.resolve("gc.txt").toString());
        repo.setPrgList(List.of(main, child));
        new Controller(repo, false).allStep();

        assertEquals(Map.of(
                1, new IntValue(99),
                2, new IntValue(50)
        ), main.getHeap().getContent());
    }
}