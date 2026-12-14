package interpreter.model.adt;

import interpreter.controller.Controller;
import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOP;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.StringType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {

    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws Exception {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        return state;
    }

    @Test
    void ex1Prints2() throws Exception {
        PrgState s = run(Examples.EX1);
        assertEquals(List.of(new IntValue(2)), s.getOut().toList());
    }

    @Test
    void ex2Prints18() throws Exception {
        PrgState s = run(Examples.EX2);
        assertEquals(List.of(new IntValue(18)), s.getOut().toList());
    }

    @Test
    void ex3Prints2() throws Exception {
        PrgState s = run(Examples.EX3);
        assertEquals(List.of(new IntValue(2)), s.getOut().toList());
    }

    @Test
    void ex4ReadsNumbersFromFileAndClosesIt() throws Exception {
        Path testIn = dir.resolve("test.in");
        Files.writeString(testIn, "15\n50\n");

        IStmt program = new CompStmt(new VarDeclStmt("varf", new StringType()),
                new CompStmt(new AssignStmt("varf", new ValueExp(new StringValue(testIn.toString()))),
                        new CompStmt(new OpenRFileStmt(new VarExp("varf")),
                                new CompStmt(new VarDeclStmt("varc", new IntType()),
                                        new CompStmt(new ReadFileStmt(new VarExp("varf"), "varc"),
                                                new CompStmt(new PrintStmt(new VarExp("varc")),
                                                        new CompStmt(new ReadFileStmt(new VarExp("varf"), "varc"),
                                                                new CompStmt(new PrintStmt(new VarExp("varc")),
                                                                        new ClosedRFileStmt(new VarExp("varf"))))))))));

        PrgState s = run(program);
        assertEquals(List.of(new IntValue(15), new IntValue(50)), s.getOut().toList());
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void ex5Prints5() throws Exception {
        PrgState s = run(Examples.EX5);
        assertEquals(List.of(new IntValue(5)), s.getOut().toList());
    }

    @Test
    void divisionByZeroThrowsExpressionException() {
        IStmt bad = new PrintStmt(new ArithExp(ArithOP.DIV,
                new ValueExp(new IntValue(10)), new ValueExp(new IntValue(0))));
        assertThrows(ExpressionException.class, () -> run(bad));
    }

    @Test
    void undeclaredVariableThrowsStatementException() {
        IStmt bad = new AssignStmt("x", new ValueExp(new IntValue(5)));
        assertThrows(StatementException.class, () -> run(bad));
    }
}