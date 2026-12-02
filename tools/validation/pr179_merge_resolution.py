"""Pin the reviewed PR179 conflict result to its exact two source commits."""
import hashlib
import json
from functools import lru_cache
from pathlib import Path
import subprocess


MAIN_COMMIT = '91fd1dd64bad2af3dd86d419def2a4ca329bbf01'
PR_COMMIT = '36787b2f13b04312f2f0a00e45592b3fef331800'
MERGE_RESOLUTION_RECORD = {
    'main_commit': MAIN_COMMIT,
    'pr_commit': PR_COMMIT,
    'files': {
        '.github/workflows/block-breaker-packaged.yml': '7e0f39eca1e2d598782ecd2ebe7be3e7e8b249659a32368db3ff1e5446165d0f',
        '.github/workflows/fluid-gestures-native.yml': '43d8fc5ce79ebcb7c952773c273b49b80b0abdb32a6b96fcf010c93a7a33f807',
        'docs/testing/block-breaker-text-free.md': 'ae34c95363f7d9c2b758a8f58331b94c69700997ee1a4f489b43f07ff5caa4af',
        'docs/testing/milking-qualification/production-pins.json': '2a6bb36416f9b6506f9c4b15da0c5b8ec76faf3392886c6594173a62d4f5be0b',
        'docs/testing/solar-v2-reference/preserved-baseline-sha256.json': '0d0971ccbefda10481e9a7ce0b0bc75bd04f2eae21b052a53adb8696c37a042b',
        'src/main/java/com/oblixorprime/engineersdecorreforged/ModBlocks.java': '6f70b18b025bfb070e99f97306cb3fa550a056ee0371d2ed254c20673b6e6585',
        'src/factoryPlacerNativeValidation/java/com/oblixorprime/iedctrtest/factoryplacer/BlockBreakerPackagedValidation.java': 'b7927d41f0860ef491adc4bf81099650860e497f3cb34d5c36e3f6ed29bbcf80',
        'src/main/java/com/oblixorprime/engineersdecorreforged/client/MachineScreen.java': '4a1ce4620965fa1a842673b12e804dc5ed2c9bcd3f025519f67f7541dbbe24d7',
        'src/main/java/com/oblixorprime/engineersdecorreforged/client/RedesignedMachineArtwork.java': '29a3c271ab8edac6e2c032279320266b94db3a28d044576d1771edf8fe530267',
        'src/main/java/com/oblixorprime/engineersdecorreforged/gametest/MachineGuiGameTests.java': '3eb9be6bdfd6decc26cb9f16d9e5dd981df782f9e63f8f453b3f2ffa71dac9d1',
        'src/main/java/com/oblixorprime/engineersdecorreforged/menu/MachineMenu.java': '950567ef902d56b19e92ba09f6cfa0afb4088e3e851d8624ea7924fc44cb2d0e',
        'src/main/java/com/oblixorprime/engineersdecorreforged/utility/MachineBlockEntity.java': '6843b69d0a6ee2efd74c13e02582c677d40cbad1c690e5bd20c824c9850901ae',
        'src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/en_us.json': '236caa4f82a5caf15e6450ed119b5fc3b334766f0b6078bfa221928afe2c39af',
        'src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/fr_ca.json': 'bda6e38f536b83317614ff2d332c1376ea7b582c450b69801b69445131ce6dff',
        'src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang/fr_fr.json': 'c298dbc682279c22887c71f7c659d1db5254329bf116187d93606d1556b73c50',
        'tools/validation/block_breaker_packaged_native.py': 'c0ce17d039a854ce9449adc90be0e7cfab23595e8e1c560a8a51ef0c0918f7c8',
        'tools/validation/check_milking_qualification.py': '2d19c604d5e4b26933eac15db49fcf5d82695423132147f8b3e1ae494c4f161b',
        'tools/validation/check_solar_v2_reference_wiring.py': 'f1031efccefbeca513351f21a975d15039db1197095330af3deecf7b426cd65b',
        'tools/validation/fixtures/block_breaker/BreakerTextProbe.java.in': 'd2d706d0c33bc3f5e1e1f5631f1ec01dad8027a4dbeac8c8116af77de721c883',
        'tools/validation/freezer_v5_reconciliation.py': '95a3c1ebe47c4b81a3f6ab8d8b6eb7f6ba00208b0d02f34d2bd44763b3301661',
        'tools/validation/solar_cell_integration.py': '10aa2fe0fe218f3bf2f691f7f9ea013bcc88ce4dacc6d0e51448d81713b01c80',
        'tools/validation/test_accumulator_tooltip_wrap.py': 'cd3f6ea7a8cd48346a32a80d1df5101d4417d3d7462ec54ad0512147c7692d17',
        'tools/validation/test_block_breaker_packaged_native.py': '3529e885f8276f660afa44af7ce0611a56478463f642b4595b7474a4d20a18a7',
        'tools/validation/test_factory_tooltip_wrap.py': 'cdb1bd5cc3a656995112541446b64b85bad61a33be4f53de4146843a64769227',
        'tools/validation/test_freezer_v5_reconciliation.py': '014a4da4b82865526e9779cc5635e7a19b6cde258c853b49005e7c3d0cbf77ca',
        'tools/validation/test_milking_qualification_native.py': '8c5b2d2ab8fc09b9e7e1d5fd2e0ff979b18d76fa60f8b718546988ab890cbc1f',
        'tools/validation/test_tree_integration_preservation.py': '705df9c7f369f23e5ec95e8e8f7d8a5090ad332994fa9ad4f64cd3be3694f2ce',
        'tools/validation/tree_integration_preservation.py': '48bc5947d5236be1061e9ef00583655e0159047a18c142b11251e54f487aa8a3',
    },
}
RECORD_SHA256 = '7e266375b4c7364ed8ac7dfa2a8358ffb8f732431ef1b6dfffe0965814587c10'
POST_MERGE_OVERLAYS = {
    'tools/validation/fixtures/block_breaker/BreakerTextProbe.java.in': {
        'merge_sha256': MERGE_RESOLUTION_RECORD['files'][
            'tools/validation/fixtures/block_breaker/BreakerTextProbe.java.in'
        ],
        'current_sha256': 'cc4e90c37376cfd0994597b65c68ab88ee84c90a05e7a31313143922cc0c9d06',
        'addition': (
            '         contains(screen.at(219, 72), "tooltip.lubricant[fluid.name[]", "V5C lubricant name and amount retained");\n'
            '         contains(screen.at(219, 72), "tooltip.lubricant_mode[mode.normal[], cycle.next[], 30]", "V5C normal next-cycle state and duration retained");\n'
            '         contains(screen.at(219, 72), "tooltip.lubricant_use[10]", "V5C accelerated lubricant cost retained");\n'
            '         contains(screen.at(219, 72), "tooltip.lubricant_fe[400]", "V5C per-block FE cost retained");\n'
        ),
        'original': '         contains(screen.at(219, 72), "tooltip.fluid_unavailable", "V5C fluid caveat retained");\n',
    },
    '.github/workflows/barrel-reference-validation.yml': {
        'merge_sha256': '05ce91e72275f701fbb75d6e8ecbe0b9b8b26592fffb72ffa9fa40ae711bb7ab',
        'current_sha256': 'e3770ad9de0d2c6d32271f1aacdf4f14a8ab1184f81a03f181e2afe2da338115',
        'addition': '          fetch-depth: 0\n',
    },
}
POST_MERGE_OVERLAYS_SHA256 = 'f711e8d82e588bf97eb56c0092ccd9b1585b3441c7cfbcece0f6f8b93096632f'


