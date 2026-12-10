package interpreter.controller;

import interpreter.model.PrgState;
import interpreter.model.adt.MyStack;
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
    void ex11RunsConcurrentlyAndProducesExpectedStateAndOutput() throws Exception {
        PrgState main = PrgState.of(Examples.EX11);
        var repo = new Repository(main, dir.resolve("log11.txt").toString());
        new Controller(repo, false).allStep();

        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));
        assertEquals(Map.of(1, new IntValue(30)), main.getHeap().getContent());

        // Ordinea print-urilor între thread-uri poate varia, verificăm mulțimea de 4 valori
        var out = main.getOut().toList();
        assertEquals(4, out.size());
        assertTrue(out.containsAll(List.of(new IntValue(10), new IntValue(32), new IntValue(30))));
    }

    @Test
    void garbageCollectorKeepsLocationReachableOnlyFromChildSymTable() throws Exception {
        // Părintele alocă o variabilă pe care o va suprascrie, iar copilul păstrează vechea referință
        IStmt program = new CompStmt(new VarDeclStmt("a", new RefType(new IntType())),
                new CompStmt(new NewStmt("a", new ValueExp(new IntValue(99))),
                        new CompStmt(new ForkStmt(new NopStmt()),
                                new NewStmt("a", new ValueExp(new IntValue(50))))));

        PrgState main = PrgState.of(program);
        var repo = new Repository(main, dir.resolve("gc.txt").toString());
        var controller = new Controller(repo, false);

        // Executăm până după fork și suprascrierea din părinte, înainte ca copilul să termine
        PrgState child = new PrgState(
                new MyStack<>(),
                main.getSymTable().copy(),
                main.getOut(),
                main.getFileTable(),
                main.getHeap(),
                new NopStmt()
        );
        new VarDeclStmt("a", new RefType(new IntType())).execute(child);
        new NewStmt("a", new ValueExp(new IntValue(99))).execute(child);
        // Adresa 1 este doar în child, adresa 2 doar în main
        new NewStmt("a", new ValueExp(new IntValue(50))).execute(main);

        repo.setPrgList(List.of(main, child));
        controller.allStep();

        assertEquals(Map.of(
                1, new IntValue(99),
                2, new IntValue(50)
        ), main.getHeap().getContent());
    }
}