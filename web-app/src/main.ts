import './styles/main.css';
import tokens from '../../design-tokens/tokens.json';
import init, {
  get_engine_version,
  get_initial_draft_status_json
} from './wasm/mlbb_core';

interface DraftStatus {
  active: boolean;
  slots_filled: number;
}

async function bootstrap(): Promise<void> {
  const app = document.querySelector<HTMLDivElement>('#app');
  if (!app) {
    return;
  }

  let version = 'unavailable';
  let status: DraftStatus = { active: false, slots_filled: 0 };
  let wasmLoaded = false;
  let errorMessage = '';

  try {
    await init();
    version = get_engine_version();
    status = JSON.parse(get_initial_draft_status_json()) as DraftStatus;
    wasmLoaded = true;
  } catch (err) {
    errorMessage = err instanceof Error ? err.message : String(err);
  }

  const swatches = [
    { label: 'Crimson', hex: tokens.colors.accent.crimson },
    { label: 'Electric Blue', hex: tokens.colors.accent.electricBlue },
    { label: 'Synergy', hex: tokens.colors.semantic.synergy },
    { label: 'Warning', hex: tokens.colors.semantic.warning }
  ];

  app.innerHTML = `
    <main class="min-h-screen flex items-center justify-center p-6">
      <section class="w-full max-w-xl bg-tactical-panel border border-tactical-border p-6 tactical-chamfer">
        <div class="flex items-center justify-between gap-3 mb-4">
          <span class="px-2 py-1 text-[11px] font-mono font-bold uppercase tracking-wider bg-tactical-crimson text-tactical-textHigh rounded-sm">
            Phase 0 // WASM Gate
          </span>
          <span class="px-2 py-1 text-[11px] font-mono font-bold uppercase rounded-sm ${
            wasmLoaded ? 'bg-tactical-synergy/20 text-tactical-synergy' : 'bg-tactical-warning/20 text-tactical-warning'
          }">
            ${wasmLoaded ? 'WASM READY' : 'WASM ERROR'}
          </span>
        </div>

        <h1 class="text-lg font-bold tracking-tight text-tactical-textHigh">
          MLBB Draft Assistant
        </h1>
        <p class="mt-1 text-xs text-tactical-textMuted">
          Single Rust Core compiled to WebAssembly with shared Tactical Esports tokens.
        </p>

        <div class="mt-5 grid grid-cols-1 sm:grid-cols-2 gap-3 font-mono text-xs">
          <div class="bg-tactical-surface border border-tactical-border p-3 rounded-sm">
            <div class="text-tactical-textMuted uppercase text-[10px]">Engine Version</div>
            <div class="mt-1 text-sm text-tactical-blueBright font-semibold">
              Engine Version: ${version}
            </div>
          </div>
          <div class="bg-tactical-surface border border-tactical-border p-3 rounded-sm">
            <div class="text-tactical-textMuted uppercase text-[10px]">Initial Draft Status</div>
            <div class="mt-1 text-sm text-tactical-textHigh font-semibold">
              Active: ${status.active} | Slots: ${status.slots_filled}
            </div>
          </div>
        </div>

        ${
          errorMessage
            ? `<pre class="mt-4 p-3 bg-tactical-surface border border-tactical-crimson text-tactical-crimson text-[11px] font-mono overflow-x-auto">${errorMessage}</pre>`
            : ''
        }

        <div class="mt-5 pt-4 border-t border-tactical-border">
          <div class="text-[10px] font-mono uppercase text-tactical-textMuted mb-2">
            Design Tokens (${tokens.version})
          </div>
          <div class="flex flex-wrap gap-2">
            ${swatches
              .map(
                (s) => `
              <div class="flex items-center gap-2 px-2 py-1 bg-tactical-surface border border-tactical-border rounded-sm text-[11px] font-mono">
                <span class="inline-block w-3 h-3 rounded-sm" style="background:${s.hex}"></span>
                <span>${s.label}</span>
              </div>`
              )
              .join('')}
          </div>
        </div>
      </section>
    </main>
  `;
}

void bootstrap();
