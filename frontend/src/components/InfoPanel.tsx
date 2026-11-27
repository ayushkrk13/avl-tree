import type { NodeDto, Snapshot, TreeState } from '../types';

interface InfoPanelProps {
  state: TreeState;
  snapshot: Snapshot | null;
  selectedOrder: number | null;
  showHeight: boolean;
  onToggleHeight: () => void;
  onSelect: (order: number | null) => void;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

function flatten(root: NodeDto | null): NodeDto[] {
  if (!root) return [];
  return [...flatten(root.left), root, ...flatten(root.right)];
}

export function InfoPanel({ state, snapshot, selectedOrder, showHeight, onToggleHeight, onSelect }: InfoPanelProps) {
  const nodes = flatten(state.root).sort((a, b) => a.order - b.order);
  const selected = nodes.find((node) => node.order === selectedOrder);

  return (
    <section className="panel info-panel">
      <div className="panel-title">
        <span>05 / ALGORITHM TELEMETRY</span>
        <span className="panel-title-rule" />
      </div>

      <div className="stats-grid">
        <div className="stat"><span>NODES</span><strong>{state.nodeCount}</strong></div>
        <div className="stat"><span>HEIGHT</span><strong>{state.height}</strong></div>
        <div className="stat"><span>ROOT</span><strong>{state.rootValue ?? '—'}</strong></div>
        <div className="stat"><span>ROTATIONS</span><strong className="red-text">{state.rotations}</strong></div>
      </div>

      <div className="status-line">
        <span>CURRENT OPERATION</span>
        <strong>{snapshot ? `${snapshot.operation} / ${snapshot.phase.replaceAll('_', ' ')}` : 'IDLE'}</strong>
      </div>
      <div className="status-line">
        <span>AVL INVARIANT</span>
        <strong className={state.balanced ? 'ok-text' : 'red-text'}>{state.balanced ? 'BALANCED' : 'UNBALANCED'}</strong>
      </div>

      <label className="toggle-line">
        <input type="checkbox" checked={showHeight} onChange={onToggleHeight} />
        <span>SHOW HEIGHT INDICATORS</span>
      </label>

      {selected && (
        <div className="selected-node">
          <span>SELECTED NODE</span>
          <strong>VALUE {selected.value} · ORDER #{selected.order}</strong>
          <p>BF {signed(selected.balanceFactor)} · HEIGHT {selected.height} · LEFT {selected.left?.value ?? '—'} · RIGHT {selected.right?.value ?? '—'}</p>
        </div>
      )}

      <div className="subhead">BALANCE FACTORS <span>BF = L − R</span></div>
      <div className="bf-list">
        {nodes.length === 0 && <p className="muted">No nodes in tree.</p>}
        {nodes.map((node) => (
          <button
            key={node.order}
            className={`bf-row ${selectedOrder === node.order ? 'bf-selected' : ''}`}
            onClick={() => onSelect(selectedOrder === node.order ? null : node.order)}
            title={`Node ${node.value}, inserted #${node.order}`}
          >
            <span>#{node.order}</span>
            <span>{node.value}</span>
            <span className={Math.abs(node.balanceFactor) > 1 ? 'red-text' : ''}>BF {signed(node.balanceFactor)}</span>
            <span className="muted">H{node.height}</span>
          </button>
        ))}
      </div>

      <div className="traversals">
        <div><span>INORDER</span><p>{state.inorder.join(' · ') || '—'}</p></div>
        <div><span>PREORDER</span><p>{state.preorder.join(' · ') || '—'}</p></div>
        <div><span>POSTORDER</span><p>{state.postorder.join(' · ') || '—'}</p></div>
      </div>
    </section>
  );
}
