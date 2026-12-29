"""Bounded in-memory projection from the local #210 candidate commits to d7dce072.

Historical guards consume the projected bytes only. The candidate, JAR, and current
native checks always use the unprojected working tree. The machine-readable record
contains exact per-commit hashes and reversible text hunks; it accepts no edits
outside those recorded ranges.
"""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RECORD = Path(__file__).with_name("prism_210_history_projection.json")
RECORD_SHA256 = "c0274bd87ceb4ddc040ac2d93d663344a0a59d0b85c7a513fe2ff6fd94e61522"
LATE_VALIDATION_RECORD = Path(__file__).with_name("prism_210_late_validation_projection.json")
LATE_VALIDATION_RECORD_SHA256 = "87336694ba35c1d9d01dc8fe9fb7ae97546ede5a1a712c31ce36566bad83220f"
FREEZER_NATIVE_PORT_RECORD = Path(__file__).with_name("prism_210_freezer_native_port_projection.json")
FREEZER_NATIVE_PORT_RECORD_SHA256 = "45c7eda7753117ce2ffccb7206bf00e7568435d6cf3bcf7b53754e1e15aa7071"
FREEZER_RECOVERY_TOOLTIP_RECORD = Path(__file__).with_name("prism_210_freezer_recovery_tooltip_projection.json")
FREEZER_RECOVERY_TOOLTIP_RECORD_SHA256 = "ff20fadb6932b79b83a0cf7afb6f8d2284b7ff9aff0fff7bc0ae13fe4e8bc841"
FREEZER_RECOVERY_KEY_RECORD = Path(__file__).with_name("prism_210_freezer_recovery_key_projection.json")
FREEZER_RECOVERY_KEY_RECORD_SHA256 = "32a85aed550eef187c74978d996d99a54e4ce9e26e2e86ecc78416516b4400c8"
FREEZER_ENERGY_SCISSOR_RECORD = Path(__file__).with_name("prism_210_freezer_energy_scissor_projection.json")
FREEZER_ENERGY_SCISSOR_RECORD_SHA256 = "0d0c106569237b2a69d78abbe70fbd0b1170699f218b516238526b19aee56e2a"
FREEZER_QA_FOLLOWUP_RECORD = Path(__file__).with_name("prism_210_freezer_qa_followup_projection.json")
FREEZER_QA_FOLLOWUP_RECORD_SHA256 = "32299db7dc9ff2dffba801f2455976b54e1b75df64c0592aea5ff25c8e1427d2"
ELECTRICAL_CONTROLS_RECORD = Path(__file__).with_name("prism_210_electrical_controls_projection.json")
ELECTRICAL_CONTROLS_RECORD_SHA256 = "d9c5f924307e814e3cc772782c145fcd9e104f8741df305bf93395d3c5967f98"
ORDINARY_JAR_REPIN_RECORD = Path(__file__).with_name("prism_210_ordinary_jar_repin_projection.json")
ORDINARY_JAR_REPIN_RECORD_SHA256 = "2d4f192fda610d20c805869a86745f7dcb625a24e366b3d2d987d7b3c70aff0e"
ORDINARY_JAR_FOLLOWUP_REPIN_RECORD = Path(__file__).with_name("prism_210_ordinary_jar_followup_repin_projection.json")
ORDINARY_JAR_FOLLOWUP_REPIN_RECORD_SHA256 = "5447c5ac95323a4d4c9f3511ad76da2b63be3377db25ac0b1297691930870cdd"
ORDINARY_JAR_V5C_REPIN_RECORD = Path(__file__).with_name("prism_210_ordinary_jar_v5c_repin_projection.json")
ORDINARY_JAR_V5C_REPIN_RECORD_SHA256 = "e79c4381362db48efbcb3618c6cfafa9cae85691845cbb74e0e56b8032f727dd"
GUI04_MECHANICAL_REPIN_RECORD = Path(__file__).with_name("prism_210_gui04_mechanical_repin_projection.json")
GUI04_MECHANICAL_REPIN_RECORD_SHA256 = "e6ace26c211226497167d98d4ed1e9042a69414e8a7f5f2e544406083991b71c"
GUI04_TFC_REPIN_RECORD = Path(__file__).with_name("prism_210_gui04_tfc_repin_projection.json")
GUI04_TFC_REPIN_RECORD_SHA256 = "d2a6949ead7196e29cc47c74aa0fbacbca7a4c23dbf27e49061a29df48b9431c"
SOLAR_GUI11_R3_RECORD = Path(__file__).with_name("prism_210_solar_gui11_r3_projection.json")
SOLAR_GUI11_R3_RECORD_SHA256 = "8cfc9a97852d0462dab0cf776fc05611fdb77db26376f9096ea14e72839e5b57"
SOLAR_R3_DEFAULT_RECORD = Path(__file__).with_name("solar_gui11_r3_default_projection.json")
SOLAR_R3_DEFAULT_RECORD_SHA256 = "8387041a7b57e34ba87ce39fec9aed6c5b90e9f7de030b9d3c7f59826ea99d36"
FACTORY_STUDY_BUTTON_PRESS_RECORD = Path(__file__).with_name("factory_study_button_press_projection.json")
FACTORY_STUDY_BUTTON_PRESS_RECORD_SHA256 = "268f2f6d5f8500f5b5eef036a0e874c6069db3371fc3a0418db1fa683aa93bdb"
FACTORY_PLACER_ROW_SELECTION_RECORD = Path(__file__).with_name("factory_placer_row_selection_projection.json")
FACTORY_PLACER_ROW_SELECTION_RECORD_SHA256 = "a653c73ca0326d558b57e6bb880a8676fb9e1a030cfeba8d4cea078e0bab6cd1"
GUI11_V5C_RECORD = Path(__file__).with_name("prism_210_gui11_v5c_projection.json")
GUI11_V5C_RECORD_SHA256 = "743a1d0d4f6540abef585c1ebbe441239329be9171d5a9a962dd911ffebf788e"
V5C_NATIVE_FIT_RECORD = Path(__file__).with_name("prism_210_v5c_native_fit_projection.json")
V5C_NATIVE_FIT_RECORD_SHA256 = "14fed975ea0e472806ccb236b4cd404dd8912c0e96647b5774694d2f1982cce1"
GUI04_MECHANICAL_R1_RECORD = Path(__file__).with_name("prism_210_gui04_mechanical_r1_projection.json")
GUI04_MECHANICAL_R1_RECORD_SHA256 = "b0621e0cad512328b92837b481e4844fc7a72df4b940888b8cc825e1ec85146e"
GUI04_MECHANICAL_INPUT_RECORD = Path(__file__).with_name("prism_210_gui04_mechanical_input_projection.json")
GUI04_MECHANICAL_INPUT_RECORD_SHA256 = "c49b09f9d091d99b39948f3229dbb8f163cbed55fdae1ec8f291eb98621f834b"
GUI04_MECHANICAL_CAPTURE_RECORD = Path(__file__).with_name("prism_210_gui04_mechanical_capture_projection.json")
GUI04_MECHANICAL_CAPTURE_RECORD_SHA256 = "f9445c3eaefe4fc3b2979ad682cb5fa420ff2c6ab991e0e08331f64a833366b7"
GUI_RESIZE_RECORD = Path(__file__).with_name("prism_210_gui_resize_projection.json")
GUI_RESIZE_RECORD_SHA256 = "a23284c8789f9c6d586b2a03548259edab3577ebae7d6785bd5c5043bb0d15df"
INDUSTRIAL_TANK_CONTENT_RECORD_BYTES = Path(__file__).with_name("industrial_tank_content_projection.json").read_bytes()
GUI04_NATIVE_POINTER_RECORD = Path(__file__).with_name("prism_210_gui04_native_pointer_projection.json")
GUI04_NATIVE_POINTER_RECORD_SHA256 = "66f85eea4d2c95086553da5887f9d69a798b7b602e06fc0608a2575afbe9d4ff"
FITTED_NATIVE_QA_RECORD = Path(__file__).with_name("prism_210_fitted_native_qa_projection.json")
FITTED_NATIVE_QA_RECORD_SHA256 = "cf56a1e4fe1c4c764232cbda0947bd5ecdb74197b02fabd60e03fbe43c8ef759"
JAR_ARTWORK_CLEANUP_RECORD = Path(__file__).with_name("prism_219_jar_artwork_cleanup_projection.json")
JAR_ARTWORK_CLEANUP_RECORD_SHA256 = "7c0165e6bead0612f4005dba369c71de2775a5d249a044ab1de5fe3b1bd79350"
COMPACT_JAR_SCRIPT = ROOT / "gradle/compact-ordinary-jar.gradle"
COMPACT_JAR_SCRIPT_SHA256 = "549a06359505ddb0db73db86c26cc59c0403cca0272be54147ea03a235fae23d"
COMPACT_JAR_APPLY = b"\napply from: 'gradle/compact-ordinary-jar.gradle'\n"
COMPACT_JAR_BUILD_SHA256 = "af64958c5ace95a797e9d90204307b4e1292772f70444586e70eeaa41fe27f06"
SMELTER_HEAT_CHAMBER_GATE_RECORD = Path(__file__).with_name("prism_210_smelter_heat_chamber_gate_projection.json")
SMELTER_HEAT_CHAMBER_GATE_RECORD_SHA256 = "931ce2049af56e1746a21115d92251bed646e1278267b68e0c804f5aafbbdb04"
BASE_COMMIT = "d7dce0724698a069855d2284c758e8761edd17b6"
HEAD_COMMIT = "276cd7c0a13e7bfacc58921611c605fb0f2411d2"
FITTED_NATIVE_QA_RECORD_BYTES = FITTED_NATIVE_QA_RECORD.read_bytes()
JAR_ARTWORK_CLEANUP_RECORD_BYTES = JAR_ARTWORK_CLEANUP_RECORD.read_bytes()
SMELTER_HEAT_CHAMBER_GATE_RECORD_BYTES = SMELTER_HEAT_CHAMBER_GATE_RECORD.read_bytes()
SOLAR_R3_DEFAULT_RECORD_BYTES = SOLAR_R3_DEFAULT_RECORD.read_bytes()
FACTORY_STUDY_BUTTON_PRESS_RECORD_BYTES = FACTORY_STUDY_BUTTON_PRESS_RECORD.read_bytes()
FACTORY_PLACER_ROW_SELECTION_RECORD_BYTES = FACTORY_PLACER_ROW_SELECTION_RECORD.read_bytes()
RECORD_BYTES = RECORD.read_bytes()
LATE_VALIDATION_RECORD_BYTES = LATE_VALIDATION_RECORD.read_bytes()
FREEZER_NATIVE_PORT_RECORD_BYTES = FREEZER_NATIVE_PORT_RECORD.read_bytes()
FREEZER_RECOVERY_TOOLTIP_RECORD_BYTES = FREEZER_RECOVERY_TOOLTIP_RECORD.read_bytes()
FREEZER_RECOVERY_KEY_RECORD_BYTES = FREEZER_RECOVERY_KEY_RECORD.read_bytes()
FREEZER_ENERGY_SCISSOR_RECORD_BYTES = FREEZER_ENERGY_SCISSOR_RECORD.read_bytes()
FREEZER_QA_FOLLOWUP_RECORD_BYTES = FREEZER_QA_FOLLOWUP_RECORD.read_bytes()
ELECTRICAL_CONTROLS_RECORD_BYTES = ELECTRICAL_CONTROLS_RECORD.read_bytes()
ORDINARY_JAR_REPIN_RECORD_BYTES = ORDINARY_JAR_REPIN_RECORD.read_bytes()
ORDINARY_JAR_FOLLOWUP_REPIN_RECORD_BYTES = ORDINARY_JAR_FOLLOWUP_REPIN_RECORD.read_bytes()
ORDINARY_JAR_V5C_REPIN_RECORD_BYTES = ORDINARY_JAR_V5C_REPIN_RECORD.read_bytes()
GUI04_MECHANICAL_REPIN_RECORD_BYTES = GUI04_MECHANICAL_REPIN_RECORD.read_bytes()
GUI04_TFC_REPIN_RECORD_BYTES = GUI04_TFC_REPIN_RECORD.read_bytes()
SOLAR_GUI11_R3_RECORD_BYTES = SOLAR_GUI11_R3_RECORD.read_bytes()
GUI11_V5C_RECORD_BYTES = GUI11_V5C_RECORD.read_bytes()
V5C_NATIVE_FIT_RECORD_BYTES = V5C_NATIVE_FIT_RECORD.read_bytes()
GUI04_MECHANICAL_R1_RECORD_BYTES = GUI04_MECHANICAL_R1_RECORD.read_bytes()
GUI04_MECHANICAL_INPUT_RECORD_BYTES = GUI04_MECHANICAL_INPUT_RECORD.read_bytes()
GUI04_MECHANICAL_CAPTURE_RECORD_BYTES = GUI04_MECHANICAL_CAPTURE_RECORD.read_bytes()
GUI_RESIZE_RECORD_BYTES = GUI_RESIZE_RECORD.read_bytes()
GUI04_NATIVE_POINTER_RECORD_BYTES = GUI04_NATIVE_POINTER_RECORD.read_bytes()


