// Code Genie Bedrock checks: node bedrock/tests/test.mjs
// Part 1 checks the codebook and matching (scripts/codebook.js) against results from the Java version.
// Part 2 runs scripts/main.js against a mock of the game (mock-server.js, mock-ui.js).
import assert from "node:assert/strict";
import { readFileSync, writeFileSync, rmSync } from "node:fs";
import * as C from "../scripts/codebook.js";
import { Player, Entity, players, dimensions, registry, startup, step, flush, hurt, world, EntityDamageCause, PlayerPermissionLevel } from "./mock-server.js";
import { answers, shown } from "./mock-ui.js";

let passed = 0;
async function test(name, fn) {
  await fn();
  passed++;
  console.log(`ok - ${name}`);
}

// ------------------------------------------------------------------ part 1: codebook

await test("60 cheats, as in the Java version", () => {
  assert.equal(C.CHEATS.length, 60);
  assert.equal(C.CHEATS.filter((c) => c.section === "cartridge").length, 14);
});

await test("the NES decoder and fingerprints give the Java version's results", () => {
  // patch string and fingerprint, copied from the Java version's output
  const expected = {
    SXIOPO: ["$91D9:AD", 1942938486],
    SXVUZUSE: ["$B3EA?8D:AD", 57319609],
  };
  for (const [code, [patch, fp]] of Object.entries(expected)) {
    const c = C.parseCode(code);
    assert.equal(C.patchString(c), patch);
    assert.equal(C.fingerprint(c), fp);
  }
  assert.equal(C.parseCode("HELLO1"), undefined);
});

await test("matching: multi-code cheats, aliases, phrases, repeats, too many codes", () => {
  assert.deepEqual(C.match("ysaope yeaoza yeapya").cheats.map((c) => c.id), ["WARP_WORLD_8"]);
  assert.deepEqual(C.match("APZLGK").cheats.map((c) => c.id), ["MEGA_JUMP"]);
  assert.equal(C.match("AAAAAA").unknown.length, 1);
  assert.equal(C.match("AAAAAA PPPPPP ZZZZZZ LLLLLL").tooMany, true);
  assert.equal(C.matchClassic("Power Overwhelming").cheats[0].id, "GOD_MODE");
  assert.equal(C.matchClassic("uuddlrlrba").cheats[0].id, "KONAMI");
  assert.equal(C.matchClassic("up up down down left right left right b a start").cheats[0].id, "KONAMI");
  assert.equal(C.matchClassic("1-999-887-853").cheats[0].id, "HEALTH_ARMOR");
  assert.equal(C.matchClassic("rosebud;!;!;!").repeats, 4);
  assert.equal(C.matchClassic("sxiopo").cheats[0].id, "INFINITE_LIVES", "a cartridge code typed as a cheat still works");
  assert.equal(C.matchClassic("nope").unknownCheat, "nope");
});

await test("no Bedrock-missing effects are left in the codebook", () => {
  for (const c of C.CHEATS) for (const e of c.effects) assert.ok(!["glowing", "dolphins_grace", "luck"].includes(e.id), `${c.id} uses ${e.id}`);
});

// ------------------------------------------------------------------ part 2: the add-on

const here = new URL(".", import.meta.url);
const loaded = new URL("./main.under-test.js", here);
writeFileSync(new URL("./codebook.js", here), readFileSync(new URL("../scripts/codebook.js", here), "utf8"));
writeFileSync(loaded, readFileSync(new URL("../scripts/main.js", here), "utf8")
  .replace('"@minecraft/server-ui"', '"./mock-ui.js"').replace('"@minecraft/server"', '"./mock-server.js"'));
try {
  await import(loaded.href);
} finally {
  rmSync(loaded);
  rmSync(new URL("./codebook.js", here));
}
startup();

const zac = new Player("Zac");
const cmd = (player, name, ...args) => { registry.commands[`codegenie:${name}`].fn({ sourceEntity: player }, ...args); flush(); };
const settle = async () => { for (let i = 0; i < 5; i++) { flush(); await new Promise((r) => setTimeout(r, 0)); } };

await test("IDDQD toggles God Mode: no damage while on, back to normal when off", () => {
  cmd(zac, "cheat", "iddqd");
  assert.ok(zac.messages.at(-1).includes("God Mode") && zac.messages.at(-1).includes("ON"));
  assert.equal(hurt(zac, 5, EntityDamageCause.entityAttack), false);
  assert.equal(hurt(zac, 5, EntityDamageCause.void), true, "the void still hurts");
  zac._health.currentValue = 20;
  cmd(zac, "cheat", "iddqd");
  assert.ok(zac.messages.at(-1).includes("OFF"));
  assert.equal(hurt(zac, 5, EntityDamageCause.entityAttack), true);
  zac._health.currentValue = 20;
});

