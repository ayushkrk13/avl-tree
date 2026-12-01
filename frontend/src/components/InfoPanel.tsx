import type { NodeDto, Snapshot, TreeDefinition, TreeState } from '../types';

interface InfoPanelProps {
  definition: TreeDefinition;
  state: TreeState;
  snapshot: Snapshot | null;
  selectedOrder: number | null;
  showHeight: boolean;
  onToggleHeight: () => void;
  onSelect: (order: number | null) => void;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

function flattenBinary(root: NodeDto | null): NodeDto[] {
  if (!root) return [];
  return [...flattenBinary(root.left), root, ...flattenBinary(root.right)];
}

function flattenMulti(root: NodeDto | null): NodeDto[] {
  if (!root) return [];
  const list: NodeDto[] = [root];
  for (const child of root.children ?? []) {
    list.push(...flattenMulti(child));
  }
  return list;
}

export function InfoPanel({
  definition, state, snapshot, selectedOrder, showHeight, onToggleHeight, onSelect,
}: InfoPanelProps) {
  const binaryNodes = definition.multiWay ? [] : flattenBinary(state.root).sort((a, b) => a.order - b.order);
  const multiNodes = definition.multiWay ? flattenMulti(state.root) : [];
  const selected = binaryNodes.find((node) => node.order === selectedOrder);

  return (
    <section className="panel info-panel">
      <div className="panel-title">
        <span>05 / ALGORITHM TELEMETRY</span>
        <span className="panel-title-rule" />
      </div>

      <div className="stats-grid">
        <div className="stat"><span>{definition.multiWay ? 'KEYS' : 'NODES'}</span><strong>{state.nodeCount}</strong></div>
        <div className="stat"><span>HEIGHT</span><strong>{state.height}</strong></div>
        <div className="stat"><span>ROOT</span><strong>{state.rootValue ?? '—'}</strong></div>
        <div className="stat">
          <span>{definition.multiWay ? 'SPLITS / MERGES' : definition.usesColors ? 'REBALANCES' : 'ROTATIONS'}</span>
          <strong className="red-text">{state.rotations}</strong>
        </div>
      </div>

      <div className="status-line">
        <span>CURRENT OPERATION</span>
        <strong>{snapshot ? `${snapshot.operation} / ${snapshot.phase.replaceAll('_', ' ')}` : 'IDLE'}</strong>
      </div>
      <div className="status-line">
        <span>{state.invariantLabel ?? 'TREE INVARIANT'}</span>
        <strong className={state.balanced ? 'ok-text' : 'red-text'}>
          {state.invariantStatus ?? (state.balanced ? 'BALANCED' : 'UNBALANCED')}
        </strong>
      </div>

      <label className="toggle-line">
        <input type="checkbox" checked={showHeight} onChange={onToggleHeight} />
        <span>SHOW HEIGHT INDICATORS</span>
      </label>

      {selected && (
        <div className="selected-node">
          <span>SELECTED NODE</span>
          <strong>VALUE {selected.value} · ORDER #{selected.order}</strong>
          <p>
            {definition.usesColors ? `COLOR ${selected.color ?? '—'} · ` : `BF ${signed(selected.balanceFactor)} · `}
            HEIGHT {selected.height} · LEFT {selected.left?.value ?? '—'} · RIGHT {selected.right?.value ?? '—'}
          </p>
        </div>
      )}

      {definition.multiWay ? (
        <>
          <div className="subhead">NODE BLOCKS <span>ORDER 3 · MAX 2 KEYS</span></div>
          <div className="bf-list">
            {multiNodes.length === 0 && <p className="muted">No blocks in tree.</p>}
            {multiNodes.map((block) => (
              <div key={block.id} className="bf-row">
                <span className="muted">{block.leaf ? 'LF' : 'IN'}</span>
                <span>[{block.keys.join(' | ')}]</span>
                <span className="muted">{block.keys.length}/2</span>
                <span className="muted">H{block.height}</span>
              </div>
            ))}
          </div>
        </>
      ) : (
        <>
          <div className="subhead">
            {definition.usesColors ? 'NODE COLORS' : 'BALANCE FACTORS'}
            <span>{definition.usesColors ? 'RED / BLACK' : 'BF = L − R'}</span>
          </div>
          <div className="bf-list">
            {binaryNodes.length === 0 && <p className="muted">No nodes in tree.</p>}
            {binaryNodes.map((node) => (
              <button
                key={node.order}
                className={`bf-row ${selectedOrder === node.order ? 'bf-selected' : ''}`}
                onClick={() => onSelect(selectedOrder === node.order ? null : node.order)}
                title={`Node ${node.value}, inserted #${node.order}`}
              >
                <span>#{node.order}</span>
                <span>{node.value}</span>
                {definition.usesColors ? (
                  <span className={node.color === 'RED' ? 'red-text' : ''}>{node.color}</span>
                ) : (
                  <span className={Math.abs(node.balanceFactor) > 1 ? 'red-text' : ''}>BF {signed(node.balanceFactor)}</span>
                )}
                <span className="muted">H{node.height}</span>
              </button>
            ))}
          </div>
        </>
      )}

      <div className="traversals">
        <div>
          <span>{definition.id === 'B_PLUS' ? 'LEAF SCAN (SORTED)' : 'INORDER'}</span>
          <p>{state.inorder.join(' · ') || '—'}</p>
        </div>
        <div><span>PREORDER</span><p>{state.preorder.join(' · ') || '—'}</p></div>
        <div><span>POSTORDER</span><p>{state.postorder.join(' · ') || '—'}</p></div>
      </div>
    </section>
  );
}
