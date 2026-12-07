// Mesma origem: o front é servido pelo próprio Spring (static/), então a API
// é sempre relativa — funciona em localhost e em produção.
export const API_BASE = '/api/v1';
export const ELEMENT_COLORS = { FOGO: '#f97316', AGUA: '#38bdf8', RAIO: '#facc15', TERRA: '#a16207', VENTO: '#4ade80', SOMBRA: '#a78bfa' };
export const TEAM_SIZE = 4;
export function uuid() { return crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random(); }
