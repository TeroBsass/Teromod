#!/usr/bin/env python3
"""Export phase-specific, animated Sovereign models as Blockbench projects."""

import base64
import json
import sys
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.dont_write_bytecode = True
from model_spec import HIDDEN_PHASE3, P, POS

OUTPUT_DIR = ROOT / "run" / "mod-assets"
TEXTURE = ROOT / "src" / "main" / "resources" / "assets" / "teromod" / "textures" / "entity" / "abyssal_sovereign.png"
ANIMATIONS_DIR = ROOT / "src" / "main" / "resources" / "assets" / "teromod" / "neoforge" / "animations" / "entity"
TEXTURE_SIZE = 256
UUID_NAMESPACE = uuid.UUID("cc357464-0347-4e16-bd40-633def8df2b3")
PHASE3_ONLY_PARTS = set()
PART_PARENTS = {name: parent for name, parent, _pivot, _rotation, _cubes in P}
for part_name in PART_PARENTS:
    ancestor = part_name
    while ancestor != "root":
        if ancestor in HIDDEN_PHASE3:
            PHASE3_ONLY_PARTS.add(part_name)
        ancestor = PART_PARENTS[ancestor]
PHASES = {
    1: {"name": "Phase 1 - Katana", "visible_parts": {part[0] for part in P} - PHASE3_ONLY_PARTS},
    2: {"name": "Phase 2 - Sovereign", "visible_parts": {part[0] for part in P} - PHASE3_ONLY_PARTS},
    3: {"name": "Phase 3 - Dragon", "visible_parts": {part[0] for part in P}},
}


def stable_uuid(kind, name):
    return str(uuid.uuid5(UUID_NAMESPACE, f"{kind}:{name}"))


def number(value):
    rounded = round(float(value), 5)
    return int(rounded) if rounded.is_integer() else rounded


def face_uvs(u, v, width, height, depth):
    u0 = u
    u1 = u + depth
    u2 = u + depth + width
    u22 = u + depth + width + width
    u3 = u + depth + width + depth
    u4 = u + depth + width + depth + width
    v0 = v
    v1 = v + depth
    v2 = v + depth + height
    return {
        "up": [u1, v0, u2, v1],
        "down": [u2, v0, u22, v1],
        "west": [u0, v1, u1, v2],
        "north": [u1, v1, u2, v2],
        "east": [u2, v1, u3, v2],
        "south": [u3, v1, u4, v2],
    }


def export_animations(bone_ids):
    animations = []
    for animation_path in sorted(ANIMATIONS_DIR.glob("sovereign_*.json")):
        source = json.loads(animation_path.read_text(encoding="utf-8"))
        name = animation_path.stem.removeprefix("sovereign_")
        animators = {}
        for track in source["animations"]:
            bone_name = track["bone"]
            if bone_name not in bone_ids:
                raise ValueError(f"{animation_path.name} references unknown model bone {bone_name!r}")
            channel_by_target = {
                "minecraft:rotation": "rotation",
                "minecraft:position": "position",
                "minecraft:scale": "scale",
            }
            try:
                channel = channel_by_target[track["target"]]
            except KeyError as error:
                raise ValueError(f"{animation_path.name} uses unsupported animation target {track['target']!r}") from error

            animator_id = bone_ids[bone_name]
            animator = animators.setdefault(animator_id, {
                "name": bone_name,
                "type": "bone",
                "keyframes": [],
            })
            for index, keyframe in enumerate(track["keyframes"]):
                values = [float(value) for value in keyframe["target"]]
                if channel == "rotation":
                    values[0] *= -1
                    values[1] *= -1
                elif channel == "position":
                    values[0] *= -1
                interpolation = keyframe["interpolation"].removeprefix("minecraft:")
                if interpolation not in ("linear", "catmullrom", "step"):
                    raise ValueError(f"{animation_path.name} uses unsupported interpolation {interpolation!r}")
                animator["keyframes"].append({
                    "uuid": stable_uuid("keyframe", f"{name}:{bone_name}:{channel}:{index}"),
                    "channel": channel,
                    "data_points": [{"x": values[0], "y": values[1], "z": values[2]}],
                    "time": float(keyframe["timestamp"]),
                    "interpolation": interpolation,
                    **({"uniform": values[0] == values[1] == values[2]} if channel == "scale" else {}),
                })
        animations.append({
            "uuid": stable_uuid("animation", name),
            "name": name,
            "loop": "loop" if source["loop"] else "once",
            "override": False,
            "length": float(source["length"]),
            "snapping": 20,
            "animators": animators,
        })
    if not animations:
        raise FileNotFoundError(f"No Sovereign animations found in {ANIMATIONS_DIR}")
    return animations


