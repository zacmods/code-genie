// A small imitation of @minecraft/server, just enough to run Code Genie's scripts in Node.
export const GameMode = { Survival: "Survival", Creative: "Creative", Adventure: "Adventure", Spectator: "Spectator" };
export const PlayerPermissionLevel = { Visitor: 0, Member: 1, Operator: 2, Custom: 3 };
export const CommandPermissionLevel = { Any: 0, GameDirectors: 1, Admin: 2, Host: 3, Owner: 4 };
export const CustomCommandStatus = { Success: 0, Failure: 1 };
export const CustomCommandParamType = { Integer: "Integer", Enum: "Enum", String: "String" };
export const InputButton = { Jump: "Jump", Sneak: "Sneak" };
export const ButtonState = { Pressed: "Pressed", Released: "Released" };
export const EntityDamageCause = Object.fromEntries(
  ["selfDestruct", "void", "fall", "projectile", "fire", "fireTick", "lava", "magma", "campfire", "soulCampfire",
    "blockExplosion", "entityExplosion", "fireworks", "entityAttack", "magic", "drowning"].map((k) => [k, k]));

export class ItemStack {
  constructor(typeId, amount = 1) {
    if (typeId.endsWith(":nope")) throw new Error("unknown item");
    this.typeId = typeId; this.amount = amount; this.maxAmount = /sword|axe|bow|helmet|chestplate|leggings|boots|shield|elytra|saddle/.test(typeId) ? 1 : 64;
  }
}

class Container {
  constructor() { this.slots = []; }
  addItem(s) { this.slots.push(s); return undefined; }
  count(id) {
    const full = id.includes(":") ? id : `minecraft:${id}`;
    return this.slots.filter((s) => s.typeId === full).reduce((n, s) => n + s.amount, 0);
  }
}

export const players = [];
export const entities = [];

export class Dimension {
  constructor(id) { this.id = id; this.particles = []; this.spawned = []; this.heightRange = { min: -64, max: 320 }; this.blocks = new Map(); this.loaded = true; }
  getEntities({ location, maxDistance, families } = {}) {
    return [...entities, ...players].filter((e) => e.dimension === this && e.isValid
      && (!location || Math.hypot(e.location.x - location.x, e.location.y - location.y, e.location.z - location.z) <= maxDistance)
      && (!families || families.every((f) => e.families.includes(f))));
  }
  spawnEntity(id, location) { const e = new Entity(id, { location, dimension: this }); this.spawned.push(id); return e; }
  spawnParticle(id) { this.particles.push(id); }
  spawnItem() {}
  getBlock(l) {
    if (!this.loaded) return undefined;
    const key = `${l.x},${l.y},${l.z}`;
    const blocks = this.blocks;
    return { y: l.y, get typeId() { return blocks.get(key) ?? "minecraft:air"; }, setType: (t) => blocks.set(key, t) };
  }
  getTopmostBlock({ x, z }) { return this.loaded ? { x, y: 70, z } : undefined; }
}
export const dimensions = {
  "minecraft:overworld": new Dimension("minecraft:overworld"),
  "minecraft:the_end": new Dimension("minecraft:the_end"),
};

export class Entity {
  constructor(typeId, { location = { x: 0, y: 64, z: 0 }, dimension = dimensions["minecraft:overworld"], families = [], maxHealth = 20 } = {}) {
    this.typeId = typeId; this.id = `${typeId}#${Math.random()}`; this.isValid = true; this.location = { ...location };
    this.dimension = dimension; this.families = families; this.effects = new Map(); this.damageTaken = [];
    this._health = { currentValue: maxHealth, effectiveMax: maxHealth, setCurrentValue(v) { this.currentValue = v; } };
    entities.push(this);
  }
  getComponent(id) { return id === "minecraft:health" ? this._health : undefined; }
  addEffect(id, ticks, opts) { this.effects.set(id, { ticks, amplifier: opts?.amplifier ?? 0 }); }
  getEffect(id) { return this.effects.get(id); }
  removeEffect(id) { this.effects.delete(id); }
  matches({ families }) { return families.every((f) => this.families.includes(f)); }
  applyDamage(amount, opts) {
    this.damageTaken.push({ amount, ...opts });
    this._health.currentValue = Math.max(0, this._health.currentValue - amount);
    world.afterEvents.entityHurt.fire({ hurtEntity: this, damageSource: { cause: opts?.cause, damagingEntity: opts?.damagingEntity }, damage: amount });
    return true;
  }
}

