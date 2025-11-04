from efficiency_core import compute_task_score, set_day_params

def compute_daily_efficiency(day_type, tasks):
    params = set_day_params(day_type)
    scores = []
    weighted_sum = 0
    weight_total = 0

    # Simple index counter instead of enumerate()
    for i in range(len(tasks)):
        t = tasks[i]
        planned_time = t.get("plannedHours", 0)
        achieved_time = t.get("achievedHours", 0)
        importance = t.get("importance", 0)
        quality = t.get("quality", 0)

        task_score = compute_task_score(
            planned_time, achieved_time, importance, quality, params
        )

        scores.append({
            "task_index": i + 1,
            "task_score": task_score
        })

        weighted_sum += task_score * importance
        weight_total += importance

    daily_efficiency = weighted_sum / weight_total if weight_total > 0 else 0

    return {
        "tasks": scores,
        "daily_efficiency": daily_efficiency
    }
