import { useState } from 'react';
import type { TreeDefinition } from '../types';

interface TreeDefinitionBannerProps {
  definition: TreeDefinition;
}

export function TreeDefinitionBanner({ definition }: TreeDefinitionBannerProps) {
  const [expanded, setExpanded] = useState(true);

  return (
    <section className="panel definition-panel">
      <div className="panel-title">
        <span>00 / TREE DEFINITION &amp; RULES</span>
        <span className="panel-title-rule" />
        <button
          type="button"
          className="definition-toggle"
          onClick={() => setExpanded((value) => !value)}
        >
          {expanded ? 'HIDE GUIDE' : 'SHOW GUIDE'}
        </button>
      </div>

      <div className="definition-head">
        <div>
          <h2>{definition.name.toUpperCase()}</h2>
          <p className="definition-summary">{definition.definition}</p>
        </div>
        <div className="complexity-grid">
          <div className="complexity-chip">
            <span>SEARCH</span>
            <strong>{definition.searchComplexity}</strong>
          </div>
          <div className="complexity-chip">
            <span>INSERT</span>
            <strong>{definition.insertComplexity}</strong>
          </div>
          <div className="complexity-chip">
            <span>DELETE</span>
            <strong>{definition.deleteComplexity}</strong>
          </div>
        </div>
      </div>

      {expanded && (
        <div className="definition-details">
          <div className="definition-rules">
            <span className="eyebrow">FORMATION RULES</span>
            <ul>
              {definition.rules.map((rule) => (
                <li key={rule}>{rule}</li>
              ))}
            </ul>
          </div>
          <div className="definition-use">
            <span className="eyebrow">BEST FOR</span>
            <p>{definition.bestFor}</p>
          </div>
        </div>
      )}
    </section>
  );
}
