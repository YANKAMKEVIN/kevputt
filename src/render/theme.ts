import type { WorldId } from '../course/types';

/** Palette « papier découpé » d'une île : chaque couleur a son ombre et sa lumière. */
export interface Palette {
  skyTop: string;
  skyBottom: string;
  haze: string;
  far: string[];
  grassA: string;
  grassB: string;
  grassEdge: string;
  earth: string;
  earthDark: string;
  rail: string;
  railTop: string;
  block: string;
  blockTop: string;
  blockSide: string;
  leaf: string[];
  sand: string;
  sandDot: string;
  water: string;
  waterLight: string;
  ice: string;
  iceLine: string;
  moss: string;
  deck: string;
  deckLine: string;
  slope: string;
  boost: string;
  boostLine: string;
  flag: string;
  accent: string;
  bumper: string;
  bumperTop: string;
  night: boolean;
}

export const PALETTES: Record<WorldId, Palette> = {
  verger: {
    skyTop: '#f7c58c',
    skyBottom: '#fbe7c6',
    haze: '#fde9cf',
    far: ['#e9b98a', '#d99c74', '#b9806a'],
    grassA: '#8cc56b',
    grassB: '#7db85e',
    grassEdge: '#c8e6a0',
    earth: '#a8714c',
    earthDark: '#7d4e35',
    rail: '#e9d3a6',
    railTop: '#fff3d6',
    block: '#6f9e4c',
    blockTop: '#8fc062',
    blockSide: '#4d7536',
    leaf: ['#5f9a45', '#7ab354', '#a3cf6c', '#e5604f'],
    sand: '#f1d9a3',
    sandDot: '#d9b878',
    water: '#5fa9c9',
    waterLight: '#bfe6f2',
    ice: '#d9f1f7',
    iceLine: '#ffffff',
    moss: '#5f9a4a',
    deck: '#c9955f',
    deckLine: '#9b6a3f',
    slope: '#6fa94f',
    boost: '#d4574a',
    boostLine: '#f6c75a',
    flag: '#e5604f',
    accent: '#e5604f',
    bumper: '#e47a5a',
    bumperTop: '#ffd2a8',
    night: false,
  },
  dunes: {
    skyTop: '#f4a46a',
    skyBottom: '#fbd9a4',
    haze: '#fbe0b5',
    far: ['#e7a571', '#cf8459', '#a8604a'],
    grassA: '#9fbf6a',
    grassB: '#93b25f',
    grassEdge: '#d9e6a6',
    earth: '#c0784a',
    earthDark: '#8e5233',
    rail: '#f0cf9c',
    railTop: '#fff0d2',
    block: '#d1905e',
    blockTop: '#e8b07c',
    blockSide: '#9f6440',
    leaf: ['#5d8f4e', '#78a85a', '#a8c76e', '#f2b544'],
    sand: '#f3cf8f',
    sandDot: '#d9a95f',
    water: '#3fa3b8',
    waterLight: '#a9e3ea',
    ice: '#e3f3f5',
    iceLine: '#ffffff',
    moss: '#7c9a4e',
    deck: '#c48a55',
    deckLine: '#93613a',
    slope: '#b39a5c',
    boost: '#7a4ea8',
    boostLine: '#f2b544',
    flag: '#2f8f9b',
    accent: '#2f8f9b',
    bumper: '#d06a4a',
    bumperTop: '#ffcf9a',
    night: false,
  },
  baie: {
    skyTop: '#1c2450',
    skyBottom: '#3c3f78',
    haze: '#5a5a92',
    far: ['#2b3266', '#252a59', '#1d2149'],
    grassA: '#4f8f6a',
    grassB: '#47845f',
    grassEdge: '#86c09a',
    earth: '#4b4370',
    earthDark: '#2f2a4f',
    rail: '#c9b98f',
    railTop: '#f3e7c2',
    block: '#5c6a8f',
    blockTop: '#7b8ab0',
    blockSide: '#3d4766',
    leaf: ['#3f7a5b', '#56946e', '#7fb88d', '#ffcc66'],
    sand: '#d9c79a',
    sandDot: '#b9a473',
    water: '#244a7a',
    waterLight: '#6fb3e0',
    ice: '#cfe6f2',
    iceLine: '#ffffff',
    moss: '#3f7556',
    deck: '#a8784c',
    deckLine: '#6f4c2f',
    slope: '#4a8566',
    boost: '#c9543f',
    boostLine: '#ffcc66',
    flag: '#ffcc66',
    accent: '#ffcc66',
    bumper: '#e889c4',
    bumperTop: '#ffd3ef',
    night: true,
  },
  glacier: {
    skyTop: '#9cc9e8',
    skyBottom: '#e6f3fb',
    haze: '#eef7fc',
    far: ['#c3dcee', '#a6c6e0', '#86acd0'],
    grassA: '#a9cfa0',
    grassB: '#9cc494',
    grassEdge: '#e2f2dc',
    earth: '#7f9cc0',
    earthDark: '#5a7599',
    rail: '#eef4fa',
    railTop: '#ffffff',
    block: '#9fc2df',
    blockTop: '#cfe5f5',
    blockSide: '#6f93b6',
    leaf: ['#5f8f80', '#7fae9c', '#b3d6c6', '#e86f7d'],
    sand: '#e9dcc1',
    sandDot: '#c9b48e',
    water: '#4f86b8',
    waterLight: '#bfe1f5',
    ice: '#d5eefa',
    iceLine: '#ffffff',
    moss: '#6f9a7c',
    deck: '#b48f6a',
    deckLine: '#806246',
    slope: '#8fbfa8',
    boost: '#e86f7d',
    boostLine: '#ffffff',
    flag: '#e86f7d',
    accent: '#e86f7d',
    bumper: '#8fc3e8',
    bumperTop: '#eaf6ff',
    night: false,
  },
};

export const INK = '#2b2233';
export const PAPER = '#fff8ec';
