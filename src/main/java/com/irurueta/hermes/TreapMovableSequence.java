/*
 * Copyright (C) 2025 Alberto Irurueta Carro (alberto@irurueta.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.irurueta.hermes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * {@link MovableSequence} backed by an implicit treap (randomized balanced binary tree ordered by position).
 * <p>
 * Algorithm: each tree node keeps its left and right children, its parent, a random priority and the size of its
 * subtree. The in-order traversal is the sequence; the heap property on priorities (parents have priority greater
 * than or equal to their children) keeps the tree balanced with high probability. An {@link IdentityHashMap} maps
 * each item to its tree node, so a node is found by identity in O(1).
 * <ul>
 *     <li>Rank: the size of the left subtree plus, while climbing parents, the left size plus one each time the
 *     current node is a right child. O(log N) expected.</li>
 *     <li>Insert at index: descend using subtree sizes to a free leaf position, fix sizes up to the root and
 *     rotate the new node up while its priority exceeds its parent's. O(log N) expected.</li>
 *     <li>Remove: rotate the node down (always towards the child with higher priority) until it is a leaf, then
 *     cut it and fix sizes up to the root. O(log N) expected.</li>
 *     <li>Build from an initial list: Cartesian-tree construction with a stack and a final size pass. O(N).</li>
 *     <li>{@link #toList()}: iterative in-order traversal. O(N).</li>
 * </ul>
 * Priorities come from a {@link Random} with a fixed seed, so behavior is deterministic and reproducible. Items
 * must be distinct instances.
 *
 * @param <N> type of nodes.
 */
final class TreapMovableSequence<N> implements MovableSequence<N> {

    /**
     * Fixed seed used to generate priorities.
     */
    private static final long SEED = 0x6865726D6573L;

    /**
     * Generator of node priorities.
     */
    private final Random random = new Random(SEED);

    /**
     * Tree nodes by item identity.
     */
    private final Map<N, TreapNode<N>> index = new IdentityHashMap<>();

    /**
     * Root of the tree, or null when empty.
     */
    private TreapNode<N> root;

