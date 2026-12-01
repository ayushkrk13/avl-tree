package com.avlvision.tree;

import com.avlvision.avl.InsertRecordDto;
import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.RotationRecordDto;
import com.avlvision.avl.Snapshot;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared state tracking, batch build/insertMany handling, and snapshot recorder
 * for all tree formation engines.
 */
public abstract class AbstractTreeEngine implements TreeEngine {

    protected static final class InsertRecord {
        public final int order;
        public final int value;
        public boolean active = true;

        InsertRecord(int order, int value) {
            this.order = order;
            this.value = value;
        }
    }

    protected int insertionCounter;
    protected int rebalanceCount;
    protected final List<InsertRecord> insertions = new ArrayList<>();
    protected final List<RotationRecordDto> rebalances = new ArrayList<>();

    protected abstract void resetInternal();

    protected abstract NodeDto snapshotRoot();

    protected final int nextInsertionOrder(int value) {
        int order = ++insertionCounter;
        insertions.add(new InsertRecord(order, value));
        return order;
    }

    protected final void deactivateOrder(int order) {
        for (InsertRecord record : insertions) {
            if (record.order == order) {
                record.active = false;
            }
        }
    }

    protected final List<InsertRecordDto> insertHistoryDtos() {
        return insertions.stream().map(r -> new InsertRecordDto(r.order, r.value, r.active)).toList();
    }

    protected final List<RotationRecordDto> rebalanceHistoryDtos() {
        return List.copyOf(rebalances);
    }

    protected final void addRebalanceRecord(
            String type,
            String operation,
            int targetValue,
            int targetOrder,
            int metric,
            int triggerValue,
            String description
    ) {
        rebalanceCount++;
        rebalances.add(new RotationRecordDto(
                rebalanceCount, type, operation, targetValue, targetOrder, metric, triggerValue, description
        ));
    }

    protected final void resetSharedState() {
        insertionCounter = 0;
        rebalanceCount = 0;
        insertions.clear();
        rebalances.clear();
    }

    @Override
    public synchronized OperationResult insertMany(List<Integer> values) {
        BatchOutcome batch = insertValues(values);
        List<Snapshot> reindexed = reindex(batch.steps());
        String message = "Inserted " + batch.inserted() + " value(s)" + ignoredSuffix(batch.ignored()) + ".";
        return new OperationResult(true, message, reindexed, state());
    }

    @Override
    public synchronized OperationResult build(List<Integer> values) {
        resetInternal();
        SnapshotRecorder resetRec = new SnapshotRecorder("BUILD");
        resetRec.snapshot("RESET", "TREE RESET",
                "Tree cleared. Starting a fresh " + type().name().replace('_', ' ') + " tree.", null, null);
        List<Snapshot> all = new ArrayList<>(resetRec.steps);

        if (values == null || values.isEmpty()) {
            return new OperationResult(true, "Tree cleared.", List.copyOf(all), state());
        }

        BatchOutcome batch = insertValues(values);
        all.addAll(batch.steps());
        String message = "Built " + type().name().replace('_', ' ') + " from " + batch.inserted() + " value(s)"
                + ignoredSuffix(batch.ignored()) + ".";
        return new OperationResult(true, message, reindex(all), state());
    }

    @Override
    public synchronized OperationResult reset() {
        resetInternal();
        SnapshotRecorder rec = new SnapshotRecorder("RESET");
        rec.snapshot("RESET", "TREE RESET", "Tree cleared. Insertion orders and history were reset.", null, null);
        return success("Tree reset.", rec);
    }

    private BatchOutcome insertValues(List<Integer> values) {
        List<Snapshot> all = new ArrayList<>();
        int ignored = 0;
        int inserted = 0;
        if (values != null) {
            for (Integer raw : values) {
                if (raw == null) {
                    ignored++;
                    continue;
                }
                OperationResult result = insert(raw);
                if (!result.success()) {
                    ignored++;
                    continue;
                }
                inserted++;
                all.addAll(result.steps());
            }
        }
        return new BatchOutcome(inserted, ignored, all);
    }

    private List<Snapshot> reindex(List<Snapshot> input) {
        List<Snapshot> out = new ArrayList<>(input.size());
        for (Snapshot s : input) {
            out.add(new Snapshot(out.size(), s.operation(), s.phase(), s.title(), s.explanation(),
                    s.rotationType(), s.rotationStep(), s.rotationTargetOrder(), s.rotationDirection(),
                    s.root(), s.highlightedOrders(), s.insertedOrder(), s.unbalancedOrder(),
                    s.rotationsSoFar(), s.highlightedNodeIds()));
        }
        return List.copyOf(out);
    }

    private String ignoredSuffix(int ignored) {
        return ignored > 0 ? "; " + ignored + " duplicate/invalid value(s) ignored" : "";
    }

    protected final OperationResult success(String message, SnapshotRecorder rec) {
        return new OperationResult(true, message, List.copyOf(rec.steps), state());
    }

    protected final OperationResult failure(String message) {
        return new OperationResult(false, message, List.of(), state());
    }

    private record BatchOutcome(int inserted, int ignored, List<Snapshot> steps) {
    }

    protected final class SnapshotRecorder {
        final String operation;
        final List<Snapshot> steps = new ArrayList<>();
        final Set<Integer> highlightedOrders = new LinkedHashSet<>();
        final Set<Integer> highlightedNodeIds = new LinkedHashSet<>();
        public Integer insertedOrder;
        public Integer unbalancedOrder;
        public Integer rotationTargetOrder;
        public String rotationDirection;

        public SnapshotRecorder(String operation) {
            this.operation = operation;
        }

        public void highlightOrder(int order) {
            highlightedOrders.add(order);
        }

        public void highlightNode(int nodeId) {
            highlightedNodeIds.add(nodeId);
        }

        public void rotateAt(int order, String direction) {
            rotationTargetOrder = order;
            rotationDirection = direction;
            highlightedOrders.add(order);
            highlightedNodeIds.add(order);
        }

        public void snapshot(String phase, String title, String explanation, String rotationType, String rotationStep) {
            steps.add(new Snapshot(
                    steps.size(),
                    operation,
                    phase,
                    title,
                    explanation,
                    rotationType,
                    rotationStep,
                    rotationTargetOrder,
                    rotationDirection,
                    snapshotRoot(),
                    List.copyOf(highlightedOrders),
                    insertedOrder,
                    unbalancedOrder,
                    rebalanceCount,
                    List.copyOf(highlightedNodeIds)
            ));
            highlightedOrders.clear();
            highlightedNodeIds.clear();
            rotationTargetOrder = null;
            rotationDirection = null;
        }
    }
}
