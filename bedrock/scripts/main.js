// Code Genie for Bedrock, by ZacMods: a retro cheat cartridge.
//
// codebook.js has the codes and the matching rules. This file makes each cheat happen: toggles
// that stay on, instant rewards, extra lives and 1-UPs, invincibility, Starman, the warp to
// World 8, the code-entry and codebook screens, who may use codes, settings and commands.

import {
  world,
  system,
  ItemStack,
  Player,
  GameMode,
  PlayerPermissionLevel,
  CommandPermissionLevel,
  CustomCommandStatus,
  CustomCommandParamType,
  EntityDamageCause,
  InputButton,
  ButtonState,
} from "@minecraft/server";
import { ActionFormData, ModalFormData, FormCancelationReason } from "@minecraft/server-ui";
import * as C from "./codebook.js";

const NS = "codegenie";
const PREFIX = "§3[Code Genie]§r ";
const MAX_LIVES = 99;
const STAR_TICKS = 20 * 20;

// ------------------------------------------------------------------ settings (kept in the world)

const DEFAULT_SETTINGS = {
  access: "ops", // in multiplayer, who may use codes: "off", "ops" or "everyone" (alone you always can)
  announceCodes: true, // tell other players when someone enters a code
  protectOtherPlayers: true, // cheats never work against other players
  sharedCartridge: false, // toggles and rewards apply to everyone
  joinHint: true, // a short hint in chat the first few times someone joins
  allowGlitchCodes: true, // unknown codes cause a harmless random "glitch"
  allowWarp: true, // the World 8 warp
  disabledCheats: [], // cheat ids switched off on this world
};
let settingsCache;

function settings() {
  if (!settingsCache) settingsCache = { ...DEFAULT_SETTINGS, ...parseJson(world.getDynamicProperty(`${NS}:settings`), {}) };
  return settingsCache;
}

function saveSettings(next) {
  settingsCache = next;
  world.setDynamicProperty(`${NS}:settings`, JSON.stringify(next));
}

function isDisabled(cheat) {
  return settings().disabledCheats.includes(cheat.id) || (cheat.id === "WARP_WORLD_8" && !settings().allowWarp);
}

// ------------------------------------------------------------------ helpers

function parseJson(text, fallback) {
  if (typeof text !== "string") return fallback;
  try {
    return JSON.parse(text);
  } catch {
    return fallback;
  }
}

function say(player, text) {
  player.sendMessage(PREFIX + text);
}

function sound(player, id, volume = 1, pitch = 1) {
  try {
    player.playSound(id, { volume, pitch });
  } catch {
    // an unknown sound is not worth an error
  }
}

function banner(player, text) {
  player.onScreenDisplay.setTitle(text, { fadeInDuration: 5, stayDuration: 40, fadeOutDuration: 10 });
}

function isOp(player) {
  try {
    return player.playerPermissionLevel === PlayerPermissionLevel.Operator;
  } catch {
    return false;
  }
}

function inSurvivalLike(player) {
  const mode = player.getGameMode();
  return mode !== GameMode.Creative && mode !== GameMode.Spectator;
}

function health(entity) {
  return entity.getComponent("minecraft:health");
}

function addEffect(entity, id, ticks, amplifier, showParticles = true) {
  try {
    entity.addEffect(id, Math.max(1, ticks), { amplifier, showParticles });
  } catch {
    // effects that don't exist on Bedrock are filtered out in the codebook; this is a last guard
  }
}

function hasEffect(entity, id) {
  try {
    return !!entity.getEffect(id);
  } catch {
    return false;
  }
}

function removeEffect(entity, id) {
  try {
    entity.removeEffect(id);
  } catch {
    // fine
  }
}

function giveItem(player, id, count) {
  let left = count;
  while (left > 0) {
    let stack;
    try {
      stack = new ItemStack(`minecraft:${id}`, 1);
    } catch {
      return;
    }
    const n = Math.min(left, stack.maxAmount);
    stack.amount = n;
    const leftover = player.getComponent("minecraft:inventory")?.container?.addItem(stack);
    if (leftover) player.dimension.spawnItem(leftover, player.location);
    left -= n;
  }
}

function isHostile(entity) {
  try {
    return entity.matches({ families: ["monster"] });
  } catch {
    return false;
  }
}

// ------------------------------------------------------------------ per-player state (saved on the player)

const P_TOGGLES = `${NS}:toggles`;
const P_LIVES = `${NS}:lives`;
const P_WARP = `${NS}:warp_origin`;
const P_HINTS = `${NS}:hints`;
const P_GOT_CARTRIDGE = `${NS}:got_cartridge`;
const CARTRIDGE = `${NS}:cartridge`;

function toggles(player) {
  return parseJson(player.getDynamicProperty(P_TOGGLES), []);
}

function isOn(player, cheat) {
  return toggles(player).includes(cheat.id);
}

function setOnFlag(player, cheat, on) {
  const list = toggles(player).filter((id) => id !== cheat.id);
  if (on) list.push(cheat.id);
  player.setDynamicProperty(P_TOGGLES, JSON.stringify(list));
}

function lives(player) {
  const n = player.getDynamicProperty(P_LIVES);
  return typeof n === "number" ? n : 0;
}

