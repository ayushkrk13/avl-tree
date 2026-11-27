# AVL VISION

From my learning issue to project i faced issue understanding AVL tree and took help of agents to make soo.
A small, interactive visualizer that shows how an AVL tree grows, balances, and rotates — one step at a time.

You type in numbers. Java does the real AVL work, then hands the browser a list of snapshots. React turns those snapshots into a smooth animation. Nothing about the tree logic is faked in the frontend.

## What you can do

- Insert one number or a whole sequence (`21, 26, 30, 9, 4, 14`)
- Watch all four rotations: **LL, RR, LR, RL**
- See exactly *which node* is being rotated and in which direction
- Step through every part of an insertion: BST placement, height updates, balance factors, imbalance, rotation, final tree
- Play, pause, go backwards, go forwards, replay, and change speed
- Delete nodes and keep the tree balanced
- See each node's permanent insertion number (`#1`, `#2`, …) even after rotations
- Load ready-made examples for each rotation case

## Run it locally

You need:

- **Java 17+**
- **Node 20+**

Maven is not required — a wrapper is included.

### 1. Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

On Windows:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

It starts on `http://localhost:8080`.

Already have the built jar? You can just run:

```bash
java -jar target/avl-vision-1.0.0.jar
```

### 2. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

### 3. Open the app

**http://localhost:5173**

Backend check: **http://localhost:8080/api/avl/health**

## Things to try

| Case | Type this | What happens |
| --- | --- | --- |
| LL | `30, 20, 10` | One right rotation at node 30 |
| RR | `10, 20, 30` | One left rotation at node 10 |
| LR | `30, 10, 20` | Left rotation at 10, then right rotation at 30 |
| RL | `10, 30, 20` | Right rotation at 30, then left rotation at 10 |
| Mixed | `21, 26, 30, 9, 4, 14` | Several rotations; insertion numbers stay attached |

The same four presets are one click away in the **ROTATION LAB** panel.

## How it's organized

```
backend/   Java AVL engine + Spring Boot REST API
frontend/  React + TypeScript + SVG animation
```

The Java side owns the tree. It records a snapshot after every meaningful step, including both halves of LR and RL rotations. The React side only draws those snapshots and animates between them.

Useful endpoints:

- `POST /api/avl/insert` — insert one value or append a list
- `POST /api/avl/delete` — delete a value
- `POST /api/avl/build` — clear and build from a list
- `GET /api/avl/state` — current tree
- `POST /api/avl/reset` — clear everything

## Run the tests

```bash
cd backend
./mvnw test          # Windows: .\mvnw.cmd test
```

```bash
cd frontend
npm run build
```

## A few ground rules

- Balance factor = `height(left) − height(right)`
- Duplicate values are ignored and do not get a new insertion number
- Rotations move nodes; they never renumber them
- Deleting a node with two children moves the successor's value **and** its insertion number together

Built with Java, Spring Boot, React, TypeScript, SVG, and a strict black / grey / red / white palette.
