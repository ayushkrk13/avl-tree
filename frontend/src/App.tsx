import { useCallback, useEffect, useState } from 'react';
import { treeApi } from './api/avlApi';
import { AnimationControls } from './components/AnimationControls';
import { ExplanationPanel } from './components/ExplanationPanel';
import { Header } from './components/Header';
import { HistoryPanel } from './components/HistoryPanel';
import { InfoPanel } from './components/InfoPanel';
import { InputPanel } from './components/InputPanel';
import { LearningPanel } from './components/LearningPanel';
import { TreeCanvas } from './components/TreeCanvas';
import { TreeDefinitionBanner } from './components/TreeDefinitionBanner';
import { TreeSelector } from './components/TreeSelector';
import { FALLBACK_CATALOG, findDefinition } from './data/treeCatalog';
import { useAnimationController } from './hooks/useAnimationController';
import type { OperationResult, TreeDefinition, TreeState, TreeType } from './types';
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

export default function App() {
  const [catalog, setCatalog] = useState<TreeDefinition[]>(FALLBACK_CATALOG);
  const [activeType, setActiveType] = useState<TreeType>('AVL');
  const [state, setState] = useState<TreeState>(EMPTY_STATE);
  const [message, setMessage] = useState('Waiting for Java engine…');
  const [busy, setBusy] = useState(false);
  const [selectedOrder, setSelectedOrder] = useState<number | null>(null);
  const [showHeight, setShowHeight] = useState(false);
  const animation = useAnimationController();

  const activeDefinition = findDefinition(catalog, activeType);

  useEffect(() => {
    treeApi.catalog()
      .then((items) => {
        if (items.length > 0) setCatalog(items);
      })
      .catch(() => {
        // Fallback catalog remains active when backend is offline.
      });
  }, []);

  useEffect(() => {
    let cancelled = false;
    animation.stop();
    setSelectedOrder(null);
    treeApi.state(activeType)
      .then((current) => {
        if (cancelled) return;
        setState(current);
        if (current.root) {
          animation.load({
            success: true,
            message: `${activeDefinition.name} loaded.`,
            state: current,
            steps: [
              {
                index: 0,
                operation: 'BUILD',
                phase: 'READY',
                title: `${activeDefinition.shortLabel} CURRENT STATE`,
                explanation: `Showing the active ${activeDefinition.name} (${current.nodeCount} keys). Insert more values or load an example.`,
                rotationType: null,
                rotationStep: null,
                rotationTargetOrder: null,
                rotationDirection: null,
                root: current.root,
                highlightedOrders: [],
                insertedOrder: null,
                unbalancedOrder: null,
                rotationsSoFar: current.rotations,
              },
            ],
          });
        } else {
          animation.load({ success: true, message: '', state: current, steps: [] });
        }
        setMessage(`${activeDefinition.name} ready. Enter values or load an example.`);
      })
      .catch(() => {
        if (!cancelled) {
          setState(EMPTY_STATE);
          setMessage('Engine offline. Start the Java backend on port 8080.');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [activeType]); // eslint-disable-line react-hooks/exhaustive-deps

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
      <Header
        definition={activeDefinition}
        animating={animation.playing || busy}
        busy={busy}
        onReset={() => run(() => treeApi.reset(activeType))}
      />

      <TreeSelector
        catalog={catalog}
        activeType={activeType}
        onSelect={setActiveType}
        busy={busy}
      />

      <TreeDefinitionBanner definition={activeDefinition} />

      <main className="workspace">
        <div className="column column-left">
          <InputPanel
            onInsert={(value) => run(() => treeApi.insert(activeType, value))}
            onInsertAll={(values) => run(() => treeApi.insertAll(activeType, values))}
            onDelete={(value) => run(() => treeApi.delete(activeType, value))}
            onRandom={() => run(() => treeApi.build(activeType, randomValues()))}
            onClear={() => run(() => treeApi.reset(activeType))}
            busy={busy}
            message={message}
          />
          <HistoryPanel definition={activeDefinition} state={state} snapshot={animation.current} />
        </div>

        <div className="column column-center">
          <TreeCanvas
            definition={activeDefinition}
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
            definition={activeDefinition}
            snapshot={animation.current}
            steps={animation.steps}
            index={animation.index}
            onGoto={animation.goto}
          />
        </div>

        <div className="column column-right">
          <InfoPanel
            definition={activeDefinition}
            state={state}
            snapshot={animation.current}
            selectedOrder={selectedOrder}
            showHeight={showHeight}
            onToggleHeight={() => setShowHeight((value) => !value)}
            onSelect={setSelectedOrder}
          />
          <LearningPanel
            definition={activeDefinition}
            onExample={(example) => run(() => treeApi.build(activeType, example.values))}
            busy={busy}
          />
        </div>
      </main>

      <footer className="site-footer">
        <span>TREE VISION // JAVA 17 ENGINE · SPRING BOOT REST · REACT + SVG</span>
        <span>AVL · BST · RED-BLACK · B-TREE · B+ TREE</span>
      </footer>
    </div>
  );
}
