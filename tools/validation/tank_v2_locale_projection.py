"""Exact additive V2 locale layer over the retained V36 locale bytes."""
import hashlib

BASE_COMMIT = "619d656286fadf354c2e993b51e8b211acc404e7"
RECORDS = {
    "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/en_us.json": {
        "old": "4be8b1e999f9d5088d8505c7a2404c038f68090a7a40dbcb928bb4746e97d771",
        "current": "3a8bc4af9a2be5f8300f3a67f5c60c1d75fc6fe6dcdb35e22c0d7d27659fedb8",
        "suffix": ",\n  \"block.immersive_engineer_decor_controls_tool_reforged.small_industrial_tank_v2\": \"Small Industrial Tank\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.large_industrial_tank_v2\": \"Large Industrial Tank\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.heavy_industrial_tank_v2\": \"Heavy Industrial Tank\"\n}\n"
    },
    "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/fr_fr.json": {
        "old": "fa6bf8f606becd722b38975d980f4a52db74ba02ec1141571dc6f31867f10e8c",
        "current": "6ab50bd096aa8ee6cb04cc80dfadd90d34aca5bd8e989e73f22e6066877cd463",
        "suffix": ",\n  \"block.immersive_engineer_decor_controls_tool_reforged.small_industrial_tank_v2\": \"Petit réservoir industriel\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.large_industrial_tank_v2\": \"Grand réservoir industriel\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.heavy_industrial_tank_v2\": \"Réservoir industriel lourd\"\n}\n"
    },
    "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/fr_ca.json": {
        "old": "bda6e38f536b83317614ff2d332c1376ea7b582c450b69801b69445131ce6dff",
        "current": "fa95f9d664338360183ea99e9299cb2ac992a438ab8ab0687f57fcc3b58bc149",
        "suffix": ",\n  \"block.immersive_engineer_decor_controls_tool_reforged.small_industrial_tank_v2\": \"Petit réservoir industriel\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.large_industrial_tank_v2\": \"Grand réservoir industriel\",\n  \"block.immersive_engineer_decor_controls_tool_reforged.heavy_industrial_tank_v2\": \"Réservoir industriel lourd\"\n}\n"
    }
}

def digest(data):
    return hashlib.sha256(data).hexdigest()


def project(path, data, *, strict=False):
    row = RECORDS.get(path)
    if row is None:
        return data
    current = digest(data)
    if current == row["old"]:
        return data
    if current != row["current"]:
        if strict:
            raise AssertionError("Unrecognized #210 candidate bytes (tank V2 locale): " + path)
        return data
    suffix = row["suffix"].encode("utf-8")
    if not data.endswith(suffix):
        raise AssertionError("Tank V2 locale suffix changed: " + path)
    previous = data[:-len(suffix)] + b"\n}\n"
    if digest(previous) != row["old"]:
        raise AssertionError("Tank V2 locale changed existing bytes: " + path)
    return previous
