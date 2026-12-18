// One canvas per visible surface. Keep the control usable if WebAssembly fails.
window.ssamCharacter = (canvas, root) => {
  let player, input, desired = 0, disposed = false;
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  const fallback = () => {
    if (!disposed) {
      canvas.hidden = true;
      canvas.parentElement.dataset.fallback = '쌤';
    }
  };
  function react(value,x=0,y=0) {
    if(input&&!reduced.matches)for(const control of player.stateMachineInputs("SSAM Reaction")||[]){
      if(control.name==="lookX")control.value=x;
      if(control.name==="lookY")control.value=y;
    }
    desired = value;
    if (input) input.value = reduced.matches ? 0 : value;
  }
  try {
    if (reduced.matches) fallback();
    else {
      rive.RuntimeLoader.setWasmUrl(root + 'rive.wasm');
      player = new rive.Rive({
        canvas, src:root + 'ssam-v5.riv', autoplay:true, stateMachines:'SSAM Reaction',
        onLoadError:fallback,
        onLoad() {
          if (disposed) return;
          input = player.stateMachineInputs('SSAM Reaction')?.find(i=>i.name==='reaction');
          if (!input) return fallback();
          player.resizeDrawingSurfaceToCanvas();
          react(desired);
        }
      });
    }
  } catch { fallback(); }
  return {react, dispose(){disposed=true;player?.cleanup()}};
};
