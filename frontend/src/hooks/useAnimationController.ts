import { useCallback, useEffect, useRef, useState } from 'react';
import type { OperationResult, Snapshot } from '../types';

export type Speed = 0.5 | 1 | 1.5 | 2;

const BASE_DELAY = 1050;

/** Manual step-through + timed playback over backend snapshots. */
export function useAnimationController() {
  const [steps, setSteps] = useState<Snapshot[]>([]);
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState<Speed>(1);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  const clearTimer = useCallback(() => {
    if (timer.current !== null) {
      clearTimeout(timer.current);
      timer.current = null;
    }
  }, []);

  const load = useCallback((result: OperationResult) => {
    clearTimer();
    setSteps(result.steps);
    setIndex(0);
    setPlaying(result.steps.length > 1);
  }, [clearTimer]);

  useEffect(() => {
    if (!playing || steps.length === 0) return;
    if (index >= steps.length - 1) {
      setPlaying(false);
      return;
    }
    timer.current = setTimeout(() => {
      setIndex((current) => Math.min(current + 1, steps.length - 1));
    }, BASE_DELAY / speed);
    return clearTimer;
  }, [playing, index, speed, steps.length, clearTimer]);

  const next = useCallback(() => {
    clearTimer();
    setPlaying(false);
    setIndex((current) => Math.min(current + 1, steps.length - 1));
  }, [clearTimer, steps.length]);

  const previous = useCallback(() => {
    clearTimer();
    setPlaying(false);
    setIndex((current) => Math.max(current - 1, 0));
  }, [clearTimer]);

  const goto = useCallback((target: number) => {
    clearTimer();
    setPlaying(false);
    setIndex(Math.max(0, Math.min(target, steps.length - 1)));
  }, [clearTimer, steps.length]);

  const togglePlay = useCallback(() => {
    if (steps.length < 2) return;
    if (index >= steps.length - 1) {
      setIndex(0);
      setPlaying(true);
    } else {
      setPlaying((value) => !value);
    }
  }, [steps.length, index]);

  const replay = useCallback(() => {
    if (steps.length === 0) return;
    clearTimer();
    setIndex(0);
    setPlaying(true);
  }, [clearTimer, steps.length]);

  const stop = useCallback(() => {
    clearTimer();
    setPlaying(false);
  }, [clearTimer]);

  return {
    steps,
    index,
    current: steps[index] ?? null,
    playing,
    speed,
    setSpeed,
    load,
    next,
    previous,
    goto,
    togglePlay,
    replay,
    stop,
  };
}
