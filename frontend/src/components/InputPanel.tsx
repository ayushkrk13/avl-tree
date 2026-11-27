import { useState } from 'react';
import { parseInput } from '../utils/input';

interface InputPanelProps {
  onInsert: (value: number) => void;
  onInsertAll: (values: number[]) => void;
  onDelete: (value: number) => void;
  onRandom: () => void;
  onClear: () => void;
  busy: boolean;
  message: string;
}

export function InputPanel({ onInsert, onInsertAll, onDelete, onRandom, onClear, busy, message }: InputPanelProps) {
  const [raw, setRaw] = useState('');
  const [error, setError] = useState<string | null>(null);

  const single = (): number | null => {
    const parsed = parseInput(raw);
    if (parsed.error || parsed.values.length !== 1) {
      setError(parsed.error ?? 'Enter exactly one integer for this action.');
      return null;
    }
    setError(null);
    return parsed.values[0];
  };

  const insert = () => {
    const value = single();
    if (value !== null) {
      onInsert(value);
      setRaw('');
    }
  };

  const insertAll = () => {
    const parsed = parseInput(raw);
    if (parsed.error || parsed.values.length === 0) {
      setError(parsed.error ?? 'Enter at least one integer.');
      return;
    }
    setError(null);
    onInsertAll(parsed.values);
    setRaw('');
  };

  const remove = () => {
    const value = single();
    if (value !== null) {
      onDelete(value);
      setRaw('');
    }
  };

  return (
    <section className="panel">
      <div className="panel-title">
        <span>01 / NODE INPUT</span>
        <span className="panel-title-rule" />
      </div>

      <label className="field-label" htmlFor="node-input">VALUES</label>
      <input
        id="node-input"
        className="text-input"
        type="text"
        inputMode="numeric"
        autoComplete="off"
        placeholder="21, 26, 30, 9, 4, 14"
        value={raw}
        onChange={(event) => {
          setRaw(event.target.value);
          setError(null);
        }}
        onKeyDown={(event) => {
          if (event.key === 'Enter') insert();
        }}
        disabled={busy}
      />

      {error && <p className="input-message input-error">{error}</p>}
      {!error && message && <p className="input-message">{message}</p>}

      <div className="button-grid">
        <button className="button button-primary" onClick={insert} disabled={busy}>INSERT</button>
        <button className="button" onClick={insertAll} disabled={busy}>INSERT ALL</button>
        <button className="button" onClick={remove} disabled={busy}>DELETE</button>
        <button className="button button-ghost" onClick={onRandom} disabled={busy}>RANDOM TREE</button>
        <button className="button button-ghost button-wide" onClick={onClear} disabled={busy}>CLEAR TREE</button>
      </div>

      <p className="hint">Comma or space separated integers. Duplicates are ignored and keep their original order label.</p>
    </section>
  );
}
