// 左右スワイプの検出

/**
 * @param {HTMLElement} el
 * @param {{ onLeft: () => void, onRight: () => void }} handlers
 */
export function onHorizontalSwipe(el, { onLeft, onRight }, { minDistance = 60, maxDuration = 800 } = {}) {
  let start = null;

  el.addEventListener('touchstart', e => {
    if (e.touches.length !== 1) { start = null; return; }
    const t = e.touches[0];
    start = { x: t.clientX, y: t.clientY, time: Date.now() };
  }, { passive: true });

  el.addEventListener('touchend', e => {
    if (!start) return;
    const t = e.changedTouches[0];
    const dx = t.clientX - start.x;
    const dy = t.clientY - start.y;
    const quick = Date.now() - start.time <= maxDuration;
    start = null;
    if (quick && Math.abs(dx) >= minDistance && Math.abs(dx) > Math.abs(dy) * 1.5) {
      (dx < 0 ? onLeft : onRight)();
    }
  }, { passive: true });
}
