import { useMemo } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import type { Snapshot, TreeDefinition } from '../types';
import { edgePath, layoutTree } from '../utils/layout';
import type { Speed } from '../hooks/useAnimationController';

interface TreeCanvasProps {
  definition: TreeDefinition;
  snapshot: Snapshot | null;
  selectedOrder: number | null;
  onSelect: (order: number | null) => void;
  speed: Speed;
  showHeight: boolean;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

export function TreeCanvas({ definition, snapshot, selectedOrder, onSelect, speed, showHeight }: TreeCanvasProps) {
  const layout = useMemo(
    () => layoutTree(snapshot?.root ?? null, definition.multiWay),
    [snapshot?.root, definition.multiWay]
  );
  const highlightOrders = useMemo(
    () => new Set(snapshot?.highlightedOrders ?? []),
    [snapshot?.highlightedOrders]
  );
  const highlightIds = useMemo(
    () => new Set(snapshot?.highlightedNodeIds ?? []),
    [snapshot?.highlightedNodeIds]
  );
  const targetOrder = snapshot?.phase === 'ROTATION'
    ? snapshot.rotationTargetOrder ?? snapshot.unbalancedOrder
    : null;
  const rotationTarget = targetOrder == null ? undefined : layout.byOrder.get(targetOrder);
  const transition = { duration: 0.62 / speed, ease: [0.22, 1, 0.36, 1] as const };

  return (
    <section className="panel canvas-panel">
      <div className="panel-title">
        <span>02 / {definition.shortLabel} CANVAS</span>
        <span className="panel-title-rule" />
        <span className="panel-title-meta">
          {layout.nodes.length} {definition.multiWay ? 'BLOCKS' : 'NODES'}
        </span>
      </div>

      <div className="canvas-scroll" onClick={() => onSelect(null)}>
        {layout.nodes.length === 0 ? (
          <div className="canvas-empty">
            <div className="empty-crosshair" />
            <p>TREE EMPTY</p>
            <span>Insert values or pick a {definition.shortLabel} example to visualise</span>
          </div>
        ) : (
          <svg
            className="tree-svg"
            viewBox={`0 0 ${layout.width} ${layout.height}`}
            style={{ minWidth: layout.width, height: layout.height }}
            role="img"
            aria-label={`${definition.name} visualization`}
          >
            <defs>
              <marker
                id="leaf-arrow"
                viewBox="0 0 10 10"
                refX="8"
                refY="5"
                markerWidth="6"
                markerHeight="6"
                orient="auto-start-reverse"
              >
                <path d="M 0 1 L 10 5 L 0 9 z" fill="#FF3030" />
              </marker>
            </defs>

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
              {layout.leafLinks.map((link) => (
                <motion.line
                  key={link.id}
                  x1={link.from.x}
                  y1={link.from.y}
                  x2={link.to.x}
                  y2={link.to.y}
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 0.85 }}
                  exit={{ opacity: 0 }}
                  transition={transition}
                  stroke="#FF3030"
                  strokeWidth={1.4}
                  strokeDasharray="4 3"
                  markerEnd="url(#leaf-arrow)"
                />
              ))}
            </AnimatePresence>

            {definition.multiWay ? (
              <AnimatePresence>
                {layout.nodes.map(({ node, x, y, width, height }) => {
                  const keys = node.keys ?? [];
                  const keyOrders = node.keyOrders ?? [];
                  const cellW = width / Math.max(1, keys.length);
                  const isActive = highlightIds.has(node.id)
                    || keyOrders.some((ord) => ord > 0 && highlightOrders.has(ord));
                  const isRouter = definition.id === 'B_PLUS' && !node.leaf;
                  const isOverflow = keys.length > 2;
                  const isSelected = selectedOrder != null && keyOrders.includes(selectedOrder);

                  return (
                    <motion.g
                      key={node.id}
                      initial={{ x, y, opacity: 0, scale: 0.85 }}
                      animate={{ x, y, opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.7 }}
                      transition={transition}
                      className="tree-node"
                      onClick={(event) => {
                        event.stopPropagation();
                        const firstOrder = keyOrders.find((o) => o > 0) ?? null;
                        onSelect(isSelected ? null : firstOrder);
                      }}
                    >
                      <title>
                        {`${isRouter ? 'Router' : node.leaf ? 'Leaf' : 'Internal'} [${keys.join(', ')}]`}
                      </title>

                      <rect
                        x={-width / 2}
                        y={-height / 2}
                        width={width}
                        height={height}
                        rx={8}
                        fill={isActive || isOverflow ? 'rgba(255, 48, 48, 0.11)' : isRouter ? '#0D0D0D' : '#080808'}
                        stroke={isActive || isOverflow || isSelected ? '#FF3030' : isRouter ? '#4A4A4A' : '#292929'}
                        strokeWidth={isActive || isOverflow || isSelected ? 2 : 1.3}
                        strokeDasharray={isRouter ? '4 3' : undefined}
                      />

                      {keys.map((keyVal, idx) => {
                        const cx = -width / 2 + idx * cellW + cellW / 2;
                        const keyOrder = keyOrders[idx] ?? -1;
                        const isNewKey = snapshot?.insertedOrder === keyOrder && keyOrder > 0;
                        return (
                          <g key={`${node.id}-${keyVal}-${idx}`}>
                            {idx > 0 && (
                              <line
                                x1={-width / 2 + idx * cellW}
                                y1={-height / 2 + 6}
                                x2={-width / 2 + idx * cellW}
                                y2={height / 2 - 6}
                                stroke="#292929"
                                strokeWidth={1}
                              />
                            )}
                            <text
                              className={`node-value ${isNewKey ? 'red-text' : ''}`}
                              x={cx}
                              y={6}
                              textAnchor="middle"
                              style={{ fontSize: 15 }}
                            >
                              {keyVal}
                            </text>
                            {keyOrder > 0 && (
                              <g transform={`translate(${cx + cellW / 2 - 11}, ${-height / 2 + 1})`}>
                                <circle r={8.5} fill="#FF3030" />
                                <text className="node-order" textAnchor="middle" y={3} style={{ fontSize: 8.5 }}>
                                  {keyOrder}
                                </text>
                              </g>
                            )}
                          </g>
                        );
                      })}

                      <text className="node-bf" textAnchor="middle" y={height / 2 + 15}>
                        {isRouter ? 'ROUTER' : node.leaf ? 'LEAF' : 'NODE'}
                      </text>
                      {showHeight && (
                        <text className="node-height" textAnchor="middle" y={height / 2 + 28}>
                          H {node.height}
                        </text>
                      )}
                    </motion.g>
                  );
                })}
              </AnimatePresence>
            ) : (
              <AnimatePresence>
                {layout.nodes.map(({ node, x, y }) => {
                  const isNew = snapshot?.insertedOrder === node.order && snapshot.phase === 'BST_INSERT';
                  const isUnbalanced = snapshot?.unbalancedOrder === node.order && snapshot.rotationType !== null;
                  const isActive = highlightOrders.has(node.order) || isUnbalanced;
                  const isSelected = selectedOrder === node.order;
                  const unstable = !definition.usesColors && Math.abs(node.balanceFactor) > 1;
                  const isRbRed = definition.usesColors && node.color === 'RED';
                  const isRbBlack = definition.usesColors && node.color === 'BLACK';

                  const circleFill = isRbRed
                    ? 'rgba(255, 48, 48, 0.22)'
                    : isActive
                      ? 'rgba(255, 48, 48, 0.09)'
                      : '#0A0A0A';

                  const circleStroke = isActive || isSelected || unstable || isRbRed
                    ? '#FF3030'
                    : isRbBlack
                      ? '#CFCFCF'
                      : '#292929';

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
                        {`Value ${node.value} | Order #${node.order} | Height ${node.height} | BF ${signed(node.balanceFactor)}${node.color ? ` | ${node.color}` : ''}`}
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
                        fill={circleFill}
                        stroke={circleStroke}
                        strokeWidth={isActive || isSelected || isRbRed ? 2.2 : 1.3}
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

                      {definition.usesColors ? (
                        <text
                          className={`node-bf ${isRbRed ? 'node-bf-alert' : ''}`}
                          textAnchor="middle"
                          y={43}
                        >
                          {node.color ?? 'NODE'}
                        </text>
                      ) : (
                        <text
                          className={`node-bf ${unstable ? 'node-bf-alert' : ''}`}
                          textAnchor="middle"
                          y={43}
                        >
                          BF {signed(node.balanceFactor)}
                        </text>
                      )}

                      {showHeight && (
                        <text className="node-height" textAnchor="middle" y={57}>
                          H {node.height}
                        </text>
                      )}
                    </motion.g>
                  );
                })}
              </AnimatePresence>
            )}

            <AnimatePresence>
              {!definition.multiWay && rotationTarget && snapshot?.rotationDirection && (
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
        {definition.id === 'RED_BLACK' ? (
          <>
            <span><i className="legend-dot legend-red" /> RED NODE / ACTIVE</span>
            <span><i className="legend-dot legend-white" /> BLACK NODE</span>
            <span>ORDER LABELS ARE PERMANENT</span>
          </>
        ) : definition.multiWay ? (
          <>
            <span><i className="legend-dot legend-red" /> SPLIT / MERGE / NEW KEY</span>
            {definition.id === 'B_PLUS' && <span><i className="legend-dot legend-outline" /> DASHED = ROUTER · → LEAF LINK</span>}
            <span>ORDER 3 = MAX 2 KEYS PER BLOCK</span>
          </>
        ) : (
          <>
            <span><i className="legend-dot legend-red" /> INSERTED / ROTATING / SKEWED</span>
            <span><i className="legend-dot legend-outline" /> BALANCED NODE</span>
            <span>ORDER LABELS ARE PERMANENT</span>
          </>
        )}
      </div>
    </section>
  );
}
