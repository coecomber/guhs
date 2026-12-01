# Zone 8 kit (Het Ridderrijk): from render code to map tiles

Used by the castles, the field and the world builder of zone 8. No raytracer or jars needed to build.

| File | What |
|---|---|
| `adapter.py` | `Venster` = the render kit's `rkit.Wereld` (same methods, world coordinates) on real blocks; tile writer `maak_tegels`; `Mix`, `Laag`, `hash3`, `vnoise`, `vnoise3`, `glad` |
| `rkit.py` | shim: code copied from `renders-ridders/_bron` can keep `import rkit as K` |
| `rvorm.py` | copy of the render's `rvorm` (torens, muren, huizen, daken, bomen, zwaan); flags and banners are BLOCKS, figures are only listed |
| `rbouw.py` | copy of the render's `rbouw`; `kettingbrug`, `takel`, `boot`, `steiger` are real blocks (rails, chains, sails of wool) |
| `binnen.py` | interiors and stairs: `trap_recht`, `wentel`, `ring_trap`, `meubileer`, `woonhuis`, `torenkamer`, `haard`, `tafel`, `bed`, ... |
| `keuring.py` | checks on a window: running without jumping (there and back), floating parts, deco without support, doors, anchors |
| `opname.py` | pictures with the render's ray tracer (own process; real blocks only) |

## Use
```python
import sys; sys.path.insert(0, ".../tools/vadsrijk/zone8/kit")
import adapter as A, rvorm as F, rbouw as B, binnen as N
W = A.Venster(x1, z1, x2, z2, y1=44, y2=232)      # world blocks, x2/z2/y2 excluded; y may be anything in 0..319
W.vul_kolommen(h, water, opp_ids=..., onder_ids=...)   # terrain first: h = first free y per column, water = mask (sea level 62)
import burcht_beer; burcht_beer.bouw(W, 4850, 104, -70)  # draws + sets W.ankers / W.deuren / W.vaandels / W.figuren / W.beweging
A.maak_tegels(W, map)                             # t_<tx>_<tz>.nbt (then maak_kaart's passes: verbind, vrijpad, stapjes)
A.schrijf_lijsten(W, "x.json")
```
- Cell 0 is air, `zet(x, y, z, None)` / `vul(..., None)` carves. `keep=True` = only into air.
- **Two windows:** build in your own window with `W.spoor()` first, then `W.plak(other)`: only the touched cells (also carved air) are
  pasted, plus signs and lists. Needed for the quadrants, or to keep a castle in a cached npz.
- **Moving a castle:** `bouw(W.verschoven(dx, dy, dz), ...)` draws at the fixed coordinates but lands shifted (Het Gewei 60 east).
- Beams and ropes (`W.balk`, `W.touw`) become logs, fences, chains, `guhs:vadstouw`; `W.quad` draws nothing (counted in `W.getekend`).
- Signs: `W.bord(x, y, z, ["regel", ...], hout="spruce", muur="north")`; anchors: `W.anker("z8_x", x, y, z, yaw, "what")` = the cell the feet
  stand in. Anchors starting with `anker_` are no stand spots (skipped by the checks).
- Never put a lantern, chain or fence in the walking space; floors stay `full` under doors; every route in stairs or slabs.
- Flags listed in `W.beweging` ("vlag"), figures in `W.figuren` (positions for townsfolk), banners in `W.vaandels` (for the wapen slice).

## Check and look
```python
import keuring; R = keuring.keur(W, start=[(4852, 104, -164)])
import opname;  opname.foto(W, [dict(naam="poort", pos=(..), kijk=(..), fov=65)], uit="C:/.../scratch", klad=True)
```
`keur` walks like a player that only runs (steps of half a block, stairs entered from the right side, 2-3 free cells); rooms that are
not reached, full-block steps to an anchor, shut doors and floating blocks are listed.
