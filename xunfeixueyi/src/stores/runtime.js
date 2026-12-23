const runtimeState = {
  lastActiveAt: Date.now(),
  lastResumeAt: Date.now()
}

export function markActive(now = Date.now()) {
  runtimeState.lastActiveAt = now
}

export function updateResumeTime(now = Date.now()) {
  runtimeState.lastResumeAt = now
}

export function shouldRefresh(staleTime, now = Date.now()) {
  return now - runtimeState.lastActiveAt > staleTime
}

export function getRuntimeState() {
  return { ...runtimeState }
}