def export_phase(phase, phase_data, part_origins, bone_ids, texture_source, animations):
    output = OUTPUT_DIR / f"abyssal_sovereign_phase{phase}.bbmodel"
    if output.exists():
        print(f"Not overwriting existing Blockbench project: {output}")
        return

    parts = {name: (parent, pivot, rotation, cubes) for name, parent, pivot, rotation, cubes in P}
    elements = []
    children = {name: [] for name in parts}
    for name, _parent, _pivot, _rotation, cubes in P:
        if name not in phase_data["visible_parts"]:
            continue
        for index, cube in enumerate(cubes):
            x, y, z, width, height, depth, _style, _flags = cube
            u, v = POS[(name, index)]
            cube_name = f"{name}_{index + 1}"
            element_id = stable_uuid("cube", cube_name)
            origin = part_origins[name]
            faces = {
                face: {
                    "uv": [number(value) for value in uv],
                    "texture": 0,
                    "rotation": 0,
                    "tint": 0,
                    "enabled": True,
                }
                for face, uv in face_uvs(u, v, width, height, depth).items()
            }
            elements.append({
                "name": cube_name,
                "from": [number(origin[0] + x), number(origin[1] + y), number(origin[2] + z)],
                "to": [
                    number(origin[0] + x + width),
                    number(origin[1] + y + height),
                    number(origin[2] + z + depth),
                ],
                "origin": [number(value) for value in origin],
                "rotation": [0, 0, 0],
                "color": 0,
                "autouv": 0,
                "export": True,
                "visibility": True,
                "locked": False,
                "uuid": element_id,
                "type": "cube",
                "faces": faces,
            })
            children[name].append(element_id)

    for name, parent, _pivot, _rotation, _cubes in P:
        if parent != "root":
            children[parent].append(bone_ids[name])

    def make_bone(name, rotation):
        return {
            "name": name,
            "origin": [number(value) for value in part_origins[name]],
            "rotation": [number(-rotation[0]), number(-rotation[1]), number(rotation[2])],
            "uuid": bone_ids[name],
            "export": True,
            "locked": False,
            "children": [],
        }

    bones = {
        name: make_bone(name, rotation)
        for name, _parent, _pivot, rotation, _cubes in P
    }
    bone_names = {bone_id: name for name, bone_id in bone_ids.items()}

    def build_outliner(name):
        group = bones[name]
        group["children"] = [
            bones[bone_names[child]] if child in bone_names else child
            for child in children[name]
        ]
        for child in children[name]:
            if child in bone_names:
                build_outliner(bone_names[child])
        return group

    outliner = [
        build_outliner(name)
        for name, parent, _pivot, _rotation, _cubes in P
        if parent == "root"
    ]
    texture_id = stable_uuid("texture", "abyssal_sovereign")
    project = {
        "meta": {"format_version": "4.10", "model_format": "modded_entity", "box_uv": False},
        "name": f"Abyssal Sovereign - {phase_data['name']}",
        "model_identifier": f"teromod:abyssal_sovereign_phase{phase}",
        "visible_box": [4, 8, 4],
        "variable_placeholders": "",
        "resolution": {"width": TEXTURE_SIZE, "height": TEXTURE_SIZE},
        "elements": elements,
        "outliner": outliner,
        "textures": [{
            "name": "abyssal_sovereign.png",
            "path": "../../src/main/resources/assets/teromod/textures/entity/abyssal_sovereign.png",
            "source": texture_source,
            "folder": "",
            "namespace": "",
            "id": "0",
            "uuid": texture_id,
            "particle": True,
            "mode": "bitmap",
            "saved": True,
            "visible": True,
        }],
        "animations": animations,
    }
    output.write_text(json.dumps(project, indent=2) + "\n", encoding="utf-8")
    print(f"Exported phase {phase}: {len(elements)} cubes and {len(animations)} animations to {output}")


def main():
    if not TEXTURE.is_file():
        raise FileNotFoundError(f"Expected model texture at {TEXTURE}")
    if not ANIMATIONS_DIR.is_dir():
        raise FileNotFoundError(f"Expected Sovereign animations at {ANIMATIONS_DIR}")

    parts = {name: (parent, pivot, rotation, cubes) for name, parent, pivot, rotation, cubes in P}
    part_origins = {}
    for name, parent, pivot, _rotation, _cubes in P:
        parent_origin = part_origins.get(parent, (0.0, 24.0, 0.0))
        part_origins[name] = tuple(parent_origin[i] + pivot[i] for i in range(3))

    bone_ids = {name: stable_uuid("bone", name) for name, *_ in P}
    animations = export_animations(bone_ids)
    texture_source = "data:image/png;base64," + base64.b64encode(TEXTURE.read_bytes()).decode("ascii")
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    for phase, phase_data in PHASES.items():
        export_phase(phase, phase_data, part_origins, bone_ids, texture_source, animations)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
