package interpreter.model.adt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {

    @Test
    void prgStateIdsAreDistinctIsNotCompletedAndEmptyStackThrows() throws MyException {
        PrgState p1 = PrgState.of(new NopStmt());
        PrgState p2 = PrgState.of(new NopStmt());

        assertNotEquals(p1.getId(), p2.getId());
        assertTrue(p1.isNotCompleted());

        assertEquals(Optional.empty(), p1.oneStep());
        assertFalse(p1.isNotCompleted());
        assertThrows(StatementException.class, p1::oneStep);
    }

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        assertEquals(Optional.empty(), new VarDeclStmt("v", new IntType()).execute(parent));

        var body = new AssignStmt("v", new ValueExp(new IntValue(32)));
        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getFileTable(), child.getFileTable());
        assertSame(parent.getOut(), child.getOut());
        assertNotSame(parent.getSymTable(), child.getSymTable());

        child.oneStep(); // v = 32 în copil
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }
}