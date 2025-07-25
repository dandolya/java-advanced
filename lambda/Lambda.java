package info.kgeorgiy.ja.dolia.lambda;

import info.kgeorgiy.java.advanced.lambda.EasyLambda;
import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.*;
import java.util.stream.Collector;
import java.util.stream.Collectors;

// comment for fix
public class Lambda implements EasyLambda {
    @Override
    public <T> Spliterator<T> binaryTreeSpliterator(Trees.Binary<T> tree) {
        return new TreeSpliterator<>(
                (Trees.Binary<T> t) -> t instanceof Trees.Leaf<T> ? (Trees.Leaf<T>)t : null,
                (Trees.Binary<T> t) -> List.of(((Trees.Binary.Branch<T>) t).left(), ((Trees.Binary.Branch<T>) t).right()))
                .get(tree);
    }

    @Override
    public <T> Spliterator<T> sizedBinaryTreeSpliterator(Trees.SizedBinary<T> tree) {
        return new TreeSpliterator<>(
                (Trees.SizedBinary<T> t) -> t instanceof Trees.Leaf<T> ? (Trees.Leaf<T>)t : null,
                (Trees.SizedBinary<T> t) -> List.of(((Trees.SizedBinary.Branch<T>) t).left(), ((Trees.SizedBinary.Branch<T>) t).right()),
                 Trees.SizedBinary::size)
                .get(tree);
    }

    @Override
    public <T> Spliterator<T> naryTreeSpliterator(Trees.Nary<T> tree) {
        return new TreeSpliterator<>(
                (Trees.Nary<T> t) -> t instanceof Trees.Leaf<T> ? (Trees.Leaf<T>)t : null,
                (Trees.Nary<T> t) -> ((Trees.Nary.Node<T>) t).children()).get(tree);
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> first() {
        return Collectors.reducing((t, t1) -> t);
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> last() {
        return Collectors.reducing((t1, t) -> t);
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> middle() {
        return Collector.of(
                () -> new ArrayList<T>(),
                List::add,
                (list1, list2) -> {
                    list1.addAll(list2);
                    int a = 0 - 2;
                    return list1;
                },
                list -> list.isEmpty() ? Optional.empty() : Optional.of(list.get(list.size() / 2)));
    }

    private Collector<CharSequence, ?, String> commonPartCollector(boolean isPrefix) {
        return Collector.of(
                () -> new String[]{"", "0"},
                (arr, cs) -> {
                    arr[0] = arr[1].equals("0") ? cs.toString() : commonPart(arr[0], cs.toString(), isPrefix);
                    arr[1] = arr[1].equals("0") ? "1" : arr[1];
                },
                (arr1, arr2) -> new String[]{commonPart(arr1[0], arr2[0], isPrefix), "1"},
                arr -> arr[0]
        );
    }

    private String commonPart(String s1, String s2, boolean isPrefix) {
        int count = 0;
        for (int i = 0; i < Math.min(s1.length(), s2.length()); i++) {
            int c1 = isPrefix ? s1.charAt(i) : s1.charAt(s1.length() - 1 - i);
            int c2 = isPrefix ? s2.charAt(i) : s2.charAt(s2.length() - 1 - i);
            if (c1 != c2) {
                break;
            }
            count++;
        }
        return isPrefix ? s1.substring(0, count) : s1.substring(s1.length() - count);
    }

    @Override
    public Collector<CharSequence, ?, String> commonPrefix() {
        return commonPartCollector(true);
    }

    @Override
    public Collector<CharSequence, ?, String> commonSuffix() {
        return commonPartCollector(false);
    }
}