function setLives(player, n) {
  player.setDynamicProperty(P_LIVES, Math.max(0, Math.min(MAX_LIVES, n)));
}

const starTimers = new Map(); // player id -> ticks left
const paused = new Set(); // player ids whose codes are on hold
const marked = new Map(); // entity id -> { entity, until } (Black Sheep Wall sparkles)
let knockingOut = false;

function isActive(player, cheat) {
  return isOn(player, cheat) && !isDisabled(cheat) && !paused.has(player.id);
}

function activeToggles(player) {
  return toggles(player).map((id) => C.CHEAT_BY_ID[id]).filter(Boolean);
}

// ------------------------------------------------------------------ who may use codes

function othersOnline() {
  return world.getAllPlayers().length > 1;
}

function mayUseCodes(player) {
  if (!othersOnline()) return true; // alone, it's your game
  const access = settings().access;
  if (access === "everyone") return true;
  if (access === "ops") return isOp(player);
  return false;
}

/** Codes go on hold for players without permission while others are around, and come back after. */
function updatePause(player) {
  const allowed = settings().sharedCartridge || mayUseCodes(player);
  if (!allowed && !paused.has(player.id)) {
    paused.add(player.id);
    const had = starTimers.delete(player.id) || lives(player) > 0 || activeToggles(player).length > 0;
    for (const cheat of activeToggles(player)) cleanUp(player, cheat);
    if (had) say(player, "§6Your codes are on hold while other players are here (you need permission to use them). They come back when you're alone again or are given permission.");
  } else if (allowed && paused.has(player.id)) {
    paused.delete(player.id);
    const list = activeToggles(player);
    for (const cheat of list) maintain(player, cheat, true);
    if (list.length || lives(player) > 0) say(player, "§aYour codes are back on.");
  }
}

// ------------------------------------------------------------------ entering codes

function placeBased(cheat) {
  return cheat.id === "WARP_WORLD_8" || cheat.id === "FREEZE_ENEMIES" || cheat.id === "BLACK_SHEEP_WALL"
    || cheat.skyfall || !!cheat.spawnId;
}

function announce(player, what, forEveryone) {
  if (!othersOnline() || !(settings().announceCodes || forEveryone)) return;
  for (const other of world.getAllPlayers()) {
    if (other.id !== player.id) other.sendMessage(`${PREFIX}§f${player.name}§7 entered §b${what}`);
  }
}

function patchFor(cheat, result) {
  const parts = [];
  for (const code of result.decoded) {
    if (cheat.alternatives.some((alt) => alt.includes(code.letters))) parts.push(`${code.letters} ${C.patchString(code)}`);
  }
  return parts.join("  ");
}

function line(cheat, patch) {
  return `${patch ? `§3${patch}  ` : ""}§e${cheat.title}§7 (${cheat.game})`;
}

/** Applies what the player typed (already matched against the codebook). */
function enter(player, result) {
  if (!mayUseCodes(player)) {
    say(player, "§cYou don't have permission to use codes here.");
    return;
  }
  markUsed(player);
  if (result.tooMany) say(player, `§cThat's more than ${C.MAX_CODES} codes. A Game Genie takes up to three at a time.`);
  for (const bad of result.invalid) {
    say(player, `§c${bad}§7 isn't a valid code. Codes are 6 or 8 letters from: ${C.ALPHABET}`);
  }
  if (result.unknownCheat !== undefined) {
    sound(player, "mob.villager.no", 0.8);
    say(player, `§f"${result.unknownCheat}"§7 doesn't work in this game... yet. /codegenie:list shows the codes that do.`);
  }
  for (const cheat of result.cheats) {
    const patch = patchFor(cheat, result);
    if (cheat.id === "DK_MODE") {
      say(player, `${line(cheat, patch)} §7${cheat.minecraftEffect}`);
      continue;
    }
    if (isDisabled(cheat)) {
      say(player, `${line(cheat, patch)} §c(disabled on this world)`);
      continue;
    }
    const shared = settings().sharedCartridge && !placeBased(cheat);
    const targets = shared ? world.getAllPlayers() : [player];
    const forWhom = shared && othersOnline() ? " for everyone" : "";
    if (cheat.kind === "toggle") {
      const on = !isOn(player, cheat);
      for (const target of targets) setToggle(target, cheat, on);
      sound(player, "note.chime", 1, on ? 1.5 : 0.7);
      announce(player, `${C.displayCode(cheat)}§7 (${cheat.title}) ${on ? "ON" : "OFF"}${forWhom}`, shared);
      say(player, `${line(cheat, patch)} ${on ? "§a§lON" : "§c§lOFF"}`);
    } else {
      const repeats = Math.max(1, result.repeats);
      say(player, `${line(cheat, patch)}${repeats > 1 ? ` §a§lx${repeats}` : ""}`);
      for (const target of targets) for (let i = 0; i < repeats; i++) fire(target, cheat);
      announce(player, `${C.displayCode(cheat)}§7 (${cheat.title})${repeats > 1 ? ` x${repeats}` : ""}${forWhom}`, shared);
    }
  }
  for (const code of result.unknown) {
    glitch(player, code);
    announce(player, `${code.letters}§7 (unknown code, a glitch)`, false);
  }
}

