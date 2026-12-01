import type { TreeDefinition, TreeType } from '../types';

interface TreeSelectorProps {
  catalog: TreeDefinition[];
  activeType: TreeType;
  onSelect: (type: TreeType) => void;
  busy: boolean;
}

export function TreeSelector({ catalog, activeType, onSelect, busy }: TreeSelectorProps) {
  return (
    <section className="tree-selector" aria-label="Choose tree formation type">
      <div className="tree-selector-label">
        <span>TREE FORMATION</span>
      </div>
      <div className="tree-tabs" role="tablist">
        {catalog.map((item) => {
          const active = item.id === activeType;
          return (
            <button
              key={item.id}
              type="button"
              role="tab"
              aria-selected={active}
              className={`tree-tab ${active ? 'tree-tab-active' : ''}`}
              onClick={() => onSelect(item.id)}
              disabled={busy}
            >
              <strong>{item.shortLabel}</strong>
              <span>{item.tagline}</span>
            </button>
          );
        })}
      </div>
    </section>
  );
}
