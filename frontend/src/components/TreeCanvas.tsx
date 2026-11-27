import { useMemo } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import type { Snapshot } from '../types';
import { edgePath, layoutTree } from '../utils/layout';
import type { Speed } from '../hooks/useAnimationController';

interface TreeCanvasProps {
  snapshot: Snapshot | null;
  selectedOrder: number | null;
  onSelect: (order: number | null) => void;
  speed: Speed;
  showHeight: boolean;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

export function TreeCanvas({ snapshot, selectedOrder, onSelect, speed, showHeight }: TreeCanvasProps) {
  const layout = useMemo(() => layoutTree(snapshot?.root ?? null), [snapshot?.root]);
  const highlight = useMemo(() => new Set(snapshot?.highlightedOrders ?? []), [snapshot?.highlightedOrders]);
  const targetOrder = snapshot?.phase === 'ROTATION'
    ? snapshot.rotationTargetOrder ?? snapshot.unbalancedOrder
    : null;
  const rotationTarget = targetOrder == null ? undefined : layout.byOrder.get(targetOrder);
  const transition = { duration: 0.62 / speed, ease: [0.22, 1, 0.36, 1] as const };

  return (
    <section className="panel canvas-panel">
      <div className="panel-title">
        <span>02 / TREE CANVAS</span>
        <span className="panel-title-rule" />
        <span className="panel-title-meta">{layout.nodes.length} NODES</span>
      </div>

      <div className="canvas-scroll" onClick={() => onSelect(null)}>
        {layout.nodes.length === 0 ? (
          <div className="canvas-empty">
            <div className="empty-crosshair" />
            <p>TREE EMPTY</p>
            <span>Insert a node to initialise the root</span>
          </div>
        ) : (
          <svg
            className="tree-svg"
            viewBox={`0 0 ${layout.width} ${layout.height}`}
            style={{ minWidth: layout.width, height: layout.height }}
            role="img"
            aria-label="AVL tree visualization"
          >
            <AnimatePresence>
              {layout.edges.map((edge) => (
                <motion.path
                  key={edge.id}
                  initial={{ d: edgePath(edge), opacity: 0 }}
                  animate={{ d: edgePath(edge), opacity: 1 }}
                  exit={{ opacity: 0 }}
                  transition={transition}
                  fill="none"
                  stroke="#292929"
                  strokeWidth={1.5}
                />
              ))}
            </AnimatePresence>

            <AnimatePresence>
              {layout.nodes.map(({ node, x, y }) => {
                const isNew = snapshot?.insertedOrder === node.order && snapshot.phase === 'BST_INSERT';
                const isUnbalanced = snapshot?.unbalancedOrder === node.order && snapshot.rotationType !== null;
                const isActive = highlight.has(node.order) || isUnbalanced;
                const isSelected = selectedOrder === node.order;
                const unstable = Math.abs(node.balanceFactor) > 1;

                return (
                  <motion.g
                    key={node.order}
                    initial={{ x, y, opacity: 0, scale: 0.6 }}
                    animate={{ x, y, opacity: 1, scale: 1 }}
                    exit={{ opacity: 0, scale: 0.5 }}
                    transition={transition}
                    className="tree-node"
                    onClick={(event) => {
                      event.stopPropagation();
                      onSelect(isSelected ? null : node.order);
                    }}
                  >
                    <title>
                      {`Value ${node.value} | Order #${node.order} | Height ${node.height} | BF ${signed(node.balanceFactor)}`}
                    </title>

                    {isNew && (
                      <motion.circle
                        r={27}
                        fill="none"
                        stroke="#FF3030"
                        strokeWidth={1}
                        initial={{ opacity: 0.9, scale: 1 }}
                        animate={{ opacity: [0.9, 0, 0.9], scale: [1, 1.45, 1] }}
                        transition={{ duration: 1.5 / speed, repeat: Infinity }}
                      />
                    )}

                    <circle
                      r={27}
                      fill={isActive ? 'rgba(255, 48, 48, 0.09)' : '#0A0A0A'}
                      stroke={isActive || isSelected || unstable ? '#FF3030' : '#292929'}
                      strokeWidth={isActive || isSelected ? 2.2 : 1.2}
                    />
                    <text className="node-value" textAnchor="middle" y={6}>
                      {node.value}
                    </text>

                    <g transform="translate(22, -19)">
                      <circle r={10} fill="#FF3030" />
                      <text className="node-order" textAnchor="middle" y={3.5}>
                        {node.order}
                      </text>
                    </g>

                    <text
                      className={`node-bf ${unstable ? 'node-bf-alert' : ''}`}
                      textAnchor="middle"
                      y={43}
                    >
                      BF {signed(node.balanceFactor)}
                    </text>
                    {showHeight && (
                      <text className="node-height" textAnchor="middle" y={57}>
                        H {node.height}
                      </text>
                    )}
                  </motion.g>
                );
              })}
            </AnimatePresence>

            <AnimatePresence>
              {rotationTarget && snapshot?.rotationDirection && (
                <motion.g
                  key={`${rotationTarget.node.order}-${snapshot.rotationDirection}-${snapshot.rotationStep ?? ''}`}
                  className="rotation-marker"
                  initial={{ x: rotationTarget.x, y: rotationTarget.y, opacity: 0 }}
                  animate={{ x: rotationTarget.x, y: rotationTarget.y, opacity: 1 }}
                  exit={{ opacity: 0 }}
                  transition={transition}
                >
                  <circle r={34} fill="none" stroke="#FF3030" strokeWidth={1.2} strokeDasharray="4 4" />
                  <g transform="translate(0, -58)">
                    <rect x={-76} y={-10} width={152} height={21} rx={4} fill="#FF3030" />
                    <text className="rotation-marker-text" textAnchor="middle" y={4}>
                      {`${snapshot.rotationDirection} @ ${rotationTarget.node.value}${snapshot.rotationStep ? ` · ${snapshot.rotationStep}` : ''}`}
                    </text>
                  </g>
                </motion.g>
              )}
            </AnimatePresence>
          </svg>
        )}
      </div>

      <div className="canvas-legend">
        <span><i className="legend-dot legend-red" /> INSERTED / ROTATING</span>
        <span><i className="legend-dot legend-outline" /> BALANCED NODE</span>
        <span>ORDER LABELS ARE PERMANENT</span>
      </div>
    </section>
  );
}
