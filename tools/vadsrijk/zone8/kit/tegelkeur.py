"""The shared checks on the tiles of one build: loopcheck (VAL / TRAP / POI), zweefcheck's deco rule and verbindcheck's counts.

    python tegelkeur.py <folder with t_*.nbt> <lists.json of schrijf_lijsten> x,y,z [x,y,z ...]     (stand cells of the entrances)
"""
import json
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
VR = os.path.abspath(os.path.join(HERE, "..", ".."))


def main(map_, lijst, zaden):
    d = json.load(open(lijst, encoding="utf-8"))
    pois = {k: a["p"] for k, a in d["ankers"].items() if not k.startswith("anker_")}
    f = tempfile.NamedTemporaryFile("w", suffix=".json", delete=False)
    json.dump(dict(seeds=zaden, links=[], pois=pois), f)
    f.close()
    subprocess.run([sys.executable, os.path.join(VR, "loopcheck.py"), "--tegels", map_, "--venster", "12", "--y0", "44", "--y1", "236", "--zaden", f.name], cwd=os.path.join(VR, "..", ".."))
    os.remove(f.name)
    sys.path.insert(0, VR)
    sys.path.insert(0, os.path.join(VR, "audit"))
    import zweefcheck as Z
    Z.TEGELS, Z.ZONES = map_, {"8": (-999, -999, 999, 999)}
    Z.check("8", 20)
    subprocess.run([sys.executable, os.path.join(VR, "audit", "verbindcheck.py"), "--map", map_, "--geen-md", "--werkers", "2"], cwd=os.path.join(VR, "..", ".."))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], [[int(q) for q in a.split(",")] for a in sys.argv[3:]])
