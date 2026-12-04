package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeapTest {

    @Test
    void refTypeDefaultValueAndNestedEquality() {
        RefType refInt = new RefType(new IntType());
        assertEquals(new RefValue(0, new IntType()), refInt.defaultValue());

        RefType nested1 = new RefType(new RefType(new IntType()));
        RefType nested2 = new RefType(new RefType(new IntType()));
        assertEquals(nested1, nested2);
        assertNotEquals(nested1, refInt);
    }

    @Test
    void heapAllocateGeneratesSequentialAddressesAndMissingAddressThrows() throws ADTException {
        IHeap heap = new MyHeap();

        int a1 = heap.allocate(new IntValue(10));
        int a2 = heap.allocate(new IntValue(20));
        int a3 = heap.allocate(new IntValue(30));

        assertEquals(1, a1);
        assertEquals(2, a2);
        assertEquals(3, a3);
        assertEquals(new IntValue(20), heap.get(2));

        heap.update(2, new IntValue(99));
        assertEquals(new IntValue(99), heap.get(2));

        assertThrows(ADTException.class, () -> heap.get(0));
        assertThrows(ADTException.class, () -> heap.get(4));
        assertThrows(ADTException.class, () -> heap.update(4, new IntValue(1)));
    }
}