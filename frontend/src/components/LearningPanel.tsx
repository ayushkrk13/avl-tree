import type { RotationCase } from '../types';

interface LearningPanelProps {
  onExample: (type: RotationCase) => void;
  busy: boolean;
}

const EXAMPLES: { type: RotationCase; sequence: string; solution: string; note: string }[] = [
  { type: 'LL', sequence: '30, 20, 10', solution: 'Right Rotation', note: 'Insertion in left subtree of left child.' },
  { type: 'RR', sequence: '10, 20, 30', solution: 'Left Rotation', note: 'Insertion in right subtree of right child.' },
  { type: 'LR', sequence: '30, 10, 20', solution: 'Left → Right', note: 'Two rotations, captured separately.' },
  { type: 'RL', sequence: '10, 30, 20', solution: 'Right → Left', note: 'Two rotations, captured separately.' },
];

export function LearningPanel({ onExample, busy }: LearningPanelProps) {
  return (
    <section className="panel learning-panel">
      <div className="panel-title">
        <span>07 / ROTATION LAB</span>
        <span className="panel-title-rule" />
      </div>
      <p className="learning-intro">Load a preset sequence and step through the exact Java decisions.</p>
      <div className="example-list">
        {EXAMPLES.map((example) => (
          <button
            key={example.type}
            className="example-card"
            onClick={() => onExample(example.type)}
            disabled={busy}
          >
            <span className="example-type">{example.type}</span>
            <span className="example-body">
              <strong>{example.solution}</strong>
              <span className="example-seq">{example.sequence}</span>
              <span className="example-note">{example.note}</span>
            </span>
            <span className="example-arrow">↗</span>
          </button>
        ))}
      </div>
    </section>
  );
}
