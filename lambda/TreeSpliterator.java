package info.kgeorgiy.ja.dolia.lambda;

import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

public class TreeSpliterator<Tree, T> {
    private final Function<Tree, Trees.Leaf<T>> tryCast;
    private final Function<Tree, List<Tree>> getChildren;
    private final Function<Tree, Integer> getSize;
    private final boolean IS_FAST_SIZED;

    public TreeSpliterator(Function<Tree, Trees.Leaf<T>> tryCast, Function<Tree, List<Tree>> getChildren) {
        this.tryCast = tryCast;
        this.getChildren = getChildren;
        getSize = _ -> -1;
        IS_FAST_SIZED = false;
    }

    public TreeSpliterator(Function<Tree, Trees.Leaf<T>> tryCast, Function<Tree, List<Tree>> getChildren, Function<Tree, Integer> getSize) {
        this.tryCast = tryCast;
        this.getChildren = getChildren;
        this.getSize = getSize;
        IS_FAST_SIZED = true;
    }

    public Spliterator<T> get(Tree tree) {
        return new TreeSpliter(tree);
    }

    private class TreeSpliter implements Spliterator<T> {
        private int size;
        private final Stack<Tree> stack;

        public TreeSpliter(Tree tree) {
            this(tree,  getSize.apply(tree));
        }

        public TreeSpliter(Tree tree, int size) {
            this.size = size;
            stack = new Stack<>();
            if (tree != null) {
                stack.push(tree);
                split();
                if (tryCast.apply(tree) != null) {
                    this.size = 1;
                }
            }
        }

        private boolean split() {
            if (tryCast.apply(stack.peek()) != null) {
                return true;
            }
            for (Tree child : getChildren.apply(stack.pop()).reversed()) {
                stack.push(child);
            }
            return false;
        }

        private Trees.Leaf<T> findNext() {
            if (stack.isEmpty()) {
                return null;
            }
            while (true) {
                if (split()) {
                    break;
                }
            }
            return tryCast.apply(stack.pop());
        }

        @Override
        public boolean tryAdvance(Consumer<? super T> action) {
            Trees.Leaf<T> leaf = findNext();
            if (leaf != null) {
                size = size == -1 ? size : size - 1;
                action.accept(leaf.value());
                return true;
            }
            return false;
        }

        @Override
        public Spliterator<T> trySplit() {
            if (!stack.isEmpty()) {
                int leftSize = getSize.apply(stack.peek());
                size -= leftSize == -1 ? 0 : leftSize;
                return new TreeSpliter(stack.pop(), leftSize);
            }
            return null;
        }

        @Override
        public long estimateSize() {
            return size;
        }

        @Override
        public int characteristics() {
            if (IS_FAST_SIZED) {
                return IMMUTABLE | ORDERED | SIZED | SUBSIZED;
            }
            return IMMUTABLE | ORDERED;
        }
    }
}