function setToggle(player, cheat, on) {
  if (on === isOn(player, cheat)) return;
  setOnFlag(player, cheat, on);
  if (on) maintain(player, cheat, true);
  else cleanUp(player, cheat);
}

/** Pulls the cartridge: every toggle off. */
function unplugAll(player) {
  const list = activeToggles(player);
  for (const cheat of list) setToggle(player, cheat, false);
  return list.length;
}

// ------------------------------------------------------------------ instant cheats

function fire(player, cheat) {
  if (cheat.heal) {
    const h = health(player);
    h?.setCurrentValue(h.effectiveMax);
  }
  if (cheat.feed) player.getComponent("minecraft:player.hunger")?.setCurrentValue(20);
  for (const effect of cheat.effects) {
    if (effect.id === "absorption") removeEffect(player, "absorption");
    addEffect(player, effect.id, effect.seconds * 20, effect.amplifier);
  }
  for (const item of cheat.items) giveItem(player, item.id, item.count);
  if (cheat.lives > 0) {
    const n = Math.min(MAX_LIVES, lives(player) + cheat.lives);
    setLives(player, n);
    sound(player, "random.levelup");
    banner(player, `§aLIVES x${n}`);
    say(player, `§aYou now have ${n} extra lives.`);
  }
  if (cheat.star) starTimers.set(player.id, STAR_TICKS);
  if (cheat.spawnId) spawnAround(player, cheat.spawnId, cheat.spawnCount);
  if (cheat.skyfall) {
    const l = player.location;
    player.teleport({ x: l.x, y: Math.min(l.y + 150, player.dimension.heightRange.max - 2), z: l.z }, { rotation: { x: 30, y: player.getRotation().y } });
    sound(player, "firework.launch", 1, 0.6);
  }
  if (cheat.id === "WARP_WORLD_8") warp(player);
  else if (cheat.id === "FREEZE_ENEMIES") freezeEnemies(player);
  else if (cheat.id === "BLACK_SHEEP_WALL") revealMap(player);
  if (cheat.banner) banner(player, `§6${cheat.banner}`);
  if (cheat.says) say(player, `§7§o${cheat.says}`);
  if (cheat.items.length) sound(player, "random.orb");
  else if (cheat.lives === 0 && cheat.effects.length) sound(player, "beacon.power", 0.8, 1.4);
}

function spawnAround(player, id, count) {
  const yaw = (player.getRotation().y * Math.PI) / 180;
  for (let i = 0; i < count; i++) {
    const angle = (i * 2 * Math.PI) / Math.max(1, count) + yaw;
    const l = player.location;
    try {
      player.dimension.spawnEntity(`minecraft:${id}`, { x: Math.floor(l.x - Math.sin(angle) * 3) + 0.5, y: Math.floor(l.y), z: Math.floor(l.z + Math.cos(angle) * 3) + 0.5 });
    } catch {
      // no room there
    }
  }
}

function freezeEnemies(player) {
  const targets = player.dimension.getEntities({ location: player.location, maxDistance: 16, families: ["monster"] });
  for (const mob of targets) {
    addEffect(mob, "slowness", 300, 6);
    addEffect(mob, "weakness", 300, 4);
    for (let i = 0; i < 10; i++) {
      player.dimension.spawnParticle("minecraft:endrod", { x: mob.location.x + (Math.random() - 0.5) * 0.6, y: mob.location.y + 1 + Math.random(), z: mob.location.z + (Math.random() - 0.5) * 0.6 });
    }
  }
  sound(player, "chime.amethyst_block", 1, 0.6);
  say(player, `§b${targets.length ? `Froze ${targets.length} enemies for 15 seconds.` : "No enemies in range. Brr."}`);
}

function revealMap(player) {
  addEffect(player, "night_vision", 20 * 120, 0);
  const protect = settings().protectOtherPlayers;
  const found = player.dimension.getEntities({ location: player.location, maxDistance: 96 })
    .filter((e) => e.id !== player.id && health(e) && !(protect && e instanceof Player));
  const until = system.currentTick + 20 * 60;
  for (const e of found) marked.set(e.id, { entity: e, until });
  sound(player, "beacon.activate", 1, 1.2);
  say(player, `§bFog of war lifted. ${found.length} creatures revealed.`);
}

// ---- World 8

function warp(player) {
  const end = world.getDimension("minecraft:the_end");
  if (player.dimension.id === "minecraft:the_end") {
    const origin = parseJson(player.getDynamicProperty(P_WARP), undefined);
    player.setDynamicProperty(P_WARP, undefined);
    if (origin) {
      player.teleport({ x: origin.x, y: origin.y, z: origin.z }, { dimension: world.getDimension(origin.dim), rotation: { x: origin.pitch, y: origin.yaw } });
    } else {
      toSurface(player);
    }
    sound(player, "mob.endermen.portal");
    banner(player, "§fWORLD 1-1");
    return;
  }
  const l = player.location;
  const rot = player.getRotation();
  player.setDynamicProperty(P_WARP, JSON.stringify({ dim: player.dimension.id, x: l.x, y: l.y, z: l.z, yaw: rot.y, pitch: rot.x }));
  addEffect(player, "slow_falling", 400, 0);
  player.teleport({ x: 100.5, y: 49, z: 0.5 }, { dimension: end, rotation: { x: 0, y: 90 } });
  buildLandingPad(end, 0);
  sound(player, "mob.endermen.portal", 1, 0.8);
  banner(player, "§dWORLD 8-1");
  say(player, "§dWelcome to World 8. Your princess is in another castle. Enter the code again to warp back.");
}

