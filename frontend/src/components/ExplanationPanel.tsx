import type { NodeDto, Snapshot } from '../types';

interface ExplanationPanelProps {
  snapshot: Snapshot | null;
  steps: Snapshot[];
  index: number;
  onGoto: (index: number) => void;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

function flatten(root: NodeDto | null): NodeDto[] {
  if (!root) return [];
  return [...flatten(root.left), root, ...flatten(root.right)];
}

const solutionFor: Record<string, string> = {
  LL: 'Right Rotation',
  RR: 'Left Rotation',
  LR: 'Left Rotation → Right Rotation',
  RL: 'Right Rotation → Left Rotation',
};

export function ExplanationPanel({ snapshot, steps, index, onGoto }: ExplanationPanelProps) {
  const nodes = flatten(snapshot?.root ?? null);
  const byOrder = new Map(nodes.map((node) => [node.order, node]));
  const unbalanced = snapshot?.unbalancedOrder != null ? byOrder.get(snapshot.unbalancedOrder) : undefined;
  const target = snapshot?.rotationTargetOrder != null ? byOrder.get(snapshot.rotationTargetOrder) : undefined;
  const moving = (snapshot?.highlightedOrders ?? [])
    .map((order) => byOrder.get(order))
    .filter((node): node is NodeDto => Boolean(node));
  const finalTree = steps.length > 0 ? flatten(steps[steps.length - 1].root).map((node) => node.value) : [];

  return (
    <section className="panel explanation-panel">
      <div className="panel-title">
        <span>04 / ROTATION EXPLAINER</span>
        <span className="panel-title-rule" />
      </div>

      <div className="explanation-head">
        <div>
          <span className="eyebrow">{snapshot?.phase.replaceAll('_', ' ') ?? 'AWAITING OPERATION'}</span>
          <h2>{snapshot?.title ?? 'INSERT A NODE TO BEGIN'}</h2>
        </div>
        {snapshot?.rotationType && (
          <span className="type-badge">{snapshot.rotationType}{snapshot.rotationStep ? ` · ${snapshot.rotationStep}` : ''}</span>
        )}
      </div>

      <p className="explanation-text">
        {snapshot?.explanation ?? 'Each insertion is recorded by the Java engine as a sequence of steps. Use PLAY or NEXT to walk through them.'}
      </p>

      {snapshot?.rotationType && (
        <div className="explain-grid">
          <div>
            <span>UNBALANCED NODE</span>
            <strong>{unbalanced ? `${unbalanced.value}  #${unbalanced.order}` : '—'}</strong>
          </div>
          <div>
            <span>ROTATION AT NODE</span>
            <strong className="red-text">
              {target ? `${target.value} #${target.order}` : '—'} · {snapshot.rotationDirection}
            </strong>
          </div>
          <div>
            <span>BALANCE FACTOR</span>
            <strong className="red-text">{unbalanced ? signed(unbalanced.balanceFactor) : '—'}</strong>
          </div>
          <div>
            <span>NODES MOVING</span>
            <strong>{moving.length ? moving.map((node) => `${node.value} #${node.order}`).join('  ·  ') : '—'}</strong>
          </div>
          <div>
            <span>SOLUTION</span>
            <strong>{solutionFor[snapshot.rotationType]}</strong>
          </div>
        </div>
      )}

      {finalTree.length > 0 && (
        <p className="final-tree">FINAL BALANCED TREE (INORDER): {finalTree.join(' · ')}</p>
      )}

      <div className="timeline">
        {steps.map((step, stepIndex) => (
          <button
            key={step.index}
            className={`timeline-row ${stepIndex === index ? 'timeline-active' : ''}`}
            onClick={() => onGoto(stepIndex)}
          >
            <span className="timeline-index">{String(stepIndex + 1).padStart(2, '0')}</span>
            <span className="timeline-title">{step.title}</span>
            {step.rotationType && <span className="timeline-tag">{step.rotationType}</span>}
          </button>
        ))}
      </div>
    </section>
  );
}
