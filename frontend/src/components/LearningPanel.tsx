import type { TreeDefinition, TreeExample } from '../types';

interface LearningPanelProps {
  definition: TreeDefinition;
  onExample: (example: TreeExample) => void;
  busy: boolean;
}

export function LearningPanel({ definition, onExample, busy }: LearningPanelProps) {
  return (
    <section className="panel learning-panel">
      <div className="panel-title">
        <span>07 / {definition.shortLabel} EXAMPLES</span>
        <span className="panel-title-rule" />
      </div>
      <p className="learning-intro">
        Load a curated sequence for <strong>{definition.name}</strong> and step through every decision from Java.
      </p>
      <div className="example-list">
        {definition.examples.map((example) => (
          <button
            key={`${definition.id}-${example.tag}-${example.title}`}
            className="example-card"
            onClick={() => onExample(example)}
            disabled={busy}
          >
            <span className="example-type">{example.tag}</span>
            <span className="example-body">
              <strong>{example.title}</strong>
              <span className="example-seq">{example.values.join(', ')}</span>
              <span className="example-note">{example.note}</span>
            </span>
            <span className="example-arrow">↗</span>
          </button>
        ))}
      </div>
    </section>
  );
}
