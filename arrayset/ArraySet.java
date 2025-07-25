package info.kgeorgiy.ja.dolia.arrayset;

import java.util.*;

public class ArraySet<E> extends AbstractSet<E> implements SortedSet<E> {

    private final List<E> array;
    private final Comparator<? super E> comparator;

    public ArraySet() {
        this(Collections.emptyList(), null);
    }

    public ArraySet(Collection<? extends E> collection) {
        this(collection, null);
    }

    public ArraySet(Comparator<? super E> comparator) {
        this(Collections.emptyList(),  comparator);
    }

    public ArraySet(Collection<? extends E> collection, Comparator<? super E> comparator) {
        this.comparator = comparator;
        TreeSet<E> set = new TreeSet<>(comparator);
        set.addAll(collection);
        array = List.copyOf(set);
    }

    @Override
    public Comparator<? super E> comparator() {
        return comparator;
    }

    private int index(E target) {
        int res = Collections.binarySearch(array, target, comparator);
        if (res >= 0) {
            return res;
        }
        return -res - 1;
    }


    private SortedSet<E> subSet(int fromIndex, int toIndex) {
        if (fromIndex < toIndex) {
            return new ArraySet<>(array.subList(fromIndex, toIndex), comparator);
        } else {
            return new ArraySet<>(comparator);
        }
    }

    private int compare(E el1, E el2) {
        if (comparator != null) {
            return comparator.compare(el1, el2);
        }
        return Collections.reverseOrder().reversed().compare(el1, el2);
    }

    @Override
    public SortedSet<E> subSet(E fromElement, E toElement) {
        if (compare(fromElement, toElement) > 0) {
            throw new IllegalArgumentException("first argument can't be more than second");
        }
        return subSet(index(fromElement), index(toElement));
    }

    @Override
    public SortedSet<E> headSet(E toElement) {
        return subSet(0, index(toElement));
    }

    @Override
    public SortedSet<E> tailSet(E fromElement) {
        return subSet(index(fromElement), size());
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean contains(Object o) {
        E element = (E) o;
        int index = Collections.binarySearch(array, element, comparator);
        return index >= 0;
    }

    @Override
    public E first() {
        if (isEmpty()) {
            throw new NoSuchElementException("can't find first element in empty set");
        }
        return array.getFirst();
    }

    @Override
    public E last() {
        if (array.isEmpty()) {
            throw new NoSuchElementException("can't find last element in empty set");
        }
        return array.getLast();
    }

    @Override
    public int size() {
        return array.size();
    }

    @Override
    public Iterator<E> iterator() {
        return array.iterator();
    }
}