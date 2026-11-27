import type { Vec } from '../core/vec';
import { disc, star } from './draw';
import type { Ctx2D } from './paper';

type Kind = 'dot' | 'confetti' | 'ring' | 'star' | 'splash';

interface Particle {
  kind: Kind;
  x: number;
  y: number;
  vx: number;
  vy: number;
  life: number;
  max: number;
  size: number;
  color: string;
  rot: number;
  vr: number;
}

/** Petits effets en papier : éclats, confettis, anneaux, gerbes d'eau. Pool borné pour le mobile. */
export class Fx {
  private ps: Particle[] = [];
  private readonly cap: number;
  constructor(cap = 260) {
    this.cap = cap;
  }

  get count(): number {
    return this.ps.length;
  }

  private add(p: Omit<Particle, 'rot' | 'vr'> & Partial<Pick<Particle, 'rot' | 'vr'>>): void {
    if (this.ps.length >= this.cap) this.ps.shift();
    this.ps.push({ rot: Math.random() * 6, vr: (Math.random() - 0.5) * 10, ...p });
  }

  burst(at: Vec, color: string, n = 8, speed = 60): void {
    for (let i = 0; i < n; i++) {
      const a = Math.random() * Math.PI * 2;
      const s = speed * (0.4 + Math.random() * 0.8);
      this.add({ kind: 'dot', x: at.x, y: at.y, vx: Math.cos(a) * s, vy: Math.sin(a) * s, life: 0, max: 0.35 + Math.random() * 0.3, size: 1.5 + Math.random() * 1.5, color });
    }
  }

  ring(at: Vec, color: string, size = 18): void {
    this.add({ kind: 'ring', x: at.x, y: at.y, vx: 0, vy: 0, life: 0, max: 0.5, size, color });
  }

  confetti(at: Vec, colors: string[], n = 40): void {
    for (let i = 0; i < n; i++) {
      const a = -Math.PI / 2 + (Math.random() - 0.5) * 2.2;
      const s = 90 + Math.random() * 160;
      this.add({ kind: 'confetti', x: at.x, y: at.y, vx: Math.cos(a) * s, vy: Math.sin(a) * s, life: 0, max: 1.2 + Math.random() * 0.8, size: 3 + Math.random() * 2.5, color: colors[i % colors.length]! });
    }
  }

  stars(at: Vec, n = 7): void {
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2;
      this.add({ kind: 'star', x: at.x, y: at.y, vx: Math.cos(a) * 70, vy: Math.sin(a) * 70, life: 0, max: 0.7, size: 5, color: '#ffcf3f' });
    }
  }

  splash(at: Vec): void {
    for (let i = 0; i < 16; i++) {
      const a = -Math.PI / 2 + (Math.random() - 0.5) * 2.6;
      const s = 40 + Math.random() * 90;
      this.add({ kind: 'splash', x: at.x, y: at.y, vx: Math.cos(a) * s, vy: Math.sin(a) * s, life: 0, max: 0.6 + Math.random() * 0.3, size: 1.5 + Math.random() * 2, color: '#e9f7ff' });
    }
    this.ring(at, '#ffffff', 22);
  }

  update(dt: number): void {
    for (const p of this.ps) {
      p.life += dt;
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      p.rot += p.vr * dt;
      if (p.kind === 'confetti' || p.kind === 'splash') {
        p.vy += 260 * dt;
        p.vx *= 1 - 1.5 * dt;
      } else {
        p.vx *= 1 - 4 * dt;
        p.vy *= 1 - 4 * dt;
      }
    }
    this.ps = this.ps.filter((p) => p.life < p.max);
  }

  draw(g: Ctx2D): void {
    for (const p of this.ps) {
      const k = 1 - p.life / p.max;
      g.globalAlpha = Math.max(0, Math.min(1, k * 1.5));
      switch (p.kind) {
        case 'dot':
        case 'splash':
          disc(g, p.x, p.y, p.size * (0.5 + k * 0.5), p.color);
          break;
        case 'ring':
          g.beginPath();
          g.arc(p.x, p.y, p.size * (1.4 - k), 0, Math.PI * 2);
          g.strokeStyle = p.color;
          g.lineWidth = 2.5 * k;
          g.stroke();
          break;
        case 'confetti':
          g.save();
          g.translate(p.x, p.y);
          g.rotate(p.rot);
          g.fillStyle = p.color;
          g.fillRect(-p.size / 2, -p.size / 4, p.size, (p.size / 2) * Math.abs(Math.cos(p.rot * 2)) + 0.5);
          g.restore();
          break;
        case 'star':
          star(g, p.x, p.y, p.size * k + 1, 0.45, p.rot);
          g.fillStyle = p.color;
          g.fill();
          break;
      }
    }
    g.globalAlpha = 1;
  }
}
