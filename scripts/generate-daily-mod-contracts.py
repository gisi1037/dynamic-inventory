"""Capture the classes Dynamic Inventory integrates with from explicitly reviewed mod jars."""

import argparse
import hashlib
import re
from collections import defaultdict
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "src/main/resources/daily-mod-contracts.tsv"
CLASS_REFERENCE = re.compile(r"[a-zA-Z_][\w$]*(?:[./][a-zA-Z_][\w$]*)+")


def java_references():
    result = set()
    for source in (ROOT / "src/main/java").rglob("*.java"):
        code = source.read_text(encoding="utf-8-sig")
        for reference in CLASS_REFERENCE.findall(code):
            name = reference.replace(".", "/")
            # A token may be a fully qualified call or a descriptor starting with 'L'.
            for candidate in (name, name[1:] if name.startswith("L") else name):
                while "/" in candidate:
                    result.add(candidate)
                    candidate = candidate.rsplit("/", 1)[0]
    for machine in ("Distillery", "SpinningWheel", "WitchesOven"):
        owner = "com/emoniph/witchery/blocks/Block" + machine
        result.update((owner + "$Container" + machine, owner + "GUI"))
    for machine in ("Carbon", "Electric"):
        gui = "de/keridos/floodlights/client/gui/"
        result.update((gui + "container/Container" + machine + "Floodlight", gui + "Gui" + machine + "Floodlight"))
    for machine in ("Churn", "Oven", "Quern", "PamAnimalTrap", "PamFishTrap", "PamApiary", "PamGrinder", "PamPresser"):
        gui = "com/pam/harvestcraft/"
        result.update((gui + "Container" + machine, gui + "Gui" + machine))
    gendustry = ROOT / "src/main/java/dev/gilbe/dynamicinventory/compat/GendustryCompatibility.java"
    for package, name in re.findall(r'\("[a-z-]+", "([a-z]+)", "([A-Za-z]+)", \d+\)', gendustry.read_text()):
        gui = "net/bdew/gendustry/machines/" + package + "/"
        result.update((gui + "Container" + name, gui + "Gui" + name))
    return result


def jar_contracts(jar, references):
    with ZipFile(jar) as archive:
        manifest = archive.read("META-INF/MANIFEST.MF").decode("utf-8", errors="replace")
        multi_release = any(line.lower().strip() == "multi-release: true" for line in manifest.splitlines())
        layers = defaultdict(dict)
        for entry in archive.namelist():
            if not entry.endswith(".class"):
                continue
            name = entry
            version = 0
            if entry.startswith("META-INF/versions/"):
                if not multi_release:
                    continue
                _, _, version_text, name = entry.split("/", 3)
                version = int(version_text)
            if name[:-6] in references:
                layers[version][name[:-6]] = entry
        if not layers:
            raise ValueError(f"No Dynamic Inventory class references found in {jar}")
        entries = {}
        for version, overrides in sorted(layers.items()):
            entries.update(overrides)
            classes = sorted(entries)
            digest = hashlib.sha256()
            for name in classes:
                digest.update(hashlib.sha256(archive.read(entries[name])).digest())
            yield digest.hexdigest(), classes, version


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path,
                        help="Tab-separated reviewed mod IDs and absolute paths to their production jars")
    args = parser.parse_args()
    references = java_references()
    # Backhand's own mixins define raw storage and opening order. Dynamic Inventory invokes
    # their transformed vanilla methods, so Java references alone cannot discover these classes.
    references.update("xonin/backhand/mixins/early/minecraft/" + name for name in (
        "MixinContainerPlayer", "MixinInventoryPlayer", "MixinEntityPlayer",
        "containerfix/MixinContainer", "containerfix/MixinEntityPlayerMP",
        "containerfix/MixinFMLNetworkHandler", "containerfix/MixinFMLOpenGui",
        "containerfix/MixinOpenGuiHandler", "containerfix/MixinPlayerControllerMP",
    ))
    contracts = defaultdict(dict)
    for line in args.baseline.read_text(encoding="utf-8-sig").splitlines():
        if not line or line.startswith("#"):
            continue
        mod, path = line.split("\t", 1)
        jar = Path(path)
        for digest, classes, version in jar_contracts(jar, references):
            provenance = jar.name if version == 0 else f"{jar.name} (Java {version})"
            contracts[mod][digest] = provenance, classes
    output = ["# Generated from reviewed pack jars with scripts/generate-daily-mod-contracts.py.",
              "# Mod ID, SHA-256 of ordered class hashes, and the classes in that contract."]
    for mod, versions in sorted(contracts.items()):
        for digest, (jar, classes) in sorted(versions.items()):
            output.extend((f"# {jar}", "\t".join((mod, digest, ",".join(classes)))))
    OUTPUT.write_text("\n".join(output) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
