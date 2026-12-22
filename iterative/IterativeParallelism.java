package info.kgeorgiy.ja.dolia.iterative;

import info.kgeorgiy.java.advanced.iterative.ScalarIP;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Predicate;


/**
 * Class that can be used for parallel calculating some simple operations on list.
 */
public class IterativeParallelism implements ScalarIP {

    /**
     * Do nothing.
     */
    public IterativeParallelism() {

    }

    private <R> List<R> createNThreads
            (int n, int listSize, TriFunction<Integer, Integer, List<R>, Runnable> createRunnable) throws InterruptedException {
        n = Math.min(n, listSize);
        int startIndex = 0;
        List<R> result = new ArrayList<>();
        Thread[] threads = new Thread[n];
        List<List<R>> localResults = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<R> localResult = new ArrayList<>();
            int endIndex = (int) ((long) (i + 1) * listSize / n);
            threads[i] = new Thread(createRunnable.apply(startIndex, endIndex, localResult));
            startIndex = endIndex;
            localResults.add(localResult);
            threads[i].start();
        }
        for (int i = 0; i < n; i++) {
            threads[i].join();
            result.add(localResults.get(i).getFirst());
        }
        return result;
    }

    private TriFunction<Integer, Integer, List<Integer>, Runnable> createRun
            (BiFunction<Integer, Integer, Integer> update, boolean isReversed) {
        return (beginIndex, endIndex, result) ->
            () -> {
            if (endIndex <= beginIndex) {
                return;
            }
            int res = -1;
            if (isReversed) {
                for (int i = endIndex - 1; i >= beginIndex; i--) {
                    res = update.apply(res, i);
                }
            } else {
                for (int i = beginIndex; i < endIndex; i++) {
                    res = update.apply(res, i);
                }
            }
            result.add(res);
            };
    }

    private int getResult(List<Integer> result, int defaultValue, BiFunction<Integer, Integer, Integer> update) {
        int res = defaultValue;
        for (Integer integer : result) {
            res = update.apply(res, integer);
        }
        return res;
    }

    /**
     * Returns index of first maximum, if this one is existing.
     *
     * @param threads count of parallel threads, that will be work in the same time.
     * @param list is list of elements.
     * @param comparator comparator with which maximum will be founding.
     * @param <T> type of elements in {@code list}.
     * @return first maximum index.
     * @throws InterruptedException if executing thread was interrupted.
     * @throws NoSuchElementException if maximum doesn't exist.
     */
    @Override
    public <T> int argMax(int threads, List<T> list, Comparator<? super T> comparator) throws InterruptedException, NoSuchElementException {
        if (list.isEmpty()) {
            throw new NoSuchElementException("can't find max or min element in empty list");
        }
        BiFunction<Integer, Integer, Integer> update = (i1, i2) -> {
            if (i1 == -1) {
                return i2;
            }
            int compare = comparator.compare(list.get(i1), list.get(i2));
            return compare < 0 || compare == 0 && i2 < i1 ? i2 : i1;
        };
        List<Integer> result = createNThreads(threads, list.size(), createRun(update, false));
        return getResult(result, -1, update);
    }

    /**
     * Returns index of first minimum, if this one is existing.
     *
     * @param threads count of parallel threads, that will be work in the same time.
     * @param list is list of elements.
     * @param comparator comparator with which minimum will be founding.
     * @param <T> type of elements in {@code list}.
     * @return first minimum index.
     * @throws InterruptedException if executing thread was interrupted.
     * @throws NoSuchElementException if minimum doesn't exist.
     */
    @Override
    public <T> int argMin(int threads, List<T> list, Comparator<? super T> comparator) throws InterruptedException, NoSuchElementException {
        return argMax(threads, list, comparator.reversed());
    }

    private  <T> int firstOrLastIndexOf
            (int threads, List<T> list, Predicate<? super T> predicate, boolean flag) throws InterruptedException {
        BiFunction<Integer, Integer, Integer> update = (i1, i2) ->
                i1 != -1 ? i1 : (predicate.test(list.get(i2)) ? i2 : -1);
        List<Integer> result = createNThreads(threads, list.size(), createRun(update, !flag));
        return getResult(result, -1, (i1, i2) ->
                (i1 == -1 ? i2 : (i2 == -1 ? i1 : (flag ? Math.min(i1, i2) : Math.max(i1, i2)))));
    }

    /**
     * Find index of first element which one fits the predicate or {@code -1} if this doesn't exist.
     *
     * @param threads count of parallel threads, that will be work in the same time.
     * @param list is list of elements.
     * @param predicate predicate by that will be counting result.
     * @param <T> type of elements in {@code list}.
     * @return index of first element which one fits the predicate or {@code -1} if it doesn't exist.
     * @throws InterruptedException if executing thread was interrupted.
     */
    @Override
    public <T> int indexOf(int threads, List<T> list, Predicate<? super T> predicate) throws InterruptedException {
        return firstOrLastIndexOf(threads, list, predicate, true);
    }

    /**
     * Find index of last element which one fits the predicate or {@code -1} if this doesn't exist.
     *
     * @param threads count of parallel threads, that will be work in the same time.
     * @param list is list of elements.
     * @param predicate predicate by that will be counting result.
     * @param <T> type of elements in {@code list}.
     * @return index of last element which one fits the predicate or {@code -1} if it doesn't exist.
     * @throws InterruptedException if executing thread was interrupted.
     */
    @Override
    public <T> int lastIndexOf(int threads, List<T> list, Predicate<? super T> predicate) throws InterruptedException {
        return firstOrLastIndexOf(threads, list, predicate, false);
    }

    /**
     * Returns sum of the indices of the values which fits a predicate.
     *
     * @param threads count of parallel threads, that will be work in the same time.
     * @param list is list of elements.
     * @param predicate predicate by that will be counting result.
     * @param <T> type of elements in {@code list}.
     *
     * @return sum of the indices of values which fits the predicate.
     *
     * @throws InterruptedException if executing thread was interrupted.
     */
    @Override
    public <T> long sumIndices(int threads, List<? extends T> list, Predicate<? super T> predicate) throws InterruptedException {
        List<Long> partialSums = createNThreads(threads, list.size(), (start, end, result) -> () -> {
            long sum = 0;
            for (int i = start; i < end; i++) {
                if (predicate.test(list.get(i))) {
                    sum += i;
                }
            }
            result.add(sum);
        });
        return partialSums.stream().mapToLong(Long::longValue).sum();
    }

    @FunctionalInterface
    private interface TriFunction<A, B, C, D> {
        D apply(A a, B b, C c);
    }
}