export class Player extends Entity {
  constructor(name, opts = {}) {
    super("minecraft:player", { ...opts, families: ["player"] });
    entities.splice(entities.indexOf(this), 1);
    this.name = name; this.id = `id-${name}`;
    this.playerPermissionLevel = PlayerPermissionLevel.Member;
    this.props = new Map(); this.messages = []; this.titles = []; this.sounds = [];
    this.container = new Container();
    this.hunger = { currentValue: 20, setCurrentValue(v) { this.currentValue = v; } };
    this.mode = GameMode.Survival; this.isOnGround = true; this.isInWater = false; this.isSneaking = false;
    this.onScreenDisplay = { setTitle: (t) => this.titles.push(t), setActionBar: () => {} };
    this.inputInfo = { getButtonState: () => ButtonState.Released, getMovementVector: () => ({ x: 0, y: 0 }) };
    players.push(this);
  }
  getComponent(id) {
    if (id === "minecraft:inventory") return { container: this.container };
    if (id === "minecraft:player.hunger") return this.hunger;
    return super.getComponent(id);
  }
  getDynamicProperty(k) { return this.props.get(k); }
  setDynamicProperty(k, v) { if (v === undefined) this.props.delete(k); else this.props.set(k, v); }
  sendMessage(m) { this.messages.push(typeof m === "string" ? m : JSON.stringify(m)); }
  playSound(id) { this.sounds.push(id); }
  getGameMode() { return this.mode; }
  getRotation() { return { x: 0, y: 0 }; }
  getVelocity() { return { x: 0, y: 0, z: 0 }; }
  applyKnockback() {}
  getSpawnPoint() { return undefined; }
  teleport(location, opts = {}) { this.location = { ...location }; if (opts.dimension) this.dimension = opts.dimension; }
}

function signal() {
  const handlers = [];
  return { subscribe: (h) => { handlers.push(h); return h; }, fire: (e) => handlers.forEach((h) => h(e)), handlers };
}

const worldProps = new Map();
export const world = {
  afterEvents: { entityHurt: signal(), entityDie: signal(), playerSpawn: signal() },
  beforeEvents: { entityHurt: signal(), itemUse: signal() },
  getAllPlayers: () => players,
  getDimension: (id) => dimensions[id],
  getDefaultSpawnLocation: () => ({ x: 0, y: 64, z: 0 }),
  getDynamicProperty: (k) => worldProps.get(k),
  setDynamicProperty: (k, v) => { if (v === undefined) worldProps.delete(k); else worldProps.set(k, v); },
};

const queue = [];
const intervals = [];
export const registry = { commands: {}, enums: {}, items: {} };
export const system = {
  currentTick: 0,
  runInterval: (fn) => { intervals.push(fn); return intervals.length; },
  run: (fn) => { queue.push(fn); return queue.length; },
  runTimeout: (fn) => { queue.push(fn); return queue.length; },
  beforeEvents: { startup: signal() },
};

export function startup() {
  system.beforeEvents.startup.fire({
    itemComponentRegistry: { registerCustomComponent: (n, c) => { registry.items[n] = c; } },
    customCommandRegistry: {
      registerEnum: (n, v) => { registry.enums[n] = v; },
      registerCommand: (def, fn) => { registry.commands[def.name] = { def, fn }; },
    },
  });
}

export function step(n = 1) {
  for (let i = 0; i < n; i++) {
    while (queue.length) queue.shift()();
    intervals.forEach((fn) => fn());
    system.currentTick++;
  }
}
export function flush() { while (queue.length) queue.shift()(); }

/** Hurts a player the way the game would: the "before" event may cancel or the hit lands. */
export function hurt(player, damage, cause, damagingEntity) {
  const event = { hurtEntity: player, damage, damageSource: { cause, damagingEntity }, cancel: false };
  world.beforeEvents.entityHurt.fire(event);
  flush();
  if (!event.cancel) player._health.currentValue = Math.max(0, player._health.currentValue - damage);
  return !event.cancel;
}
