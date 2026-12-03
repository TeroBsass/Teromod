#!/usr/bin/env python3
"""Export the Sovereign model spec as a one-time, editable Blockbench project."""

import base64
import json
import sys
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.dont_write_bytecode = True
from model_spec import P, POS

OUTPUT = ROOT / "run" / "mod-assets" / "abyssal_sovereign.bbmodel"
TEXTURE = ROOT / "src" / "main" / "resources" / "assets" / "teromod" / "textures" / "entity" / "abyssal_sovereign.png"
TEXTURE_SIZE = 256
UUID_NAMESPACE = uuid.UUID("cc357464-0347-4e16-bd40-633def8df2b3")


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

    # Match the six UV rectangles used by Minecraft's ModelPart.Cube.
    return {
        "up": [u1, v0, u2, v1],
        "down": [u2, v0, u22, v1],
        "west": [u0, v1, u1, v2],
        "north": [u1, v1, u2, v2],
        "east": [u2, v1, u3, v2],
        "south": [u3, v1, u4, v2],
    }


def main():
    if OUTPUT.exists():
        print(f"Not overwriting existing Blockbench project: {OUTPUT}")
        return 0
    if not TEXTURE.is_file():
        raise FileNotFoundError(f"Expected model texture at {TEXTURE}")

    parts = {name: (parent, pivot, rotation, cubes) for name, parent, pivot, rotation, cubes in P}
    part_origins = {}
    for name, parent, pivot, _rotation, _cubes in P:
        parent_origin = part_origins.get(parent, (0.0, 24.0, 0.0))
        part_origins[name] = tuple(parent_origin[i] + pivot[i] for i in range(3))

    bone_ids = {name: stable_uuid("bone", name) for name, *_ in P}
    elements = []
    children = {name: [] for name in parts}

    for name, _parent, _pivot, _rotation, cubes in P:
        for index, cube in enumerate(cubes):
            x, y, z, width, height, depth, _style, _flags = cube
            u, v = POS[(name, index)]
            cube_name = f"{name}_{index + 1}"
            element_id = stable_uuid("cube", cube_name)
            origin = part_origins[name]
            element_faces = {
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
                "faces": element_faces,
            })
            children[name].append(element_id)

    for name, parent, _pivot, _rotation, _cubes in P:
        if parent != "root":
            children[parent].append(bone_ids[name])

    def bone(name, rotation):
        return {
            "name": name,
            "origin": [number(value) for value in part_origins[name]],
            "rotation": [number(-rotation[0]), number(-rotation[1]), number(rotation[2])],
            "uuid": bone_ids[name],
            "export": True,
            "locked": False,
            "children": [],
        }

    bones = {}
    for name, _parent, _pivot, rotation, _cubes in P:
        bones[name] = bone(name, rotation)
    bone_names = {bone_id: name for name, bone_id in bone_ids.items()}

    def build_outliner(name):
        group = bones[name]
        group["children"] = [bones[bone_names[child]] if child in bone_names else child for child in children[name]]
        for child in children[name]:
            if child in bone_names:
                build_outliner(bone_names[child])
        return group

    outliner = [
        build_outliner(name)
        for name, parent, _pivot, _rotation, _cubes in P
        if parent == "root"
    ]

    texture_source = "data:image/png;base64," + base64.b64encode(TEXTURE.read_bytes()).decode("ascii")
    texture_id = stable_uuid("texture", "abyssal_sovereign")
    project = {
        "meta": {"format_version": "4.10", "model_format": "modded_entity", "box_uv": False},
        "name": "Abyssal Sovereign",
        "model_identifier": "teromod:abyssal_sovereign",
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
        "animations": [],
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(project, indent=2) + "\n", encoding="utf-8")
    print(f"Exported {len(parts)} bones and {len(elements)} cubes to {OUTPUT}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
