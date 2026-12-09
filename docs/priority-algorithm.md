# Priority algorithm

`PriorityCalculator` (`domain/PriorityCalculator.kt`) gives every task a score between 0 and 1.
The higher the score, the sooner the task should be done. It is pure Kotlin and takes a `Clock`,
so the same task and the same clock always give the same score.

```
hoursLeft  = hours between now and the due date
urgency    = 1 - clamp(hoursLeft / 336, 0, 1)      // 14-day window
importance = low 0.33 | medium 0.66 | high 1.0
pressure   = min(1, estimatedHours / hoursLeft)
score      = 0.5 * urgency + 0.3 * importance + 0.2 * pressure
```

Special cases:

- **Overdue** (due date reached): score is 1.0 and `overdue = true`.
- **No due date**: urgency and pressure are 0, so the score is `0.3 * importance`.
- Callers decide which tasks to rank (done tasks should be filtered out before).

The weights and the window are constants at the bottom of the file, easy to tune.

## Known simplification

`pressure` treats every hour until the deadline as available. It ignores sleep, other tasks and
the calendar; the planning feature can refine this later.
