# 1.12.1 hotfix - state (2026-12-03: code + gametests done, green)

Branch 121-hotfix, on v1.12.0. Nothing pushed.

## Done (code, WIP commit)
1. Tandwielgang spoke leak
   - `Nbt.merge(Entity, CompoundTag)`: merges the partial tag into the entity's own saved data before load.
   - Hart.raden() spoke update and Verslagen shard melt now use `Nbt.merge` (was a bare `Nbt.load` -> pos 0,0,0, tags gone, block air).
   - Hart join listener: cancels orphans in the Vadsrijk (`Hart.wees`: BlockDisplay, no tags, within 1 block of 0,0,0, block_state air).
   - raden(): a wheel whose spoke is > 5 blocks from its hub is discarded and rebuilt.
2. Eerste Guhrad (z7_s07_eerste_guhrad)
   - `Kopermijn.gevonden`: already seen + quest waits (`Kopermijn.wachtOpGeheim`) -> melds again (no title/messages).
   - `Z7Haken.verhaal`: quest waits for z7:eerste_guhrad and gezien has `z7grot:eerste_guhrad` -> meld right away (on accept, anywhere in zone 7).
3. Kiezelgroeve: eiland_groeve aantal 10 -> 16 (radius stays 16: the quarry box is 32x32).
   - PlekWereld VERSIE 6 -> 7: a version < 7 save drops eiland_groeve, so live rescans it (16 spots, new stone floor); old nodes are
     cleaned by Grondstoffen like earlier version bumps.
   - VadsrijkAmbachtGameTests: the `VERSIE == 6` pin is now `>= 6`.

## Untested
-## Gametests (2026-12-03, green: 34/34 for Z7KerkerGameTests, Z7VerhaalGameTests, VadsrijkAmbachtGameTests, VadsrijkZ2WezensGameTests)
- Z7KerkerGameTests.tandwielSpakenBlijven: 12 raden() ticks (3 spoke updates): same spokes (no rebuild/leak), every spoke at its hub
  with RAD_TAG and a block, the transformation turned, nothing near 0,0,0; a bare Nbt.load makes exactly a Hart.wees orphan and the
  wheel is rebuilt (the wandered spoke discarded); Hart.wees false for a block, a tag, another position, an item display.
- Z7VerhaalGameTests.eersteGuhradAlGevonden: room found before z7_s07 -> (a) back in the room melds (gevonden false = no title
  again), (b) one zone-7 check at Kopergraaf's after accepting melds; (c) never found: not counted.
- VadsrijkAmbachtGameTests.kiezelgroeveVersie7: eiland_groeve aantal 16, VERSIE 7; a version-6 save drops only eiland_groeve
  (complete and incomplete other groups kept), a version-7 save keeps it.

## Not done here
- Live: the existing orphans sit in the Vadsrijk chunk at 0,0; they are cancelled only when that chunk loads (player near 0,0).
- No push, no release.
