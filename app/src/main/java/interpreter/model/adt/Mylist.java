package interpreter.model.adt;

import java.util.ArrayList;
import java.util.List;

public class Mylist<T> implements IList<T> {
    private final List<T> list = new ArrayList<>();

    @Override
    public synchronized void add(T elem) {
        list.add(elem);
    }

    @Override
    public synchronized List<T> toList() {
        return List.copyOf(list);
    }

    @Override
    public synchronized String toString() {
        return list.toString();
    }
}