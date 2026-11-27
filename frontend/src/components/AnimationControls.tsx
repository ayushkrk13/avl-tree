import type { Speed } from '../hooks/useAnimationController';

interface AnimationControlsProps {
  index: number;
  total: number;
  playing: boolean;
  speed: Speed;
  onPlayPause: () => void;
  onPrevious: () => void;
  onNext: () => void;
  onReplay: () => void;
  onSpeed: (speed: Speed) => void;
}

const SPEEDS: Speed[] = [0.5, 1, 1.5, 2];

export function AnimationControls({
  index, total, playing, speed, onPlayPause, onPrevious, onNext, onReplay, onSpeed,
}: AnimationControlsProps) {
  const progress = total > 1 ? (index / (total - 1)) * 100 : 0;
  const disabled = total === 0;

  return (
    <section className="panel controls-panel">
      <div className="panel-title">
        <span>03 / ANIMATION CONTROL</span>
        <span className="panel-title-rule" />
      </div>

      <div className="control-row">
        <button className="button button-ghost" onClick={onPrevious} disabled={disabled || index === 0} title="Previous step">◀ PREV</button>
        <button className="button button-primary control-main" onClick={onPlayPause} disabled={disabled}>
          {playing ? '❚❚ PAUSE' : '▶ PLAY'}
        </button>
        <button className="button button-ghost" onClick={onNext} disabled={disabled || index >= total - 1} title="Next step">NEXT ▶</button>
        <button className="button button-ghost" onClick={onReplay} disabled={disabled}>↻ REPLAY</button>
      </div>

      <div className="progress-track">
        <div className="progress-fill" style={{ width: `${progress}%` }} />
      </div>

      <div className="control-meta">
        <span>STEP {String(total === 0 ? 0 : index + 1).padStart(2, '0')} / {String(total).padStart(2, '0')}</span>
        <label className="speed-label" htmlFor="speed-select">SPEED</label>
        <select
          id="speed-select"
          className="select-input"
          value={speed}
          onChange={(event) => onSpeed(Number(event.target.value) as Speed)}
        >
          {SPEEDS.map((value) => (
            <option key={value} value={value}>{value}x</option>
          ))}
        </select>
      </div>
    </section>
  );
}