    /**
     * Constructor.
     *
     * @param initial initial items in order, built in linear time.
     * @throws IllegalArgumentException if the list is null or contains the same instance twice.
     */
    TreapMovableSequence(final List<N> initial) {
        if (initial == null) {
            throw new IllegalArgumentException("initial list must not be null");
        }
        final var treeNodes = new ArrayList<TreapNode<N>>(initial.size());
        for (final var item : initial) {
            final var treeNode = new TreapNode<>(item, random.nextInt());
            if (index.put(item, treeNode) != null) {
                throw new IllegalArgumentException("duplicate node instance");
            }
            treeNodes.add(treeNode);
        }
        root = buildCartesianTree(treeNodes);
        updateSizesRecursively(root);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int size() {
        return sizeOf(root);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int indexOf(final N node) {
        final var treeNode = index.get(node);
        return treeNode == null ? -1 : rank(treeNode);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void remove(final N node) {
        final var treeNode = index.remove(node);
        if (treeNode == null) {
            throw new IllegalArgumentException("node is not in the sequence");
        }
        rotateDownToLeaf(treeNode);
        detach(treeNode);
    }

    /**
     * Inserts a node so that it ends up at the given position. Nodes at or after that position shift one position
     * towards the end.
     *
     * @param node     node to be inserted.
     * @param position zero-based position the node will occupy once inserted, between 0 and {@link #size()}.
     * @throws IllegalArgumentException if the position is out of range or the node is already in the sequence.
     */
    @Override
    public void insertAt(final N node, final int position) {
        if (position < 0 || position > size()) {
            throw new IllegalArgumentException("index out of range");
        }
        if (index.containsKey(node)) {
            throw new IllegalArgumentException("node is already in the sequence");
        }
        final var treeNode = new TreapNode<>(node, random.nextInt());
        index.put(node, treeNode);
        attach(treeNode, position);
        rotateUpwards(treeNode);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<N> toList() {
        final var result = new ArrayList<N>(size());
        final var pending = new ArrayDeque<TreapNode<N>>();
        var current = root;
        while (current != null || !pending.isEmpty()) {
            while (current != null) {
                pending.push(current);
                current = current.left;
            }
            final var next = pending.pop();
            result.add(next.item);
            current = next.right;
        }
        return result;
    }

    /**
     * Builds a valid treap from nodes already in sequence order using a stack, in linear time.
     *
     * @param treeNodes tree nodes in sequence order.
     * @param <N>       type of nodes.
     * @return root of the tree, or null if there are no nodes.
     */
    private static <N> TreapNode<N> buildCartesianTree(final List<TreapNode<N>> treeNodes) {
        final var stack = new ArrayDeque<TreapNode<N>>();
        for (final var treeNode : treeNodes) {
            final var last = popLowerPriorities(stack, treeNode.priority);
            treeNode.left = last;
            if (last != null) {
                last.parent = treeNode;
            }
            if (!stack.isEmpty()) {
                stack.peek().right = treeNode;
                treeNode.parent = stack.peek();
            }
            stack.push(treeNode);
        }
        return stack.peekLast();
    }

    /**
     * Pops from the stack every node whose priority is lower than the given one.
     *
     * @param stack    stack holding the right spine of the tree built so far.
     * @param priority priority of the node about to be added.
     * @param <N>      type of nodes.
     * @return last popped node (the one that becomes the left child of the added node), or null if none was popped.
     */
    private static <N> TreapNode<N> popLowerPriorities(final Deque<TreapNode<N>> stack, final int priority) {
        if (stack.isEmpty() || stack.peek().priority >= priority) {
            return null;
        }
        var last = stack.pop();
        while (!stack.isEmpty() && stack.peek().priority < priority) {
            last = stack.pop();
        }
        return last;
    }

    /**
     * Computes the subtree sizes of a whole subtree, children first.
     *
     * @param treeNode root of the subtree; may be null.
     * @param <N>      type of nodes.
     */
    private static <N> void updateSizesRecursively(final TreapNode<N> treeNode) {
        if (treeNode == null) {
            return;
        }
        updateSizesRecursively(treeNode.left);
        updateSizesRecursively(treeNode.right);
        updateSize(treeNode);
    }

    /**
     * Gets the subtree size of a possibly null node.
     *
     * @param treeNode tree node or null.
     * @param <N>       type of nodes.
     * @return subtree size, 0 for null.
     */
    private static <N> int sizeOf(final TreapNode<N> treeNode) {
        return treeNode == null ? 0 : treeNode.size;
    }

    /**
     * Recomputes the size of a node from its children.
     *
     * @param treeNode node to update.
     * @param <N>      type of nodes.
     */
    private static <N> void updateSize(final TreapNode<N> treeNode) {
        treeNode.size = sizeOf(treeNode.left) + sizeOf(treeNode.right) + 1;
    }

    /**
     * Computes the zero-based position of a node by climbing its parents.
     *
     * @param treeNode node whose position is requested.
     * @param <N>        type of nodes.
     * @return position of the node in the sequence.
     */
    private static <N> int rank(final TreapNode<N> treeNode) {
        var result = sizeOf(treeNode.left);
        var current = treeNode;
        while (current.parent != null) {
            if (current == current.parent.right) {
                result += sizeOf(current.parent.left) + 1;
            }
            current = current.parent;
        }
        return result;
    }

    /**
     * Rotates a node above its parent, keeping sizes and parent links consistent.
     *
     * @param treeNode node to be lifted; must have a parent.
     */
    private void rotateUp(final TreapNode<N> treeNode) {
        final var parent = treeNode.parent;
        final var grandParent = parent.parent;
        if (treeNode == parent.left) {
            parent.left = treeNode.right;
            if (treeNode.right != null) {
                treeNode.right.parent = parent;
            }
            treeNode.right = parent;
        } else {
            parent.right = treeNode.left;
            if (treeNode.left != null) {
                treeNode.left.parent = parent;
            }
            treeNode.left = parent;
        }
        parent.parent = treeNode;
        replaceChild(grandParent, parent, treeNode);
        updateSize(parent);
        updateSize(treeNode);
    }

    /**
     * Makes a node take the place of an old child under a parent, or become the root.
     *
     * @param parent   parent whose child is replaced; null if the old child was the root.
     * @param oldChild child being replaced.
     * @param newChild replacement; may be null.
     */
    private void replaceChild(final TreapNode<N> parent, final TreapNode<N> oldChild, final TreapNode<N> newChild) {
        if (newChild != null) {
            newChild.parent = parent;
        }
        if (parent == null) {
            root = newChild;
        } else if (parent.left == oldChild) {
            parent.left = newChild;
        } else {
            parent.right = newChild;
        }
    }

    /**
     * Rotates a node down until it is a leaf, always lifting the child with higher priority.
     *
     * @param treeNode node to be sunk.
     */
    private void rotateDownToLeaf(final TreapNode<N> treeNode) {
        while (treeNode.left != null || treeNode.right != null) {
            rotateUp(higherPriorityChild(treeNode));
        }
    }

    /**
     * Gets the child with higher priority of a node with at least one child.
     *
     * @param treeNode node with at least one child.
     * @param <N>        type of nodes.
     * @return child with higher priority.
     */
    private static <N> TreapNode<N> higherPriorityChild(final TreapNode<N> treeNode) {
        if (treeNode.left == null) {
            return treeNode.right;
        }
        if (treeNode.right == null) {
            return treeNode.left;
        }
        return treeNode.left.priority > treeNode.right.priority ? treeNode.left : treeNode.right;
    }

    /**
     * Cuts a leaf from the tree and fixes the sizes of its ancestors.
     *
     * @param leaf leaf node to cut.
     */
    private void detach(final TreapNode<N> leaf) {
        final var parent = leaf.parent;
        replaceChild(parent, leaf, null);
        leaf.parent = null;
        updateSizesUpwards(parent);
    }

    /**
     * Places a new leaf at the given position by descending with subtree sizes, and fixes ancestor sizes.
     *
     * @param treeNode new node with no links.
     * @param position position the node will occupy.
     */
    private void attach(final TreapNode<N> treeNode, final int position) {
        if (root == null) {
            root = treeNode;
            return;
        }
        var current = root;
        var remaining = position;
        while (true) {
            final var leftSize = sizeOf(current.left);
            if (remaining <= leftSize) {
                if (current.left == null) {
                    current.left = treeNode;
                    break;
                }
                current = current.left;
            } else {
                remaining -= leftSize + 1;
                if (current.right == null) {
                    current.right = treeNode;
                    break;
                }
                current = current.right;
            }
        }
        treeNode.parent = current;
        updateSizesUpwards(current);
    }

    /**
     * Recomputes sizes from a node up to the root.
     *
     * @param start first node to update; may be null.
     * @param <N>   type of nodes.
     */
    private static <N> void updateSizesUpwards(final TreapNode<N> start) {
        var current = start;
        while (current != null) {
            updateSize(current);
            current = current.parent;
        }
    }

    /**
     * Rotates a node up while its priority is greater than its parent's, restoring the heap property.
     *
     * @param treeNode node to lift.
     */
    private void rotateUpwards(final TreapNode<N> treeNode) {
        while (treeNode.parent != null && treeNode.priority > treeNode.parent.priority) {
            rotateUp(treeNode);
        }
    }

    /**
     * Node of the treap.
     *
     * @param <N> type of the stored item.
     */
    private static final class TreapNode<N> {

        /**
         * Stored item.
         */
        private final N item;

        /**
         * Random heap priority.
         */
        private final int priority;

        /**
         * Left child.
         */
        private TreapNode<N> left;

        /**
         * Right child.
         */
        private TreapNode<N> right;

        /**
         * Parent node, null for the root.
         */
        private TreapNode<N> parent;

        /**
         * Number of nodes in this subtree, including this node.
         */
        private int size = 1;

        /**
         * Constructor.
         *
         * @param item     stored item.
         * @param priority heap priority.
         */
        private TreapNode(final N item, final int priority) {
            this.item = item;
            this.priority = priority;
        }
    }
}