await test("phrases with spaces work as several words", () => {
  cmd(zac, "cheat", "power", "overwhelming");
  assert.ok(zac.messages.at(-1).includes("God Mode"));
  cmd(zac, "off");
  assert.ok(zac.messages.at(-1).includes("1 toggle switched off"));
});

await test("HESOYAM: health, food, golden hearts and 25 emeralds", () => {
  zac._health.currentValue = 3;
  zac.hunger.currentValue = 4;
  cmd(zac, "cheat", "hesoyam");
  assert.equal(zac._health.currentValue, 20);
  assert.equal(zac.hunger.currentValue, 20);
  assert.equal(zac.getEffect("absorption").amplifier, 3);
  assert.equal(zac.container.count("emerald"), 25);
  assert.ok(zac.titles.at(-1).includes("CHEAT ACTIVATED"));
});

await test("Konami code banks 30 lives; a fatal blow spends one and pops you back up", () => {
  cmd(zac, "cheat", "up", "up", "down", "down", "left", "right", "left", "right", "b", "a");
  assert.equal(zac.getDynamicProperty("codegenie:lives"), 30);
  zac._health.currentValue = 4;
  assert.equal(hurt(zac, 10, EntityDamageCause.entityAttack), false);
  assert.equal(zac._health.currentValue, 20);
  assert.equal(zac.getDynamicProperty("codegenie:lives"), 29);
  assert.ok(zac.titles.at(-1).includes("Lives left: 29"));
  assert.equal(hurt(zac, 30, EntityDamageCause.selfDestruct), true, "/kill always works");
  zac._health.currentValue = 20;
  zac.setDynamicProperty("codegenie:lives", 0);
});

await test("Infinite Lives (SXIOPO): every fatal blow is a 1-UP", () => {
  cmd(zac, "genie", "SXIOPO");
  for (let i = 0; i < 3; i++) {
    zac._health.currentValue = 2;
    assert.equal(hurt(zac, 50, EntityDamageCause.lava), false);
    assert.equal(zac._health.currentValue, 20);
  }
  cmd(zac, "genie", "SXIOPO");
});

await test("Mega Jump keeps Jump Boost on and stops fall damage", () => {
  cmd(zac, "genie", "APZLGG");
  step(20);
  assert.equal(zac.getEffect("jump_boost").amplifier, 3);
  assert.equal(hurt(zac, 6, EntityDamageCause.fall), false);
  zac.removeEffect("jump_boost");
  step(20);
  assert.ok(zac.getEffect("jump_boost"), "topped back up");
  cmd(zac, "genie", "APZLGG");
  assert.equal(zac.getEffect("jump_boost"), undefined);
});

await test("three codes at once: World 8 warp to The End and back to where you were", () => {
  zac.location = { x: 12, y: 70, z: -5 };
  cmd(zac, "genie", "YSAOPE", "YEAOZA", "YEAPYA");
  assert.equal(zac.dimension.id, "minecraft:the_end");
  assert.equal(dimensions["minecraft:the_end"].blocks.get("100,48,0"), "minecraft:obsidian");
  cmd(zac, "genie", "ysaope+yeaoza+yeapya");
  assert.equal(zac.dimension.id, "minecraft:overworld");
  assert.deepEqual(zac.location, { x: 12, y: 70, z: -5 });
});

await test("unknown codes glitch the same way as on Java", () => {
  cmd(zac, "genie", "AAAAAA");
  const code = C.parseCode("AAAAAA");
  assert.ok(zac.messages.at(-1).includes(`AAAAAA ${C.patchString(code)}`));
  assert.ok(zac.messages.at(-1).includes("Unknown code"));
});

await test("Starman: invincible, and hostile mobs you touch are knocked out", () => {
  const zombie = new Entity("minecraft:zombie", { location: { x: 12.5, y: 70, z: -5 }, families: ["monster"] });
  const cow = new Entity("minecraft:cow", { location: { x: 12, y: 70, z: -4.5 }, families: ["animal"] });
  cmd(zac, "genie", "UATIUE");
  assert.equal(hurt(zac, 8, EntityDamageCause.entityAttack, zombie), false);
  step(2);
  assert.ok(zombie.damageTaken.length > 0);
  assert.equal(cow.damageTaken.length, 0);
  step(400);
  assert.ok(zac.messages.at(-1).includes("Starman wore off"));
});