/** An obsidian pad under the arrival point. The End may still be loading, so it retries for a while. */
function buildLandingPad(end, attempt) {
  try {
    for (let x = 98; x <= 102; x++) {
      for (let z = -2; z <= 2; z++) {
        if (!end.getBlock({ x, y: 48, z })) throw new Error("not loaded yet");
      }
    }
    for (let x = 98; x <= 102; x++) {
      for (let z = -2; z <= 2; z++) {
        end.getBlock({ x, y: 48, z }).setType("minecraft:obsidian");
        for (let y = 49; y <= 51; y++) end.getBlock({ x, y, z }).setType("minecraft:air");
      }
    }
  } catch {
    if (attempt < 100) system.runTimeout(() => buildLandingPad(end, attempt + 1), 2);
  }
}

/** Sends a player to the top of the ground at their spawn (or the world's) in the Overworld. */
function toSurface(player) {
  const overworld = world.getDimension("minecraft:overworld");
  const spawn = player.getSpawnPoint() ?? { ...world.getDefaultSpawnLocation(), dimension: overworld };
  const x = Math.floor(spawn.x) + 0.5;
  const z = Math.floor(spawn.z) + 0.5;
  addEffect(player, "slow_falling", 400, 0);
  player.teleport({ x, y: overworld.heightRange.max - 8, z }, { dimension: overworld });
  const land = (attempt) => {
    try {
      const top = overworld.getTopmostBlock({ x, z });
      if (!top) throw new Error("not loaded yet");
      player.teleport({ x, y: top.y + 1, z }, { dimension: overworld });
    } catch {
      if (attempt < 100) system.runTimeout(() => land(attempt + 1), 2);
    }
  };
  system.runTimeout(() => land(0), 2);
}

// ---- unknown codes

const GLITCHES = [
  ["levitation", 40, 0, "mob.chicken.plop", "You floated off the top of the screen!"],
  ["nausea", 140, 0, "beacon.deactivate", "The screen is scrolling the wrong way..."],
  ["speed", 200, 1, "firework.launch", "Your sprite got the zoomies."],
  ["jump_boost", 200, 1, "mob.chicken.plop", "The jump physics byte flipped."],
  ["invisibility", 40, 0, "beacon.activate", "Sprite flicker!"], // Glowing on Java
  ["night_vision", 600, 0, "beacon.activate", "The palette table changed."],
  ["slow_falling", 200, 0, "mob.chicken.plop", "Gravity got patched."],
  ["invisibility", 200, 0, "mob.endermen.portal", "You're now an invisible sprite."],
  ["conduit_power", 300, 0, "mob.cat.meow", "Swim physics everywhere? Close enough."], // Dolphin's Grace on Java
  ["village_hero", 1200, 0, "note.chime", "Something got luckier. Hard to say what."], // Luck on Java
  [undefined, 0, 0, "mob.villager.no", "Nothing happened. That byte must not have mattered."],
];

function glitch(player, code) {
  const head = `§3${code.letters} ${C.patchString(code)}  `;
  if (!settings().allowGlitchCodes) {
    say(player, `${head}§7Unknown code. Nothing happened.`);
    return;
  }
  const [effect, ticks, amplifier, soundId, message] = GLITCHES[C.fingerprint(code) % GLITCHES.length];
  if (effect) addEffect(player, effect, ticks, amplifier);
  sound(player, soundId, 0.8);
  say(player, `${head}§dUnknown code. §7§o${message}`);
}

// ------------------------------------------------------------------ toggles that stay on

function maintain(player, cheat, refresh) {
  for (const effect of cheat.effects) {
    if (effect.id === "absorption") {
      if (refresh || !hasEffect(player, "absorption")) {
        removeEffect(player, "absorption");
        addEffect(player, "absorption", 20 * 60 * 5, effect.amplifier, false);
      }
    } else if (refresh || !hasEffect(player, effect.id)) {
      addEffect(player, effect.id, 20 * 15, effect.amplifier, false);
    }
  }
  if (cheat.id === "INFINITE_ENERGY") player.getComponent("minecraft:player.hunger")?.setCurrentValue(20);
}

function cleanUp(player, cheat) {
  for (const effect of cheat.effects) removeEffect(player, effect.id);
}

/** P-Wing on Bedrock: hold jump in the air to climb, let go to glide down gently. */
function pWingTick(player) {
  if (!inSurvivalLike(player) || player.isOnGround || player.isInWater) return;
  let jumping = false;
  try {
    jumping = player.inputInfo.getButtonState(InputButton.Jump) === ButtonState.Pressed;
  } catch {
    return;
  }
  const move = player.inputInfo.getMovementVector();
  const yaw = (player.getRotation().y * Math.PI) / 180;
  // In the movement vector +y is forward and +x is left. Bedrock yaw 0 faces +z (so left is +x).
  const fx = -Math.sin(yaw) * move.y + Math.cos(yaw) * move.x;
  const fz = Math.cos(yaw) * move.y + Math.sin(yaw) * move.x;
  if (jumping) {
    player.applyKnockback({ x: fx * 0.6, z: fz * 0.6 }, 0.35);
  } else if (player.getVelocity().y < -0.15) {
    player.applyKnockback({ x: fx * 0.5, z: fz * 0.5 }, -0.12); // glide
  }
}

