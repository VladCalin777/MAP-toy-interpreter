package interpreter.model.adt;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.*;
import interpreter.model.stmt.*;
import interpreter.model.type.BoolType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeapStmtTest {

    private PrgState state;

    @BeforeEach
    void setup() throws MyException {
        state = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new RefType(new IntType())).execute(state);
    }

    private void runAll(IStmt program) throws MyException {
        PrgState s = PrgState.of(program);
        while (!s.getExeStack().isEmpty()) {
            IStmt crt = s.getExeStack().pop();
            crt.execute(s);
        }
        this.state = s;
    }

    @Test
    void newAllocatesAndUpdatesVariableAndErrorsThrow() throws MyException {
        assertDoesNotThrow(() -> new NewStmt("v", new ValueExp(new IntValue(20))).execute(state));
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new IntValue(20), state.getHeap().get(1));

        // variabilă nedeclarată
        assertThrows(StatementException.class,
                () -> new NewStmt("unknown", new ValueExp(new IntValue(10))).execute(state));

        // variabilă care nu este referință
        assertThrows(StatementException.class, () -> {
            new VarDeclStmt("x", new IntType()).execute(state);
            new NewStmt("x", new ValueExp(new IntValue(10))).execute(state);
        });

        // valoare de tip greșit
        assertThrows(StatementException.class,
                () -> new NewStmt("v", new ValueExp(new BoolValue(true))).execute(state));
    }

    @Test
    void readHeapReadsValueAndErrorsThrow() throws MyException {
        // adresa 0 (null) nu este în Heap
        assertThrows(ExpressionException.class,
                () -> new ReadHeapExp(new VarExp("v")).eval(state.getSymTable(), state.getHeap()));

        new NewStmt("v", new ValueExp(new IntValue(42))).execute(state);
        assertEquals(new IntValue(42),
                new ReadHeapExp(new VarExp("v")).eval(state.getSymTable(), state.getHeap()));

        // expresie care nu este referință
        assertThrows(ExpressionException.class,
                () -> new ReadHeapExp(new ValueExp(new IntValue(5))).eval(state.getSymTable(), state.getHeap()));
    }

    @Test
    void writeHeapUpdatesLocationAndErrorsThrow() throws MyException {
        // adresa 0 (null) nu este în Heap
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("v", new ValueExp(new IntValue(30))).execute(state));

        new NewStmt("v", new ValueExp(new IntValue(20))).execute(state);
        new WriteHeapStmt("v", new ValueExp(new IntValue(30))).execute(state);
        assertEquals(new IntValue(30), state.getHeap().get(1));

        // variabilă care nu este referință
        new VarDeclStmt("x", new IntType()).execute(state);
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("x", new ValueExp(new IntValue(10))).execute(state));

        // valoare de tip greșit
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("v", new ValueExp(new BoolValue(false))).execute(state));
    }

    @Test
    void whileRunsZeroOneAndMultipleTimesAndNonBooleanThrows() throws MyException {
        // 0 iterații
        IStmt zeroTimes = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(0))),
                        new WhileStmt(new RelExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                                new PrintStmt(new VarExp("v")))));
        runAll(zeroTimes);
        assertTrue(state.getOut().toList().isEmpty());

        // 1 iterație
        IStmt oneTime = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(1))),
                        new WhileStmt(new RelExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                                new CompStmt(new PrintStmt(new VarExp("v")),
                                        new AssignStmt("v", new ArithExp(ArithOP.SUB,
                                                new VarExp("v"), new ValueExp(new IntValue(1))))))));
        runAll(oneTime);
        assertEquals(List.of(new IntValue(1)), state.getOut().toList());

        // mai multe iterații (3 ori)
        IStmt threeTimes = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new AssignStmt("v", new ValueExp(new IntValue(3))),
                        new WhileStmt(new RelExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                                new CompStmt(new PrintStmt(new VarExp("v")),
                                        new AssignStmt("v", new ArithExp(ArithOP.SUB,
                                                new VarExp("v"), new ValueExp(new IntValue(1))))))));
        runAll(threeTimes);
        assertEquals(List.of(new IntValue(3), new IntValue(2), new IntValue(1)), state.getOut().toList());

        // condiție non-booleană
        var badLoop = new WhileStmt(new ValueExp(new IntValue(1)), new NopStmt());
        assertThrows(StatementException.class, () -> badLoop.execute(state));
    }
}