await test("One-Punch KO: anything you hit goes down, other players don't", () => {
  const pig = new Entity("minecraft:pig", { families: ["animal"], maxHealth: 10 });
  const friend = new Player("Friend");
  zac.playerPermissionLevel = PlayerPermissionLevel.Operator; // others are online now
  cmd(zac, "genie", "AAVETLGA");
  pig.applyDamage(1, { cause: EntityDamageCause.entityAttack, damagingEntity: zac });
  assert.equal(pig._health.currentValue, 0);
  friend.applyDamage(1, { cause: EntityDamageCause.entityAttack, damagingEntity: zac });
  assert.equal(friend._health.currentValue, 19);
  cmd(zac, "genie", "AAVETLGA");
  players.splice(players.indexOf(friend), 1);
  zac.playerPermissionLevel = PlayerPermissionLevel.Member;
});

await test("with others online, players without permission have their codes put on hold", () => {
  const guest = new Player("Guest");
  cmd(guest, "cheat", "iddqd");
  assert.ok(guest.messages.at(-1).includes("don't have permission"));
  cmd(zac, "cheat", "iddqd"); // Zac turned it on... but Zac isn't an operator either
  assert.ok(zac.messages.at(-1).includes("don't have permission"));
  players.splice(players.indexOf(guest), 1);
  cmd(zac, "cheat", "iddqd"); // alone again: allowed
  assert.ok(zac.messages.at(-1).includes("ON"));
  const guest2 = new Player("Guest2");
  step(20);
  assert.ok(zac.messages.some((m) => m.includes("on hold")));
  assert.equal(hurt(zac, 5, EntityDamageCause.entityAttack), true, "on hold: no protection");
  zac._health.currentValue = 20;
  players.splice(players.indexOf(guest2), 1);
  step(20);
  assert.ok(zac.messages.at(-1).includes("back on"));
  assert.equal(hurt(zac, 5, EntityDamageCause.entityAttack), false);
  cmd(zac, "off");
});

await test("settings: operators can switch cheats off for the world", async () => {
  zac.playerPermissionLevel = PlayerPermissionLevel.Operator;
  answers.push((form) => {
    const v = form.controls.map((c) => c.value);
    v[7] = "Rupee Jackpot, motherlode, not a cheat";
    return { canceled: false, formValues: v };
  });
  cmd(zac, "settings");
  await settle();
  assert.ok(zac.messages.at(-1).includes("Settings saved") && zac.messages.at(-1).includes("not a cheat"));
  cmd(zac, "cheat", "motherlode");
  assert.ok(zac.messages.at(-1).includes("disabled on this world"));
  assert.equal(zac.container.count("emerald_block"), 0);
});

await test("the code screen sends codes and a cheat together", async () => {
  answers.push({ canceled: false, formValues: ["APZLGG", "", "", "greedisgood"] });
  cmd(zac, "genie");
  await settle();
  assert.ok(zac.messages.some((m) => m.includes("Mega Jump") && m.includes("ON")));
  assert.equal(zac.container.count("gold_ingot"), 64);
  cmd(zac, "off");
});

await test("DK Mode explains that it isn't available on Bedrock", () => {
  cmd(zac, "cheat", "dk", "mode");
  assert.ok(zac.messages.at(-1).includes("Not available on Bedrock"));
});

await test("every player gets a Code Genie cartridge the first time they join, once", () => {
  const newcomer = new Player("Newcomer");
  world.afterEvents.playerSpawn.fire({ player: newcomer, initialSpawn: true });
  step(2);
  assert.equal(newcomer.container.count("codegenie:cartridge"), 1);
  world.afterEvents.playerSpawn.fire({ player: newcomer, initialSpawn: true });
  step(2);
  assert.equal(newcomer.container.count("codegenie:cartridge"), 1, "only the first time");
  cmd(newcomer, "cartridge");
  assert.equal(newcomer.container.count("codegenie:cartridge"), 2, "/codegenie:cartridge gives another");
  players.splice(players.indexOf(newcomer), 1);
});

await test("using the cartridge opens the code screen; sneak + use opens the codebook", async () => {
  answers.push({ canceled: false, formValues: ["", "", "", "rosebud"] });
  world.beforeEvents.itemUse.fire({ source: zac, itemStack: { typeId: "codegenie:cartridge" } });
  await settle();
  assert.equal(shown.at(-1)._title, "Code Genie");
  assert.ok(zac.messages.some((m) => m.includes("Rosebud")));
  zac.isSneaking = true;
  answers.push(undefined);
  world.beforeEvents.itemUse.fire({ source: zac, itemStack: { typeId: "codegenie:cartridge" } });
  await settle();
  assert.equal(shown.at(-1)._title, "Codebook");
  zac.isSneaking = false;
  const count = shown.length;
  world.beforeEvents.itemUse.fire({ source: zac, itemStack: { typeId: "minecraft:stick" } });
  await settle();
  assert.equal(shown.length, count, "other items don't open it");
});

console.log(`\n${passed} checks passed`);