// ------------------------------------------------------------------ every tick

let tick = 0;

system.runInterval(() => {
  tick++;
  try {
    update();
  } catch (e) {
    console.warn(`[Code Genie] ${e}`);
  }
}, 1);

function update() {
  const players = world.getAllPlayers();
  if (tick % 20 === 0) {
    const refresh = tick % 200 === 0;
    for (const player of players) {
      updatePause(player);
      if (paused.has(player.id)) continue;
      for (const cheat of activeToggles(player)) if (!isDisabled(cheat)) maintain(player, cheat, refresh);
    }
  }
  for (const player of players) {
    if (isActive(player, C.CHEAT_BY_ID.P_WING)) pWingTick(player);
  }

  for (const [id, left] of [...starTimers]) {
    const player = players.find((p) => p.id === id);
    if (!player || left <= 1) {
      starTimers.delete(id);
      if (player) say(player, "§7Starman wore off.");
      continue;
    }
    starTimers.set(id, left - 1);
    starTick(player, left - 1);
  }

  if (tick % 10 === 0 && marked.size) {
    for (const [id, mark] of [...marked]) {
      if (system.currentTick > mark.until || !mark.entity.isValid) {
        marked.delete(id);
        continue;
      }
      const l = mark.entity.location;
      try {
        mark.entity.dimension.spawnParticle("minecraft:endrod", { x: l.x, y: l.y + 2.2, z: l.z });
      } catch {
        marked.delete(id);
      }
    }
  }
}

function starTick(player, left) {
  for (const mob of player.dimension.getEntities({ location: player.location, maxDistance: 1.6, families: ["monster"] })) {
    const h = health(mob);
    if (h && h.currentValue > 0 && h.effectiveMax <= 100) {
      mob.applyDamage(100, { cause: EntityDamageCause.magic, damagingEntity: player });
    }
  }
  const l = player.location;
  if (left % 2 === 0) player.dimension.spawnParticle("minecraft:endrod", { x: l.x + (Math.random() - 0.5) * 0.8, y: l.y + 1 + Math.random() * 0.7, z: l.z + (Math.random() - 0.5) * 0.8 });
  if (left % 5 === 0) sound(player, "note.bell", 0.4, [1.0, 1.26, 1.5, 1.26][Math.floor(left / 5) % 4]);
}

// ------------------------------------------------------------------ damage, death and hits

const UNSTOPPABLE = new Set([EntityDamageCause.selfDestruct, EntityDamageCause.void]);
const BAGUVIX_IMMUNE = new Set([
  EntityDamageCause.projectile, EntityDamageCause.fire, EntityDamageCause.fireTick, EntityDamageCause.lava,
  EntityDamageCause.magma, EntityDamageCause.campfire, EntityDamageCause.soulCampfire,
  EntityDamageCause.blockExplosion, EntityDamageCause.entityExplosion, EntityDamageCause.fireworks,
]);

world.beforeEvents.entityHurt.subscribe((event) => {
  const player = event.hurtEntity;
  if (!(player instanceof Player)) return;
  const cause = event.damageSource.cause;
  const attacker = event.damageSource.damagingEntity;
  const fromOtherPlayer = settings().protectOtherPlayers && attacker instanceof Player && attacker.id !== player.id;
  const unstoppable = UNSTOPPABLE.has(cause);
  const C2 = C.CHEAT_BY_ID;

  if (!unstoppable && !fromOtherPlayer && (starTimers.has(player.id) || isActive(player, C2.INVINCIBILITY)
      || isActive(player, C2.GOD_MODE) || isActive(player, C2.WHOS_YOUR_DADDY))) {
    event.cancel = true;
    return;
  }
  if (cause === EntityDamageCause.fall && (isActive(player, C2.MEGA_JUMP) || isActive(player, C2.KANGAROO) || isActive(player, C2.P_WING))) {
    event.cancel = true;
    return;
  }
  if (!fromOtherPlayer && BAGUVIX_IMMUNE.has(cause) && isActive(player, C2.BAGUVIX)) {
    event.cancel = true;
    return;
  }
  if (event.damage > 0 && isOn(player, C2.P_WING) && inSurvivalLike(player)) {
    system.run(() => {
      setOnFlag(player, C2.P_WING, false);
      sound(player, "game.player.hurt", 1, 0.6);
      banner(player, "§cOUCH! P-Wing lost");
      say(player, "§cYou got hit and lost your P-Wing. Re-enter NNOXXGEE to fly again.");
    });
  }

  // A blow that would kill: a 1-UP instead, if there are lives (or Infinite Lives) to spend.
  const h = health(player);
  if (!h || event.damage < h.currentValue) return;
  if (cause === EntityDamageCause.selfDestruct || fromOtherPlayer || paused.has(player.id)) return;
  const infinite = isActive(player, C2.INFINITE_LIVES);
  const banked = lives(player);
  if (!infinite && banked <= 0) return;
  event.cancel = true;
  system.run(() => oneUp(player, infinite, banked, cause === EntityDamageCause.void));
});