def _repo_root(root=None):
    return Path(root) if root is not None else Path(__file__).resolve().parents[2]


def _digest(data):
    return hashlib.sha256(data).hexdigest()


def _record_digest():
    return _digest(json.dumps(MERGE_RESOLUTION_RECORD, sort_keys=True, separators=(',', ':')).encode())


def _post_merge_overlays_digest():
    return _digest(json.dumps(POST_MERGE_OVERLAYS, sort_keys=True, separators=(',', ':')).encode())


@lru_cache(maxsize=None)
def _read_parent(root, commit, path):
    try:
        return subprocess.check_output(['git', 'show', f'{commit}:{path}'], cwd=root, stderr=subprocess.PIPE)
    except subprocess.CalledProcessError as error:
        raise AssertionError(f'PR179 merge parent blob is unavailable: {commit}:{path}') from error


def current_merge_hash(path):
    overlay = POST_MERGE_OVERLAYS.get(path)
    return overlay['current_sha256'] if overlay is not None else MERGE_RESOLUTION_RECORD['files'].get(path)


def _merge_resolution_bytes(path, data):
    expected = MERGE_RESOLUTION_RECORD['files'].get(path)
    overlay = POST_MERGE_OVERLAYS.get(path)
    if expected is None and overlay is not None:
        expected = overlay['merge_sha256']
    if expected is None:
        return None
    if _digest(data) == expected:
        return data
    if overlay is None or overlay['merge_sha256'] != expected:
        return None
    if _digest(data) != overlay['current_sha256']:
        return None
    addition = overlay['addition'].encode()
    if data.count(addition) != 1:
        return None
    projected = data.replace(addition, overlay.get('original', '').encode(), 1)
    return projected if _digest(projected) == expected else None


def is_merge_result(path, data):
    return _merge_resolution_bytes(path, data) is not None


def project_pr179_branch(path, data):
    """Recover the exact PR head bytes before applying its existing pinned layers."""
    if _merge_resolution_bytes(path, data) is None:
        return None
    return _read_parent(_repo_root(), PR_COMMIT, path)


def project_latest_main(path, data):
    """Read the exact merge base parent for latest-main historical projections."""
    if _merge_resolution_bytes(path, data) is None:
        return data
    return _read_parent(_repo_root(), MAIN_COMMIT, path)


def is_latest_main_snapshot(path, data):
    """Recognize unchanged files directly inherited from the pinned base parent."""
    try:
        return _digest(data) == _digest(_read_parent(_repo_root(), MAIN_COMMIT, path))
    except AssertionError:
        return False


def _is_ancestor(root, commit):
    result = subprocess.run(['git', 'merge-base', '--is-ancestor', commit, 'HEAD'], cwd=root,
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if result.returncode == 0:
        return True
    merge_head = subprocess.run(['git', 'rev-parse', '--verify', '-q', 'MERGE_HEAD'], cwd=root,
                                capture_output=True, text=True)
    return merge_head.returncode == 0 and merge_head.stdout.strip() == commit


def assert_merge_resolution(root):
    """Require both pinned parents and every manually/automatically integrated PR file."""
    root = _repo_root(root)
    assert _record_digest() == RECORD_SHA256, 'PR179 merge-resolution record changed'
    assert _post_merge_overlays_digest() == POST_MERGE_OVERLAYS_SHA256, 'PR179 post-merge overlay record changed'
    for commit in (MAIN_COMMIT, PR_COMMIT):
        assert _is_ancestor(root, commit), 'PR179 merge parent is missing from the current history: ' + commit
    for path, expected in MERGE_RESOLUTION_RECORD['files'].items():
        projected = _merge_resolution_bytes(path, (root / path).read_bytes())
        assert projected is not None and _digest(projected) == expected, 'PR179 merge-resolution bytes changed: ' + path
        _read_parent(root, MAIN_COMMIT, path)
        _read_parent(root, PR_COMMIT, path)
