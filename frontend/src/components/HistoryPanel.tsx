import type { Snapshot, TreeDefinition, TreeState } from '../types';

interface HistoryPanelProps {
  definition: TreeDefinition;
  state: TreeState;
  snapshot: Snapshot | null;
}

export function HistoryPanel({ definition, state, snapshot }: HistoryPanelProps) {
  const activeOrder = snapshot?.insertedOrder;
  const logLabel = definition.multiWay
    ? 'SPLIT & MERGE LOG'
    : definition.usesColors
      ? 'RECOLOR & ROTATION LOG'
      : 'ROTATION HISTORY';

  return (
    <section className="panel history-panel">
      <div className="panel-title">
        <span>06 / INSERTION &amp; REBALANCE LOG</span>
        <span className="panel-title-rule" />
      </div>

      <div className="subhead">INSERTION HISTORY <span>PERMANENT ORDER</span></div>
      <div className="table-wrap">
        <table className="data-table">
          <thead>
            <tr><th>ORDER</th><th>VALUE</th><th>STATUS</th></tr>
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

      <div className="subhead">{logLabel} <span>{state.rotations} TOTAL</span></div>
      <div className="rotation-list">
        {state.rotationHistory.length === 0 && (
          <p className="muted">
            {definition.id === 'BST'
              ? 'Plain BST never performs rotations.'
              : 'No rebalancing actions yet.'}
          </p>
        )}
        {state.rotationHistory.map((rotation) => (
          <div key={rotation.number} className="rotation-row">
            <span className="rotation-number">{String(rotation.number).padStart(2, '0')}</span>
            <span className="type-badge type-badge-small">{rotation.type}</span>
            <span className="rotation-detail">
              {rotation.description}
              {!definition.multiWay && !definition.usesColors
                ? ` · BF ${rotation.balanceFactor > 0 ? '+' : ''}${rotation.balanceFactor} at ${rotation.unbalancedValue}`
                : ''}
            </span>
          </div>
        ))}
      </div>
    </section>
  );
}