function oneUp(player, infinite, banked, fellOut) {
  if (!infinite) setLives(player, banked - 1);
  const h = health(player);
  h?.setCurrentValue(h.effectiveMax);
  addEffect(player, "resistance", 60, 4);
  addEffect(player, "fire_resistance", 200, 0);
  addEffect(player, "regeneration", 100, 1);
  if (fellOut) {
    if (player.dimension.id === "minecraft:the_end") {
      const end = player.dimension;
      addEffect(player, "slow_falling", 400, 0);
      player.teleport({ x: 100.5, y: 49, z: 0.5 }, { dimension: end });
      buildLandingPad(end, 0);
    } else {
      toSurface(player);
    }
  }
  const l = player.location;
  for (let i = 0; i < 20; i++) {
    player.dimension.spawnParticle("minecraft:villager_happy", { x: l.x + (Math.random() - 0.5), y: l.y + 0.5 + Math.random() * 1.5, z: l.z + (Math.random() - 0.5) });
  }
  sound(player, "random.totem", 0.8, 1.3);
  banner(player, infinite ? "§a1-UP!" : `§a1-UP!  Lives left: ${banked - 1}`);
}

function bloodFor(victim, attacker) {
  return (attacker instanceof Player && isActive(attacker, C.CHEAT_BY_ID.BLOOD_CODE))
    || (victim instanceof Player && isActive(victim, C.CHEAT_BY_ID.BLOOD_CODE));
}

function bleed(entity, count, spread) {
  const l = entity.location;
  for (let i = 0; i < count; i++) {
    try {
      entity.dimension.spawnParticle("minecraft:redstone_wire_dust_particle", {
        x: l.x + (Math.random() - 0.5) * spread, y: l.y + 0.6 + Math.random() * 0.8, z: l.z + (Math.random() - 0.5) * spread,
      });
    } catch {
      return;
    }
  }
}

world.afterEvents.entityHurt.subscribe(({ hurtEntity, damageSource, damage }) => {
  if (damage <= 0 || !hurtEntity.isValid) return;
  const attacker = damageSource.damagingEntity;
  const C2 = C.CHEAT_BY_ID;
  if (!knockingOut && attacker instanceof Player && attacker.id !== hurtEntity.id
      && (isActive(attacker, C2.ONE_PUNCH_KO) || isActive(attacker, C2.WHOS_YOUR_DADDY))
      && !(hurtEntity instanceof Player && settings().protectOtherPlayers)) {
    const h = health(hurtEntity);
    if (h && h.currentValue > 0) {
      knockingOut = true;
      try {
        hurtEntity.applyDamage(10000, { cause: EntityDamageCause.entityAttack, damagingEntity: attacker });
      } finally {
        knockingOut = false;
      }
    }
  }
  if (bloodFor(hurtEntity, attacker)) bleed(hurtEntity, Math.min(40, 6 + Math.floor(damage * 3)), 0.6);
});

world.afterEvents.entityDie.subscribe(({ deadEntity, damageSource }) => {
  if (bloodFor(deadEntity, damageSource.damagingEntity)) bleed(deadEntity, 80, 1.4);
});

// ------------------------------------------------------------------ joining

world.afterEvents.playerSpawn.subscribe(({ player, initialSpawn }) => {
  if (!initialSpawn) return;
  system.runTimeout(() => {
    if (!player.isValid) return;
    if (!player.getDynamicProperty(P_GOT_CARTRIDGE)) {
      player.setDynamicProperty(P_GOT_CARTRIDGE, true);
      giveCartridge(player);
      say(player, "§aHere's your Code Genie cartridge. Use it to enter codes; sneak and use it for the codebook.");
    }
    if (settings().sharedCartridge) {
      const other = world.getAllPlayers().find((p) => p.id !== player.id);
      if (other) for (const cheat of C.CHEATS) if (cheat.kind === "toggle") setToggle(player, cheat, isOn(other, cheat));
    }
    if (!settings().joinHint) return;
    const shown = Number(player.getDynamicProperty(P_HINTS) ?? 0);
    if (shown >= 3) return;
    player.setDynamicProperty(P_HINTS, shown + 1);
    player.sendMessage(`${PREFIX}§7This world has Code Genie, a retro cheat cartridge. Try §e/codegenie:cheat iddqd§7 or §e/codegenie:genie SXIOPO§7, and §e/codegenie:list§7 for the codebook, or just use your Code Genie cartridge.`);
  }, 40);
});

function giveCartridge(player) {
  const leftover = player.getComponent("minecraft:inventory")?.container?.addItem(new ItemStack(CARTRIDGE, 1));
  if (leftover) player.dimension.spawnItem(leftover, player.location);
}

function markUsed(player) {
  if (Number(player.getDynamicProperty(P_HINTS) ?? 0) < 3) player.setDynamicProperty(P_HINTS, 3);
}

// ------------------------------------------------------------------ screens

async function show(player, form) {
  for (let attempt = 0; attempt < 20; attempt++) {
    const response = await form.show(player);
    if (response.cancelationReason !== FormCancelationReason.UserBusy) return response;
    await new Promise((resolve) => system.runTimeout(() => resolve(undefined), 5));
  }
  return undefined;
}

