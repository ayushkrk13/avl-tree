import { useCallback, useEffect, useState } from 'react';
import { avlApi } from './api/avlApi';
import { AnimationControls } from './components/AnimationControls';
import { ExplanationPanel } from './components/ExplanationPanel';
import { Header } from './components/Header';
import { HistoryPanel } from './components/HistoryPanel';
import { InfoPanel } from './components/InfoPanel';
import { InputPanel } from './components/InputPanel';
import { LearningPanel } from './components/LearningPanel';
import { TreeCanvas } from './components/TreeCanvas';
import { useAnimationController } from './hooks/useAnimationController';
import type { OperationResult, RotationCase, TreeState } from './types';
import { randomValues } from './utils/input';

const EMPTY_STATE: TreeState = {
  root: null,
  nodeCount: 0,
  height: 0,
  rootValue: null,
  balanced: true,
  rotations: 0,
  inorder: [],
  preorder: [],
  postorder: [],
  insertionHistory: [],
  rotationHistory: [],
};

const PRESETS: Record<RotationCase, number[]> = {
  LL: [30, 20, 10],
  RR: [10, 20, 30],
  LR: [30, 10, 20],
  RL: [10, 30, 20],
};

export default function App() {
  const [state, setState] = useState<TreeState>(EMPTY_STATE);
  const [message, setMessage] = useState('Waiting for Java engine…');
  const [busy, setBusy] = useState(false);
  const [selectedOrder, setSelectedOrder] = useState<number | null>(null);
  const [showHeight, setShowHeight] = useState(false);
  const animation = useAnimationController();

  useEffect(() => {
    avlApi.state()
      .then((current) => {
        setState(current);
        setMessage('Engine online. Enter values or load a rotation example.');
      })
      .catch(() => setMessage('Engine offline. Start the Java backend on port 8080.'));
  }, []);

  const run = useCallback(async (operation: () => Promise<OperationResult>) => {
    setBusy(true);
    animation.stop();
    try {
      const result = await operation();
      setState(result.state);
      setMessage(result.message);
      setSelectedOrder(null);
      if (result.steps.length > 0) {
        animation.load(result);
      }
    } catch {
      setMessage('Cannot reach the Java backend. Start it with: mvn spring-boot:run');
    } finally {
      setBusy(false);
    }
  }, [animation]);

  return (
    <div className="app-shell">
      <Header animating={animation.playing || busy} busy={busy} onReset={() => run(avlApi.reset)} />

      <main className="workspace">
        <div className="column column-left">
          <InputPanel
            onInsert={(value) => run(() => avlApi.insert(value))}
            onInsertAll={(values) => run(() => avlApi.insertAll(values))}
            onDelete={(value) => run(() => avlApi.delete(value))}
            onRandom={() => run(() => avlApi.build(randomValues()))}
            onClear={() => run(avlApi.reset)}
            busy={busy}
            message={message}
          />
          <HistoryPanel state={state} snapshot={animation.current} />
        </div>

        <div className="column column-center">
          <TreeCanvas
            snapshot={animation.current}
            selectedOrder={selectedOrder}
            onSelect={setSelectedOrder}
            speed={animation.speed}
            showHeight={showHeight}
          />
          <AnimationControls
            index={animation.index}
            total={animation.steps.length}
            playing={animation.playing}
            speed={animation.speed}
            onPlayPause={animation.togglePlay}
            onPrevious={animation.previous}
            onNext={animation.next}
            onReplay={animation.replay}
            onSpeed={animation.setSpeed}
          />
          <ExplanationPanel
            snapshot={animation.current}
            steps={animation.steps}
            index={animation.index}
            onGoto={animation.goto}
          />
        </div>

        <div className="column column-right">
          <InfoPanel
            state={state}
            snapshot={animation.current}
            selectedOrder={selectedOrder}
            showHeight={showHeight}
            onToggleHeight={() => setShowHeight((value) => !value)}
            onSelect={setSelectedOrder}
          />
          <LearningPanel onExample={(type) => run(() => avlApi.build(PRESETS[type]))} busy={busy} />
        </div>
      </main>

      <footer className="site-footer">
        <span>AVL VISION // JAVA 17 ENGINE · SPRING BOOT REST · REACT + SVG</span>
        <span>BF = HEIGHT(LEFT) − HEIGHT(RIGHT)</span>
      </footer>
    </div>
  );
}
