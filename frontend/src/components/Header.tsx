import type { TreeDefinition } from '../types';

interface HeaderProps {
  definition: TreeDefinition;
  animating: boolean;
  onReset: () => void;
  busy: boolean;
}

export function Header({ definition, animating, onReset, busy }: HeaderProps) {
  return (
    <header className="site-header">
      <div className="brand">
        <span className="brand-mark" aria-hidden="true" />
        <div>
          <h1>TREE <span>VISION</span></h1>
          <p>INTERACTIVE {definition.shortLabel} FORMATION &amp; ALGORITHM VISUALIZER</p>
        </div>
      </div>
      <div className="header-actions">
        <div className={`status ${animating ? 'status-live' : ''}`}>
          <span className="status-dot" />
          {animating ? 'ANIMATING' : 'READY'}
        </div>
        <button className="button button-ghost" onClick={onReset} disabled={busy}>
          RESET
        </button>
      </div>
    </header>
  );
}