/** The code-entry screen: three cartridge code lines and a classic cheat line. */
async function openEntry(player) {
  const form = new ModalFormData()
    .title("Code Genie")
    .textField(`Cartridge code 1 (6 or 8 letters from ${C.ALPHABET})`, "SXIOPO")
    .textField("Cartridge code 2", "")
    .textField("Cartridge code 3", "")
    .textField("Or a classic cheat (IDDQD, HESOYAM, UP UP DOWN DOWN...)", "IDDQD")
    .submitButton("START");
  const response = await show(player, form);
  if (!response || response.canceled || !response.formValues) return;
  const [a, b, c, cheat] = response.formValues.map((v) => String(v ?? "").trim());
  const codes = [a, b, c].filter(Boolean).join(" ");
  if (codes) enter(player, C.match(codes));
  if (cheat) enter(player, C.matchClassic(cheat));
  if (!codes && !cheat) say(player, "§7No code entered. /codegenie:list shows the codebook.");
}

/** The codebook as screens: one list per section, with each cheat's details. */
async function openCodebook(player, section) {
  const pick = section ?? await (async () => {
    const r = await show(player, new ActionFormData().title("Codebook").body("Which section?")
      .button("Cartridge codes (NES)").button("Classic cheats"));
    if (!r || r.canceled) return undefined;
    return r.selection === 0 ? "cartridge" : "classic";
  })();
  if (!pick) return;
  const list = C.CHEATS.filter((c) => c.section === pick);
  const form = new ActionFormData().title(pick === "cartridge" ? "Cartridge codes" : "Classic cheats")
    .body(pick === "cartridge" ? "Real Game Genie codes from NES games. Enter up to three at once." : "Famous typed-in cheats. Spaces and case don't matter.");
  for (const cheat of list) form.button(`${cheat.title}\n§8${C.displayCode(cheat)}`);
  const r = await show(player, form);
  if (!r || r.canceled || r.selection === undefined) return;
  const cheat = list[r.selection];
  const lines = [
    `§l${cheat.title}§r (${cheat.game})`,
    "",
    `Code: §b${C.displayCode(cheat)}§r`,
    `Original game: ${cheat.originalEffect}`,
    `Here: ${cheat.minecraftEffect}`,
    `Type: ${cheat.kind === "toggle" ? "stays on until you enter it again" : "happens once"}${isOn(player, cheat) ? " §a(ON)§r" : ""}`,
  ];
  const more = C.aliases(cheat);
  if (more.length) lines.push("", "Also works:", ...more.map((a) => `  §b${a.text}§r  §7${a.source}`));
  const detail = await show(player, new ActionFormData().title(cheat.title).body(lines.join("\n")).button("Enter it now").button("Back"));
  if (!detail || detail.canceled) return;
  if (detail.selection === 0) {
    enter(player, cheat.section === "classic" ? C.matchClassic(C.displayCode(cheat)) : C.match(C.displayCode(cheat)));
  } else {
    system.run(() => openCodebook(player, pick));
  }
}

async function openSettings(player) {
  const s = settings();
  const access = ["off", "ops", "everyone"];
  const form = new ModalFormData()
    .title("Code Genie Settings")
    .dropdown("In multiplayer, who may use codes? (Alone, you always can.)", ["Nobody", "Operators", "Everyone"], { defaultValueIndex: Math.max(0, access.indexOf(s.access)) })
    .toggle("Tell other players when someone enters a code", { defaultValue: s.announceCodes })
    .toggle("Cheats never work against other players", { defaultValue: s.protectOtherPlayers })
    .toggle("Shared cartridge: codes apply to everyone", { defaultValue: s.sharedCartridge })
    .toggle("Show a hint to players who join", { defaultValue: s.joinHint })
    .toggle("Unknown codes cause harmless glitches", { defaultValue: s.allowGlitchCodes })
    .toggle("Allow the World 8 warp", { defaultValue: s.allowWarp })
    .textField("Switched-off cheats (names from the codebook, comma-separated)", "IDKFA, Motherlode", { defaultValue: s.disabledCheats.map((id) => C.CHEAT_BY_ID[id]?.title ?? id).join(", ") })
    .submitButton("Save");
  const r = await show(player, form);
  if (!r || r.canceled || !r.formValues) return;
  const v = r.formValues;
  const disabled = [];
  const unknown = [];
  for (const name of String(v[7] ?? "").split(",").map((t) => t.trim()).filter(Boolean)) {
    const key = C.normalizePhrase(name);
    const cheat = C.CHEATS.find((c) => C.normalizePhrase(c.title) === key || C.normalizePhrase(c.id) === key || C.normalizePhrase(C.displayCode(c)) === key);
    if (cheat) disabled.push(cheat.id);
    else unknown.push(name);
  }
  saveSettings({
    access: access[Number(v[0])] ?? "ops",
    announceCodes: !!v[1], protectOtherPlayers: !!v[2], sharedCartridge: !!v[3], joinHint: !!v[4],
    allowGlitchCodes: !!v[5], allowWarp: !!v[6], disabledCheats: disabled,
  });
  say(player, `§aSettings saved.${unknown.length ? ` §eNot found in the codebook: ${unknown.join(", ")}` : ""}`);
}