def _record():
    if hashlib.sha256(RECORD_BYTES).hexdigest() != RECORD_SHA256:
        raise AssertionError("#210 candidate projection record changed")
    data = json.loads(RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-candidate-projection-v1":
        raise AssertionError("#210 candidate projection schema changed")
    if data.get("base_commit") != BASE_COMMIT or data.get("head_commit") != HEAD_COMMIT:
        raise AssertionError("#210 candidate projection commit range changed")
    return data


def _late_validation_record():
    if sha256(LATE_VALIDATION_RECORD_BYTES) != LATE_VALIDATION_RECORD_SHA256:
        raise AssertionError("#210 late validation projection record changed")
    data = json.loads(LATE_VALIDATION_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-late-validation-projection-v1":
        raise AssertionError("#210 late validation projection schema changed")
    if data.get("base_commit") != HEAD_COMMIT:
        raise AssertionError("#210 late validation projection base changed")
    return data


def _freezer_native_port_record():
    if sha256(FREEZER_NATIVE_PORT_RECORD_BYTES) != FREEZER_NATIVE_PORT_RECORD_SHA256:
        raise AssertionError("#210 Freezer native port projection record changed")
    data = json.loads(FREEZER_NATIVE_PORT_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-freezer-native-port-v1":
        raise AssertionError("#210 Freezer native port projection schema changed")
    if data.get("base_commit") != "e429a1fa1551c4532eb3e59d531ccf86570ff9b5":
        raise AssertionError("#210 Freezer native port projection base changed")
    return data


def _freezer_recovery_tooltip_record():
    if sha256(FREEZER_RECOVERY_TOOLTIP_RECORD_BYTES) != FREEZER_RECOVERY_TOOLTIP_RECORD_SHA256:
        raise AssertionError("#210 Freezer recovery tooltip projection record changed")
    data = json.loads(FREEZER_RECOVERY_TOOLTIP_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-freezer-recovery-tooltip-wrap-v1":
        raise AssertionError("#210 Freezer recovery tooltip projection schema changed")
    if data.get("base_commit") != "1a2963e3120987eee036007b209ef87cf70b44ae":
        raise AssertionError("#210 Freezer recovery tooltip projection base changed")
    return data


def _freezer_recovery_key_record():
    if sha256(FREEZER_RECOVERY_KEY_RECORD_BYTES) != FREEZER_RECOVERY_KEY_RECORD_SHA256:
        raise AssertionError("#210 Freezer recovery key projection record changed")
    data = json.loads(FREEZER_RECOVERY_KEY_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-freezer-recovery-key-stage-v1":
        raise AssertionError("#210 Freezer recovery key projection schema changed")
    if data.get("base_commit") != "d6ed3f6bf31190c8da5205ae9430354f78f6da29":
        raise AssertionError("#210 Freezer recovery key projection base changed")
    return data


def _freezer_energy_scissor_record():
    if sha256(FREEZER_ENERGY_SCISSOR_RECORD_BYTES) != FREEZER_ENERGY_SCISSOR_RECORD_SHA256:
        raise AssertionError("#210 Freezer FE scissor projection record changed")
    data = json.loads(FREEZER_ENERGY_SCISSOR_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-freezer-energy-scissor-v1":
        raise AssertionError("#210 Freezer FE scissor projection schema changed")
    if data.get("base_commit") != "b9fd7697645654633873a967eebaf2d61eda35ce":
        raise AssertionError("#210 Freezer FE scissor projection base changed")
    return data


def _freezer_qa_followup_record():
    if sha256(FREEZER_QA_FOLLOWUP_RECORD_BYTES) != FREEZER_QA_FOLLOWUP_RECORD_SHA256:
        raise AssertionError("#210 Freezer QA follow-up projection record changed")
    data = json.loads(FREEZER_QA_FOLLOWUP_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-freezer-qa-followup-v1":
        raise AssertionError("#210 Freezer QA follow-up projection schema changed")
    if data.get("base_commit") != "a5723c09d735bf5500586737c8a04ae97ff63e60":
        raise AssertionError("#210 Freezer QA follow-up projection base changed")
    return data


def _electrical_controls_record():
    if sha256(ELECTRICAL_CONTROLS_RECORD_BYTES) != ELECTRICAL_CONTROLS_RECORD_SHA256:
        raise AssertionError("#210 electrical controls projection record changed")
    data = json.loads(ELECTRICAL_CONTROLS_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-electrical-controls-v1":
        raise AssertionError("#210 electrical controls projection schema changed")
    if data.get("base_commit") != "366ecf2c9d7e74afcc6398b80cfa84896b74e819":
        raise AssertionError("#210 electrical controls projection base changed")
    return data


def _ordinary_jar_repin_record():
    if sha256(ORDINARY_JAR_REPIN_RECORD_BYTES) != ORDINARY_JAR_REPIN_RECORD_SHA256:
        raise AssertionError("#210 ordinary JAR repin projection record changed")
    data = json.loads(ORDINARY_JAR_REPIN_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-ordinary-jar-repin-v1":
        raise AssertionError("#210 ordinary JAR repin projection schema changed")
    if data.get("base_commit") != "f3189eb153a4c1ac31f9072be49a2c8872c0f1e6":
        raise AssertionError("#210 ordinary JAR repin projection base changed")
    return data


def _ordinary_jar_followup_repin_record():
    if sha256(ORDINARY_JAR_FOLLOWUP_REPIN_RECORD_BYTES) != ORDINARY_JAR_FOLLOWUP_REPIN_RECORD_SHA256:
        raise AssertionError("#210 ordinary JAR follow-up repin projection record changed")
    data = json.loads(ORDINARY_JAR_FOLLOWUP_REPIN_RECORD_BYTES)
    if data.get("schema") != "iedctr-prism-ordinary-jar-followup-repin-v1":
        raise AssertionError("#210 ordinary JAR follow-up repin projection schema changed")
    if data.get("base_commit") != "0c9299718701e9374b102617631f3b319d224bf3":
        raise AssertionError("#210 ordinary JAR follow-up repin projection base changed")
    return data


def _ordinary_jar_v5c_repin_record():
    if sha256(ORDINARY_JAR_V5C_REPIN_RECORD_BYTES) != ORDINARY_JAR_V5C_REPIN_RECORD_SHA256:
        raise AssertionError("#210 ordinary JAR V5C repin projection record changed")
    data = json.loads(ORDINARY_JAR_V5C_REPIN_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-ordinary-jar-v5c-repin-v1"
            or data.get("base_commit") != "372ad8d434977423182515a3bff2fbb2d7ae8f24"):
        raise AssertionError("#210 ordinary JAR V5C repin projection baseline changed")
    return data


def _gui04_mechanical_repin_record():
    if sha256(GUI04_MECHANICAL_REPIN_RECORD_BYTES) != GUI04_MECHANICAL_REPIN_RECORD_SHA256:
        raise AssertionError("#210 GUI04 mechanical repin projection record changed")
    data = json.loads(GUI04_MECHANICAL_REPIN_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-mechanical-repin-v1"
            or data.get("base_commit") != "7e53db8a776e9ff2cca1339d5509db9ee56ca874"):
        raise AssertionError("#210 GUI04 mechanical repin projection baseline changed")
    return data


def project_before_gui04_mechanical_repin(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove only the four observed-JAR hash replacements for historical checks."""
    source = project_before_fitted_native_qa(path, source)
    layer = _gui04_mechanical_repin_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 mechanical repin layer): " + path)
    # Older exact states remain validated by the existing immutable repin layers.
    return source


def _gui04_tfc_repin_record():
    if sha256(GUI04_TFC_REPIN_RECORD_BYTES) != GUI04_TFC_REPIN_RECORD_SHA256:
        raise AssertionError("#210 GUI04 TFC repin projection record changed")
    data = json.loads(GUI04_TFC_REPIN_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-tfc-repin-v1"
            or data.get("base_commit") != "7e53db8a776e9ff2cca1339d5509db9ee56ca874"):
        raise AssertionError("#210 GUI04 TFC repin projection baseline changed")
    return data


def project_before_gui04_tfc_repin(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove only the five observed-JAR TFC hash replacements for history."""
    source = project_before_fitted_native_qa(path, source)
    layer = _gui04_tfc_repin_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 TFC repin layer): " + path)
    return source


def project_before_ordinary_jar_v5c_repin(path: str, source: bytes) -> bytes:
    source = project_before_gui04_tfc_repin(path, source)
    source = project_before_gui04_mechanical_repin(path, source)
    layer = _ordinary_jar_v5c_repin_record()["files"].get(path)
    if layer is not None and sha256(source) == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    return source


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def _solar_gui11_r3_record():
    if sha256(SOLAR_GUI11_R3_RECORD_BYTES) != SOLAR_GUI11_R3_RECORD_SHA256:
        raise AssertionError("#210 Solar GUI11 r3 projection record changed")
    data = json.loads(SOLAR_GUI11_R3_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-solar-gui11-r3-projection-v1"
            or data.get("base_commit") != "05439f5aa9a5423d45721a4240b60284c237164f"):
        raise AssertionError("#210 Solar GUI11 r3 projection baseline changed")
    return data


def _gui11_v5c_record():
    if sha256(GUI11_V5C_RECORD_BYTES) != GUI11_V5C_RECORD_SHA256:
        raise AssertionError("#210 GUI11 V5-Corrigee projection record changed")
    data = json.loads(GUI11_V5C_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui11-v5c-source-projection-v1"
            or data.get("base_commit") != "2aa82b630ee4c5abd465daecb6d718bf731b36da"):
        raise AssertionError("#210 GUI11 V5-Corrigee projection base changed")
    return data


def _reverse_layer(path: str, source: bytes, layer: dict) -> bytes:
    if sha256(source) != layer["new_sha256"]:
        raise AssertionError("#210 projection candidate bytes changed: " + path)
    lines = source.decode("utf-8").splitlines(keepends=True)
    for hunk in reversed(layer["hunks"]):
        start, end = hunk["start"], hunk["end"]
        if "".join(lines[start:end]) != hunk["current"]:
            raise AssertionError("#210 projection hunk mismatch: " + path)
        lines[start:end] = hunk["previous"].splitlines(keepends=True)
    historical = "".join(lines).encode("utf-8")
    if sha256(historical) != layer["old_sha256"]:
        raise AssertionError("#210 projection bytes changed outside recorded hunks: " + path)
    return historical


def project_before_solar_gui11_r3(path: str, source: bytes) -> bytes:
    """Recover the exact pre-r3 implementation for historical Solar V2 checks."""
    source = project_before_solar_r3_default(path, source)
    layer = _solar_gui11_r3_record()["files"].get(path)
    if layer is not None and sha256(source) == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    return source


def _solar_r3_default_record():
    if sha256(SOLAR_R3_DEFAULT_RECORD_BYTES) != SOLAR_R3_DEFAULT_RECORD_SHA256:
        raise AssertionError("Solar R3 default projection record changed")
    data = json.loads(SOLAR_R3_DEFAULT_RECORD_BYTES)
    if (data.get("schema") != "iedctr-solar-gui11-r3-default-v1"
            or data.get("base_commit") != "90d3392bc81ef6c4e9b42f173371e93ce419998c"):
        raise AssertionError("Solar R3 default projection baseline changed")
    return data


def project_before_solar_r3_default(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Restore exact main bytes for historical receipts, never for runtime."""
    layer = _solar_r3_default_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if strict and digest != layer["old_sha256"]:
        raise AssertionError("Unrecognized Solar R3 default candidate bytes: " + path)
    return source


def _v5c_native_fit_record():
    if sha256(V5C_NATIVE_FIT_RECORD_BYTES) != V5C_NATIVE_FIT_RECORD_SHA256:
        raise AssertionError("#210 V5C native fit projection record changed")
    data = json.loads(V5C_NATIVE_FIT_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-v5c-native-fit-v1"
            or data.get("base_commit") != "6043e80fd9d8ce98a063f05b0e670a7a92479f51"):
        raise AssertionError("#210 V5C native fit projection base changed")
    return data


def _fitted_native_qa_record():
    if sha256(FITTED_NATIVE_QA_RECORD_BYTES) != FITTED_NATIVE_QA_RECORD_SHA256:
        raise AssertionError("#210 fitted native QA projection record changed")
    data = json.loads(FITTED_NATIVE_QA_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-fitted-native-qa-v1"
            or data.get("base_commit") != "111fdbeefae89e9dfee89696aea89ef10db85ee8"):
        raise AssertionError("#210 fitted native QA projection identity changed")
    return data


def _smelter_heat_chamber_gate_record():
    if sha256(SMELTER_HEAT_CHAMBER_GATE_RECORD_BYTES) != SMELTER_HEAT_CHAMBER_GATE_RECORD_SHA256:
        raise AssertionError("#218 Smelter heat-chamber projection record changed")
    data = json.loads(SMELTER_HEAT_CHAMBER_GATE_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-210-smelter-heat-chamber-gate-v1"
            or data.get("base_commit") != "8f077846939dfaab32ceb0107586db77269504cc"
            or data.get("source_commit") != "00bb9bf894397134ed5e4d79db1a41611d45c108"):
        raise AssertionError("#218 Smelter heat-chamber projection identity changed")
    return data


def project_before_smelter_heat_chamber_gate(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Reverse only the exact Smelter heat-chamber change before older #210 guards."""
    layer = _smelter_heat_chamber_gate_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    # The exact pre-fitted-native-QA blob is an older recorded state consumed by
    # existing #210 history entry points; keep it recognizable without admitting edits.
    fitted = _fitted_native_qa_record()["files"].get(path)
    if fitted is not None and digest == fitted["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 Smelter heat-chamber candidate bytes: " + path)
    return source


def _factory_placer_row_selection_record():
    if sha256(FACTORY_PLACER_ROW_SELECTION_RECORD_BYTES) != FACTORY_PLACER_ROW_SELECTION_RECORD_SHA256:
        raise AssertionError("Factory Placer row selection projection record changed")
    data = json.loads(FACTORY_PLACER_ROW_SELECTION_RECORD_BYTES)
    if (data.get("schema") != "iedctr-factory-placer-row-selection-projection-v1"
            or data.get("base_commit") != "53b336a28e9b488925502a9b2dcf776a192dedd0"):
        raise AssertionError("Factory Placer row selection projection identity changed")
    return data


def project_before_factory_placer_row_selection(path: str, source: bytes, *, strict: bool = False) -> bytes:
    source = project_before_smelter_heat_chamber_gate(path, source, strict=strict)
    layer = _factory_placer_row_selection_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if strict and digest != layer["old_sha256"]:
        raise AssertionError("Unrecognized #210 candidate bytes (Factory Placer row selection layer): " + path)
    return source


def project_before_fitted_native_qa(path: str, source: bytes, *, strict: bool = False) -> bytes:
    row_layer = _factory_placer_row_selection_record()["files"].get(path)
    if row_layer is not None:
        comparison_only = row_layer.get("comparison_only", False)
        # A direct historical byte comparison can inspect the older renderer.
        # The cumulative allowlist must still leave that runtime file alone.
        if strict or not comparison_only:
            source = project_before_factory_placer_row_selection(path, source, strict=comparison_only)
    source = project_before_solar_r3_default(path, source)
    source = project_before_smelter_heat_chamber_gate(path, source, strict=strict)
    layer = _fitted_native_qa_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest != layer["old_sha256"] and strict:
        raise AssertionError("Unrecognized #210 candidate bytes (fitted native QA): " + path)
    return source


def _gui_resize_record():
    if sha256(GUI_RESIZE_RECORD_BYTES) != GUI_RESIZE_RECORD_SHA256:
        raise AssertionError("#210 GUI resize projection record changed")
    data = json.loads(GUI_RESIZE_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui-resize-v1"
            or data.get("base_commit") != "a061ece2ff72ff2bca7a8d5fa5185f5f4d886253"
            or data.get("code_commit") != "99018406eadaa15a425bbcec7075187ade2c1f59"):
        raise AssertionError("#210 GUI resize projection identity changed")
    return data


def project_before_gui_resize(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove the exact resize delta before projecting any older GUI layer."""
    source = project_before_fitted_native_qa(path, source)
    layer = _gui_resize_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI resize layer): " + path)
    # Older byte sequences remain subject to the guards for their own layer.
    return source


def _gui04_native_pointer_record():
    if sha256(GUI04_NATIVE_POINTER_RECORD_BYTES) != GUI04_NATIVE_POINTER_RECORD_SHA256:
        raise AssertionError("#210 GUI04 native pointer projection record changed")
    data = json.loads(GUI04_NATIVE_POINTER_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-native-pointer-v1"
            or data.get("base_commit") != "2d6399dfa46b94d5503006423af10d6f70abd569"):
        raise AssertionError("#210 GUI04 native pointer projection baseline changed")
    return data


def project_before_gui04_native_pointer(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove only the exact harness pointer preparation delta for history."""
    source = project_before_gui_resize(path, source)
    layer = _gui04_native_pointer_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 native pointer layer): " + path)
    return source


def _gui04_mechanical_capture_record():
    if sha256(GUI04_MECHANICAL_CAPTURE_RECORD_BYTES) != GUI04_MECHANICAL_CAPTURE_RECORD_SHA256:
        raise AssertionError("#210 GUI04 mechanical capture projection record changed")
    data = json.loads(GUI04_MECHANICAL_CAPTURE_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-mechanical-capture-v1"
            or data.get("base_commit") != "12770e4c878e89efb5cf48d5be85fa595a469dc7"):
        raise AssertionError("#210 GUI04 mechanical capture projection baseline changed")
    return data


def project_before_gui04_mechanical_capture(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove only the exact harness capture barrier for historical checks."""
    source = project_before_gui04_native_pointer(path, source)
    layer = _gui04_mechanical_capture_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 mechanical capture layer): " + path)
    return source


def _gui04_mechanical_input_record():
    if sha256(GUI04_MECHANICAL_INPUT_RECORD_BYTES) != GUI04_MECHANICAL_INPUT_RECORD_SHA256:
        raise AssertionError("#210 GUI04 mechanical input projection record changed")
    data = json.loads(GUI04_MECHANICAL_INPUT_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-mechanical-input-v1"
            or data.get("base_commit") != "7e53db8a776e9ff2cca1339d5509db9ee56ca874"):
        raise AssertionError("#210 GUI04 mechanical input projection baseline changed")
    return data


def project_before_gui04_mechanical_input(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Recover the exact pre-fix harness bytes, never replace runtime inputs."""
    source = project_before_gui04_mechanical_capture(path, source)
    layer = _gui04_mechanical_input_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 mechanical input layer): " + path)
    return source


def _gui04_mechanical_r1_record():
    if sha256(GUI04_MECHANICAL_R1_RECORD_BYTES) != GUI04_MECHANICAL_R1_RECORD_SHA256:
        raise AssertionError("#210 GUI04 mechanical R1 projection record changed")
    data = json.loads(GUI04_MECHANICAL_R1_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-gui04-mechanical-r1-v1"
            or data.get("base_commit") != "317535e759e0d64d709b38d500a3ad3bf331b27c"):
        raise AssertionError("#210 GUI04 mechanical R1 projection baseline changed")
    return data


def project_before_gui04_mechanical_r1(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Recover exact pre-R1 bytes only for historical guards, never for runtime."""
    source = project_before_gui04_mechanical_input(path, source)
    layer = _gui04_mechanical_r1_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI04 mechanical R1 layer): " + path)
    # Older exact states remain owned by their original immutable records.
    return source


def _factory_study_button_press_record():
    if sha256(FACTORY_STUDY_BUTTON_PRESS_RECORD_BYTES) != FACTORY_STUDY_BUTTON_PRESS_RECORD_SHA256:
        raise AssertionError("Factory Study button press projection record changed")
    data = json.loads(FACTORY_STUDY_BUTTON_PRESS_RECORD_BYTES)
    if (data.get("schema") != "iedctr-factory-study-button-press-projection-v1"
            or data.get("base_commit") != "c4c3e3ee7c85188577d6f11e7e50a9c42725b0ff"
            or data.get("code_commit") != "e5bb9e7f51a2c6dd7c3dbae7c3f5a0400b8d3c0c"):
        raise AssertionError("Factory Study button press projection identity changed")
    return data


def project_before_factory_study_button_press(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Project only the exact #215 screen delta back to the pre-press bytes."""
    layer = _factory_study_button_press_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if strict and digest != layer["old_sha256"]:
        raise AssertionError("Unrecognized #210 candidate bytes (Factory Study button press layer): " + path)
    return source


def project_before_v5c_native_fit(path: str, source: bytes) -> bytes:
    from tank_v2_locale_projection import project
    from tank_v2_test_projection import project as project_test
    source = project_test(path, project(path, source))
    source = project_before_factory_study_button_press(path, source)
    source = project_before_gui04_mechanical_r1(path, source)
    source = project_before_industrial_tanks(path, source)
    layer = _v5c_native_fit_record()["files"].get(path)
    if layer is not None and sha256(source) == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    return source


def project_before_gui11_v5c(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Remove only the exact V5-Corrigee GUI11 integration top layer."""
    source = project_before_v5c_native_fit(path, source)
    source = project_before_ordinary_jar_v5c_repin(path, source)
    layer = _gui11_v5c_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if digest == layer["old_sha256"]:
        return source
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (GUI11 V5-Corrigee layer): " + path)
    return source


def _industrial_tank_content_record():
    record = INDUSTRIAL_TANK_CONTENT_RECORD_BYTES
    if sha256(record) != "87e5f2f0c5321f0697e30b6b0d3579edfa1da5c73d879284c9904289388a8953":
        raise AssertionError("Industrial tank content projection record changed")
    data = json.loads(record)
    if (data["schema"] != "iedctr-industrial-tank-content-projection-v1"
            or data["base_commit"] != "69ab1a5aab9e48701249a6dce9f8cafd4aa1174b"):
        raise AssertionError("Industrial tank content projection identity changed")
    return data


def project_before_industrial_tanks(path: str, source: bytes, *, strict: bool = False) -> bytes:
    layer = _industrial_tank_content_record()["files"].get(path)
    if layer is None:
        return source
    digest = sha256(source)
    if digest == layer["new_sha256"]:
        return _reverse_layer(path, source, layer)
    if strict and digest != layer["old_sha256"]:
        raise AssertionError("Unrecognized industrial tank candidate bytes: " + path)
    return source


def _jar_artwork_cleanup_record():
    if sha256(JAR_ARTWORK_CLEANUP_RECORD_BYTES) != JAR_ARTWORK_CLEANUP_RECORD_SHA256:
        raise AssertionError("#219 JAR artwork cleanup projection record changed")
    data = json.loads(JAR_ARTWORK_CLEANUP_RECORD_BYTES)
    if (data.get("schema") != "iedctr-prism-219-jar-artwork-cleanup-projection-v1"
            or data.get("base_commit") != "4c3f2d04a192506943e145fe7773c75edc0fdb86"
            or data.get("source_commit") != "de65acf0dda2c46943aa6bd7817faecf35ee5a5a"):
        raise AssertionError("#219 JAR artwork cleanup projection identity changed")
    return data


def project_before_jar_artwork_cleanup(path: str, source: bytes) -> bytes:
    """Reverse the exact #219 build input before the historical #210 checks."""
    if path == "build.gradle":
        layer = _jar_artwork_cleanup_record()["files"][path]
        if sha256(source) == COMPACT_JAR_BUILD_SHA256:
            if sha256(COMPACT_JAR_SCRIPT.read_bytes()) != COMPACT_JAR_SCRIPT_SHA256:
                raise AssertionError("Ordinary JAR compression script changed")
            source = source.removesuffix(COMPACT_JAR_APPLY)
            if sha256(source) != layer["new_sha256"]:
                raise AssertionError("Ordinary JAR compression did not project to #219")
        if sha256(source) == layer["new_sha256"]:
            return _reverse_layer(path, source, layer)
    # Leave older exact inputs and unrecognized edits to the existing #210 guards.
    return source


def project_current_candidate(path: str, source: bytes, *, strict: bool = False) -> bytes:
    """Project an exact recorded candidate state back to its #210 base.

    Unknown bytes pass through by default so an older isolated candidate can still
    be checked by its own fail-closed validator. Call with strict=True in tests
    that specifically validate this candidate's recorded state.
    """
    from tank_v2_locale_projection import project
    source = project(path, source, strict=strict)
    from tank_v2_locale_projection import project
    from tank_v2_test_projection import project as project_test
    source = project_test(path, project(path, source))
    source = project_before_jar_artwork_cleanup(path, source)
    source = project_before_smelter_heat_chamber_gate(path, source, strict=strict)
    solar_default = _solar_r3_default_record()["files"].get(path)
    solar_default_reversed = solar_default is not None and sha256(source) in (
        solar_default["new_sha256"], solar_default["old_sha256"]
    )
    source = project_before_gui04_mechanical_input(path, source)
    mechanical = _gui04_mechanical_r1_record()["files"].get(path)
    mechanical_reversed = mechanical is not None and sha256(source) in (
        mechanical["new_sha256"], mechanical["old_sha256"]
    )
    source = project_before_gui04_mechanical_r1(path, source)
    source = project_before_factory_study_button_press(path, source)
    gui11_v5c = _gui11_v5c_record()["files"].get(path)
    gui11_v5c_digest = sha256(source)
    gui11_v5c_reversed = gui11_v5c is not None and gui11_v5c_digest in (
        gui11_v5c["new_sha256"], gui11_v5c["old_sha256"]
    )
    # Older historical tests may intentionally supply an exact pre-V5 layer.
    # Let those immutable layers validate that state; current-candidate strict
    # rejection still happens at the layer that actually owns the path.
    source = project_before_gui11_v5c(path, source, strict=False)
    source = project_before_solar_gui11_r3(path, source)
    followup_repin = _ordinary_jar_followup_repin_record()["files"].get(path)
    followup_repin_reversed = False
    if followup_repin is not None:
        if sha256(source) == followup_repin["new_sha256"]:
            source = _reverse_layer(path, source, followup_repin)
            followup_repin_reversed = True
        elif sha256(source) == followup_repin["old_sha256"]:
            followup_repin_reversed = True
        # Older exact states pass through this layer and are checked by the
        # historical repin/projection layers below. These paths are shared with
        # the prior repin, which rejects any unrecorded bytes in strict mode.
    repin = _ordinary_jar_repin_record()["files"].get(path)
    repin_reversed = False
    if repin is not None:
        if sha256(source) == repin["new_sha256"]:
            source = _reverse_layer(path, source, repin)
            repin_reversed = True
        elif sha256(source) == repin["old_sha256"]:
            repin_reversed = True
        elif strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    electrical = _electrical_controls_record()["files"].get(path)
    electrical_reversed = False
    if electrical is not None:
        if sha256(source) == electrical["new_sha256"]:
            source = _reverse_layer(path, source, electrical)
            electrical_reversed = True
        elif sha256(source) == electrical["old_sha256"]:
            electrical_reversed = True
        elif strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    followup = _freezer_qa_followup_record()["files"].get(path)
    followup_reversed = False
    if followup is not None:
        if sha256(source) == followup["new_sha256"]:
            source = _reverse_layer(path, source, followup)
            followup_reversed = True
        elif sha256(source) == followup["old_sha256"]:
            followup_reversed = True
        elif strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    scissor = _freezer_energy_scissor_record()["files"].get(path)
    scissor_reversed = False
    if scissor is not None:
        if sha256(source) == scissor["new_sha256"]:
            source = _reverse_layer(path, source, scissor)
            scissor_reversed = True
        elif strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    recovery_key = _freezer_recovery_key_record()["files"].get(path)
    recovery_key_reversed = False
    if recovery_key is not None:
        if sha256(source) == recovery_key["new_sha256"]:
            source = _reverse_layer(path, source, recovery_key)
            recovery_key_reversed = True
        elif strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    recovery_tooltip = _freezer_recovery_tooltip_record()["files"].get(path)
    recovery_tooltip_reversed = False
    if recovery_tooltip is not None:
        if sha256(source) == recovery_tooltip["new_sha256"]:
            source = _reverse_layer(path, source, recovery_tooltip)
            recovery_tooltip_reversed = True
        elif strict and not recovery_key_reversed:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    port = _freezer_native_port_record()["files"].get(path)
    port_reversed = False
    if port is not None:
        if sha256(source) == port["new_sha256"]:
            source = _reverse_layer(path, source, port)
            port_reversed = True
        elif strict and not (recovery_tooltip_reversed or recovery_key_reversed):
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
    record = _record()["files"].get(path)
    if record is None:
        # A few native validation files are new after the pinned #210 history
        # range. Admit only an exact late-layer projection with its source commit
        # explicitly pinned; all other unknown paths remain fail-closed in strict
        # mode and pass through untouched for legacy layer composition.
        late = _late_validation_record()["files"].get(path)
        if late is not None and late.get("previous_source_commit"):
            if sha256(source) == late["new_sha256"]:
                return _reverse_layer(path, source, late)
            if strict:
                raise AssertionError("Unrecognized #210 late validation bytes: " + path)
        if strict:
            if not solar_default_reversed and not mechanical_reversed and not gui11_v5c_reversed and not followup_repin_reversed and not repin_reversed and not electrical_reversed and not followup_reversed and not scissor_reversed and not port_reversed and not recovery_tooltip_reversed and not recovery_key_reversed:
                raise AssertionError("Path is outside the #210 projection allowlist: " + path)
        return source
    digest = sha256(source)
    states = record["states"]
    current = source
    state_index = next((i for i in range(len(states) - 1, -1, -1)
                        if states[i]["sha256"] == digest), None)
    if state_index is None:
        late = _late_validation_record()["files"].get(path)
        if late is not None and digest == late["new_sha256"]:
            if late["old_sha256"] != states[-1]["sha256"]:
                raise AssertionError("#210 late validation projection is detached from the recorded candidate: " + path)
            current = _reverse_layer(path, current, late)
            if sha256(current) != states[-1]["sha256"]:
                raise AssertionError("#210 late validation projection did not return to the exact recorded candidate: " + path)
            digest = sha256(current)
            state_index = len(states) - 1
    if state_index is None:
        if strict:
            raise AssertionError("Unrecognized #210 candidate bytes: " + path)
        return source
    commit_to_layer = {layer["commit"]: layer for layer in record["layers"]}
    for i in range(state_index, 0, -1):
        current_sha = states[i]["sha256"]
        previous_sha = states[i - 1]["sha256"]
        layer = commit_to_layer.get(states[i]["commit"])
        if layer is None:
            if current_sha != previous_sha or sha256(current) != current_sha:
                raise AssertionError("Unrecorded #210 change: " + path)
            continue
        if layer["old_sha256"] != previous_sha or layer["new_sha256"] != current_sha:
            raise AssertionError("#210 projection layer linkage changed: " + path)
        current = _reverse_layer(path, current, layer)
    if sha256(current) != states[0]["sha256"]:
        raise AssertionError("#210 base projection mismatch: " + path)
    return current


def project_file_from_root(path: str, *, strict: bool = True) -> bytes:
    """Read the current file and return its exact d7dce072 historical view."""
    source = (ROOT / path).read_bytes()
    return project_current_candidate(path, source, strict=strict)


def expected_current_sha256(path: str) -> str | None:
    """Return the pinned final candidate blob identity for an allowed path."""
    from tank_v2_test_projection import PATH as TANK_TEST_PATH, CURRENT as TANK_TEST_SHA
    if path == TANK_TEST_PATH:
        return TANK_TEST_SHA
    from tank_v2_locale_projection import RECORDS
    if path in RECORDS:
        return RECORDS[path]["current"]
    if path == "build.gradle":
        return COMPACT_JAR_BUILD_SHA256
    smelter_gate = _smelter_heat_chamber_gate_record()["files"].get(path)
    if smelter_gate is not None:
        return smelter_gate["new_sha256"]
    placer_row_selection = _factory_placer_row_selection_record()["files"].get(path)
    if placer_row_selection is not None and not placer_row_selection.get("comparison_only"):
        return placer_row_selection["new_sha256"]
    factory_button_press = _factory_study_button_press_record()["files"].get(path)
    if factory_button_press is not None:
        return factory_button_press["new_sha256"]
    solar_default = _solar_r3_default_record()["files"].get(path)
    if solar_default is not None:
        return solar_default["new_sha256"]
    fitted_qa = _fitted_native_qa_record()["files"].get(path)
    if fitted_qa is not None:
        return fitted_qa["new_sha256"]
    gui_resize = _gui_resize_record()["files"].get(path)
    if gui_resize is not None:
        return gui_resize["new_sha256"]
    industrial_tank = _industrial_tank_content_record()["files"].get(path)
    if industrial_tank is not None:
        return industrial_tank["new_sha256"]
    native_pointer = _gui04_native_pointer_record()["files"].get(path)
    if native_pointer is not None:
        return native_pointer["new_sha256"]
    mechanical_capture = _gui04_mechanical_capture_record()["files"].get(path)
    if mechanical_capture is not None:
        return mechanical_capture["new_sha256"]
    mechanical_input = _gui04_mechanical_input_record()["files"].get(path)
    if mechanical_input is not None:
        return mechanical_input["new_sha256"]
    tfc_repin = _gui04_tfc_repin_record()["files"].get(path)
    if tfc_repin is not None:
        return tfc_repin["new_sha256"]
    mechanical_repin = _gui04_mechanical_repin_record()["files"].get(path)
    if mechanical_repin is not None:
        return mechanical_repin["new_sha256"]
    mechanical = _gui04_mechanical_r1_record()["files"].get(path)
    if mechanical is not None:
        return mechanical["new_sha256"]
    native_fit = _v5c_native_fit_record()["files"].get(path)
    if native_fit is not None:
        return native_fit["new_sha256"]
    v5c_repin = _ordinary_jar_v5c_repin_record()["files"].get(path)
    if v5c_repin is not None:
        return v5c_repin["new_sha256"]
    gui11_v5c = _gui11_v5c_record()["files"].get(path)
    if gui11_v5c is not None:
        return gui11_v5c["new_sha256"]
    solar_gui11 = _solar_gui11_r3_record()["files"].get(path)
    if solar_gui11 is not None:
        return solar_gui11["new_sha256"]
    followup_repin = _ordinary_jar_followup_repin_record()["files"].get(path)
    if followup_repin is not None:
        return followup_repin["new_sha256"]
    repin = _ordinary_jar_repin_record()["files"].get(path)
    if repin is not None:
        return repin["new_sha256"]
    electrical = _electrical_controls_record()["files"].get(path)
    if electrical is not None:
        return electrical["new_sha256"]
    followup = _freezer_qa_followup_record()["files"].get(path)
    if followup is not None:
        return followup["new_sha256"]
    scissor = _freezer_energy_scissor_record()["files"].get(path)
    if scissor is not None:
        return scissor["new_sha256"]
    recovery_key = _freezer_recovery_key_record()["files"].get(path)
    if recovery_key is not None:
        return recovery_key["new_sha256"]
    recovery_tooltip = _freezer_recovery_tooltip_record()["files"].get(path)
    if recovery_tooltip is not None:
        return recovery_tooltip["new_sha256"]
    port = _freezer_native_port_record()["files"].get(path)
    if port is not None:
        return port["new_sha256"]
    record = _record()["files"].get(path)
    if record is None:
        return None
    late = _late_validation_record()["files"].get(path)
    return record["states"][-1]["sha256"] if late is None else late["new_sha256"]
