import type { NodeDto, Snapshot, TreeDefinition } from '../types';

interface ExplanationPanelProps {
  definition: TreeDefinition;
  snapshot: Snapshot | null;
  steps: Snapshot[];
  index: number;
  onGoto: (index: number) => void;
}

const signed = (value: number) => (value > 0 ? `+${value}` : `${value}`);

function flattenBinary(root: NodeDto | null): NodeDto[] {
  if (!root) return [];
  return [...flattenBinary(root.left), root, ...flattenBinary(root.right)];
}

function flattenSortedValues(root: NodeDto | null, multiWay: boolean): number[] {
  if (!root) return [];
  if (!multiWay) {
    return flattenBinary(root).map((node) => node.value);
  }
  const leaves: number[] = [];
  const collect = (node: NodeDto) => {
    const children = node.children ?? [];
    if (children.length === 0) {
      leaves.push(...(node.keys ?? []));
      return;
    }
    for (let i = 0; i < children.length; i++) {
      collect(children[i]);
      if (i < (node.keys?.length ?? 0) && !(node.keyOrders?.[i] === -1)) {
        leaves.push(node.keys[i]);
      }
    }
  };
  collect(root);
  return leaves;
}

const solutionFor: Record<string, string> = {
  LL: 'Right Rotation',
  RR: 'Left Rotation',
  LR: 'Left Rotation → Right Rotation',
  RL: 'Right Rotation → Left Rotation',
  RECOLOR: 'Recolor Parent, Uncle & Grandparent',
  SPLIT: 'Split Overflowing Node & Promote / Copy Up',
  BORROW: 'Borrow Key from Sibling via Parent',
  MERGE: 'Merge Sibling Nodes with Parent Separator',
};

export function ExplanationPanel({ definition, snapshot, steps, index, onGoto }: ExplanationPanelProps) {
  const nodes = definition.multiWay ? [] : flattenBinary(snapshot?.root ?? null);
  const byOrder = new Map(nodes.map((node) => [node.order, node]));
  const unbalanced = snapshot?.unbalancedOrder != null ? byOrder.get(snapshot.unbalancedOrder) : undefined;
  const target = snapshot?.rotationTargetOrder != null ? byOrder.get(snapshot.rotationTargetOrder) : undefined;
  const moving = (snapshot?.highlightedOrders ?? [])
    .map((order) => byOrder.get(order))
    .filter((node): node is NodeDto => Boolean(node));
  const finalTree = steps.length > 0
    ? flattenSortedValues(steps[steps.length - 1].root, definition.multiWay)
    : [];

  return (
    <section className="panel explanation-panel">
      <div className="panel-title">
        <span>04 / STEP EXPLAINER</span>
        <span className="panel-title-rule" />
      </div>

      <div className="explanation-head">
        <div>
          <span className="eyebrow">{snapshot?.phase.replaceAll('_', ' ') ?? 'AWAITING OPERATION'}</span>
          <h2>{snapshot?.title ?? `INSERT VALUES INTO ${definition.shortLabel}`}</h2>
        </div>
        {snapshot?.rotationType && (
          <span className="type-badge">{snapshot.rotationType}{snapshot.rotationStep ? ` · ${snapshot.rotationStep}` : ''}</span>
        )}
      </div>

      <p className="explanation-text">
        {snapshot?.explanation ?? 'Each operation is recorded by the Java engine as a sequence of steps. Use PLAY or NEXT to walk through them.'}
      </p>

      {snapshot?.rotationType && (
        <div className="explain-grid">
          {!definition.multiWay && (
            <>
              <div>
                <span>{definition.usesColors ? 'AFFECTED SUBTREE' : 'UNBALANCED NODE'}</span>
                <strong>{unbalanced ? `${unbalanced.value}  #${unbalanced.order}` : '—'}</strong>
              </div>
              <div>
                <span>ACTION AT NODE</span>
                <strong className="red-text">
                  {target ? `${target.value} #${target.order}` : '—'} · {snapshot.rotationDirection ?? snapshot.rotationType}
                </strong>
              </div>
              {!definition.usesColors && (
                <div>
                  <span>BALANCE FACTOR</span>
                  <strong className="red-text">{unbalanced ? signed(unbalanced.balanceFactor) : '—'}</strong>
                </div>
              )}
              <div>
                <span>NODES INVOLVED</span>
                <strong>{moving.length ? moving.map((node) => `${node.value} #${node.order}`).join('  ·  ') : '—'}</strong>
              </div>
            </>
          )}
          <div>
            <span>MECHANISM</span>
            <strong>{solutionFor[snapshot.rotationType] ?? snapshot.rotationType}</strong>
          </div>
        </div>
      )}

      {finalTree.length > 0 && (
        <p className="final-tree">
          FINAL {definition.id === 'B_PLUS' ? 'LEAF SCAN' : 'SORTED ORDER'}: {finalTree.join(' · ')}
        </p>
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