// ------------------------------------------------------------------ commands

function listInChat(player, section) {
  for (const sec of section ? [section] : ["cartridge", "classic"]) {
    player.sendMessage(`§6${sec === "cartridge" ? "Cartridge codes" : "Classic cheats"}`);
    for (const cheat of C.CHEATS.filter((c) => c.section === sec)) {
      player.sendMessage(`  §b${C.displayCode(cheat)}§r  ${cheat.title} §7(${cheat.game})${isOn(player, cheat) ? " §a(ON)" : ""}`);
    }
  }
}

// The cartridge item: use it for the code screen, sneak + use for the codebook. It's heard through the
// world's item-use event (as in the other ZacMods add-ons), so the item needs no custom component.
world.beforeEvents.itemUse.subscribe(({ source: player, itemStack }) => {
  if (itemStack.typeId !== CARTRIDGE || !(player instanceof Player)) return;
  system.run(() => (player.isSneaking ? openCodebook(player) : openEntry(player)));
});

system.beforeEvents.startup.subscribe(({ customCommandRegistry: registry }) => {

  registry.registerEnum(`${NS}:section`, ["cartridge", "classic"]);
  const base = { permissionLevel: CommandPermissionLevel.Any, cheatsRequired: false };
  const asPlayer = (fn) => (origin, ...args) => {
    const player = origin.sourceEntity;
    if (!(player instanceof Player)) return { status: CustomCommandStatus.Failure, message: "Only players can use this." };
    system.run(() => fn(player, ...args));
    return { status: CustomCommandStatus.Success };
  };
  const words = (count) => Array.from({ length: count }, (_, i) => ({ type: CustomCommandParamType.String, name: `word${i + 1}` }));
  const joined = (args) => args.filter((a) => typeof a === "string").join(" ");

  registry.registerCommand({
    ...base,
    name: `${NS}:genie`,
    description: "Enter up to three Game Genie codes, or open the code screen.",
    optionalParameters: [
      { type: CustomCommandParamType.String, name: "code1" },
      { type: CustomCommandParamType.String, name: "code2" },
      { type: CustomCommandParamType.String, name: "code3" },
    ],
  }, asPlayer((player, ...codes) => {
    const text = joined(codes);
    if (text) enter(player, C.match(text));
    else openEntry(player);
  }));

  registry.registerCommand({
    ...base,
    name: `${NS}:cheat`,
    description: "Enter a classic cheat code, like iddqd or power overwhelming.",
    mandatoryParameters: [{ type: CustomCommandParamType.String, name: "phrase" }],
    optionalParameters: words(6),
  }, asPlayer((player, ...parts) => enter(player, C.matchClassic(joined(parts)))));

  registry.registerCommand({
    ...base,
    name: `${NS}:list`,
    description: "The Code Genie codebook.",
    optionalParameters: [{ type: CustomCommandParamType.Enum, name: `${NS}:section` }],
  }, asPlayer((player, section) => {
    listInChat(player, section);
    openCodebook(player, section);
  }));

  registry.registerCommand({ ...base, name: `${NS}:cartridge`, description: "Get a Code Genie cartridge." },
    asPlayer((player) => giveCartridge(player)));

  registry.registerCommand({ ...base, name: `${NS}:active`, description: "What's plugged into Code Genie right now." },
    asPlayer((player) => {
      const list = activeToggles(player);
      const n = lives(player);
      say(player, list.length ? `On: ${list.map((c) => `§e${c.title}§r`).join(", ")}` : "No toggles are on.");
      if (n > 0) say(player, `§aExtra lives: ${n}`);
      if (paused.has(player.id)) say(player, "§6Your codes are on hold right now.");
    }));

  registry.registerCommand({ ...base, name: `${NS}:off`, description: "Pull the cartridge: turn off every toggle." },
    asPlayer((player) => {
      const n = unplugAll(player);
      sound(player, "note.chime", 1, 0.7);
      say(player, n ? `Cartridge pulled. ${n} toggle${n === 1 ? "" : "s"} switched off.` : "Nothing was plugged in.");
    }));

  registry.registerCommand({ ...base, name: `${NS}:settings`, description: "Code Genie settings (operators)." },
    asPlayer((player) => {
      if (isOp(player)) openSettings(player);
      else say(player, "§cOnly operators can change Code Genie settings.");
    }));

  registry.registerCommand({ ...base, name: `${NS}:help`, description: "Code Genie commands." },
    asPlayer((player) => [
      "§6Code Genie",
      "§eUse the Code Genie cartridge§r to enter codes; sneak + use for the codebook. Lost it? /codegenie:cartridge",
      "§e/codegenie:genie§r: open the code screen",
      "§e/codegenie:genie <code> [code] [code]§r: enter up to 3 codes (enter a toggle again to switch it off)",
      "§e/codegenie:cheat <phrase>§r: classic cheats, e.g. /codegenie:cheat iddqd or /codegenie:cheat power overwhelming",
      "§e/codegenie:list [cartridge|classic]§r: the codebook",
      "§e/codegenie:active§r: what's plugged in right now",
      "§e/codegenie:off§r: pull the cartridge (turn off all toggles)",
      "§e/codegenie:settings§r: settings (operators)",
    ].forEach((l) => player.sendMessage(l))));
});
