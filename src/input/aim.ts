import { clamp, type Vec } from '../core/vec';

export interface AimInput {
  angle: number;
  power: number;
}

/** Distance de tirage (pixels CSS) pour la pleine puissance. */
export const FULL_PULL = 150;
const DEAD_ZONE = 10;

/**
 * Visée « fronde » : on pose le doigt n'importe où, on tire vers l'arrière,
 * la balle part à l'opposé. Clavier : flèches pour viser/doser, Espace pour frapper.
 */
export class AimController {
  private start: Vec | null = null;
  private pointerId: number | null = null;
  aim: AimInput | null = null;
  /** Visée clavier gardée entre deux coups. */
  private keyAim: AimInput = { angle: -Math.PI / 2, power: 0.45 };
  private keys = new Set<string>();
  enabled = false;
  onShoot: (a: AimInput) => void = () => {};
  onAimStart: () => void = () => {};

  constructor(private readonly el: HTMLElement) {
    el.addEventListener('pointerdown', this.down);
    el.addEventListener('pointermove', this.move);
    el.addEventListener('pointerup', this.up);
    el.addEventListener('pointercancel', this.cancel);
    window.addEventListener('keydown', this.keydown);
    window.addEventListener('keyup', this.keyup);
  }

  dispose(): void {
    this.el.removeEventListener('pointerdown', this.down);
    this.el.removeEventListener('pointermove', this.move);
    this.el.removeEventListener('pointerup', this.up);
    this.el.removeEventListener('pointercancel', this.cancel);
    window.removeEventListener('keydown', this.keydown);
    window.removeEventListener('keyup', this.keyup);
  }

  setEnabled(on: boolean): void {
    this.enabled = on;
    if (!on) {
      this.start = null;
      this.aim = null;
      this.pointerId = null;
    }
  }

  /** Un doigt est posé (visée en cours ou simple toucher). */
  get dragging(): boolean {
    return this.pointerId !== null;
  }

  /** Oriente la visée clavier vers un point (début de trou). */
  pointKeyAimAt(angle: number): void {
    this.keyAim.angle = angle;
  }

  private down = (e: PointerEvent): void => {
    if (!this.enabled || this.pointerId !== null) return;
    this.pointerId = e.pointerId;
    this.start = { x: e.clientX, y: e.clientY };
    try {
      this.el.setPointerCapture(e.pointerId);
    } catch {
      /* navigateur ancien */
    }
    this.onAimStart();
  };

  private move = (e: PointerEvent): void => {
    if (!this.enabled || e.pointerId !== this.pointerId || !this.start) return;
    const dx = this.start.x - e.clientX;
    const dy = this.start.y - e.clientY;
    const d = Math.hypot(dx, dy);
    this.aim = d < DEAD_ZONE ? null : { angle: Math.atan2(dy, dx), power: clamp((d - DEAD_ZONE) / (FULL_PULL - DEAD_ZONE), 0.02, 1) };
  };

  private up = (e: PointerEvent): void => {
    if (e.pointerId !== this.pointerId) return;
    this.move(e);
    const a = this.aim;
    this.pointerId = null;
    this.start = null;
    this.aim = null;
    if (this.enabled && a) {
      this.keyAim = { ...a };
      this.onShoot(a);
    }
  };

  private cancel = (): void => {
    this.pointerId = null;
    this.start = null;
    this.aim = null;
  };

  private keydown = (e: KeyboardEvent): void => {
    if (!this.enabled) return;
    const k = e.code;
    if (['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'KeyA', 'KeyD', 'KeyW', 'KeyS', 'KeyQ', 'KeyZ'].includes(k)) {
      this.keys.add(k);
      if (!this.aim) this.aim = { ...this.keyAim };
      e.preventDefault();
    }
    if ((k === 'Space' || k === 'Enter') && !e.repeat) {
      const a = this.aim ?? this.keyAim;
      this.keyAim = { ...a };
      this.aim = null;
      this.keys.clear();
      this.onShoot(a);
      e.preventDefault();
    }
  };

  private keyup = (e: KeyboardEvent): void => {
    this.keys.delete(e.code);
  };

  /** Appelé à chaque image pour la visée clavier continue. */
  update(dt: number, fine: boolean): void {
    if (!this.enabled || this.keys.size === 0 || !this.aim) return;
    const rot = (fine ? 0.35 : 1.4) * dt;
    const pw = 0.6 * dt;
    const has = (...c: string[]): boolean => c.some((x) => this.keys.has(x));
    if (has('ArrowLeft', 'KeyA', 'KeyQ')) this.aim.angle -= rot;
    if (has('ArrowRight', 'KeyD')) this.aim.angle += rot;
    if (has('ArrowUp', 'KeyW', 'KeyZ')) this.aim.power = clamp(this.aim.power + pw, 0.03, 1);
    if (has('ArrowDown', 'KeyS')) this.aim.power = clamp(this.aim.power - pw, 0.03, 1);
    this.keyAim = { ...this.aim };
  }
}
