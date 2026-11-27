import type { Snapshot, TreeState } from '../types';

interface HistoryPanelProps {
  state: TreeState;
  snapshot: Snapshot | null;
}

export function HistoryPanel({ state, snapshot }: HistoryPanelProps) {
  const activeOrder = snapshot?.insertedOrder;

  return (
    <section className="panel history-panel">
      <div className="panel-title">
        <span>06 / INSERTION &amp; ROTATION LOG</span>
        <span className="panel-title-rule" />
      </div>

      <div className="subhead">INSERTION HISTORY <span>PERMANENT ORDER</span></div>
      <div className="table-wrap">
        <table className="data-table">
          <thead>
            <tr><th>ORDER</th><th>NODE</th><th>OPERATION</th></tr>
          </thead>
          <tbody>
            {state.insertionHistory.length === 0 && (
              <tr><td colSpan={3} className="muted">No insertions yet.</td></tr>
            )}
            {state.insertionHistory.map((record) => (
              <tr key={record.order} className={activeOrder === record.order ? 'row-active' : ''}>
                <td>#{record.order}</td>
                <td>{record.value}</td>
                <td className={record.active ? '' : 'muted'}>{record.active ? 'Inserted' : 'Deleted'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="subhead">ROTATION HISTORY <span>{state.rotations} TOTAL</span></div>
      <div className="rotation-list">
        {state.rotationHistory.length === 0 && <p className="muted">No rotations performed.</p>}
        {state.rotationHistory.map((rotation) => (
          <div key={rotation.number} className="rotation-row">
            <span className="rotation-number">{String(rotation.number).padStart(2, '0')}</span>
            <span className="type-badge type-badge-small">{rotation.type}</span>
            <span className="rotation-detail">
              {rotation.description} · BF {rotation.balanceFactor > 0 ? '+' : ''}{rotation.balanceFactor} at {rotation.unbalancedValue}
            </span>
          </div>
        ))}
      </div>
    </section>
  );
}
