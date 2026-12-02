#!/usr/bin/env python3
"""Ordinary-JAR Solar qualification in a fresh nonce-owned integrated world."""
from __future__ import annotations
import argparse
import hashlib
import json
import math
import os
from pathlib import Path
import re
import secrets
import shutil
import struct
import subprocess
import sys
import tempfile
import zlib
from client_mixin_smoke import FATAL_PATTERN, SmokeFailure, run_bounded

SUITE = "native-solar-v2-reference-v3"
ART_SHA = "c79e63d9761f8c8f3248e05266244bc88e26282d2fc97607a5fe530a54b23daa"
R3_SUITE = "native-solar-gui11-r3-v1"
R3_ART_SHA = "40630bd8360abb4c21170db2fca6d098359319225c5050b7c8783d8a50b01385"
R3_METER = tuple(coordinate * 22 / 93 for coordinate in (887, 499, 1072, 523))
R3_CANVAS = (1312 * 22 / 93, 1199 * 22 / 93)
R3_SLOT_ORIGINS = ((224, 76),) + tuple(
    (x, y) for y in (159, 182, 205) for x in (57, 80, 103, 125, 148, 170, 192, 215, 237)
) + tuple((x, 238) for x in (57, 80, 103, 125, 147, 170, 192, 214, 237))
SCREEN_CLASS = "com.oblixorprime.engineersdecorreforged.client.SolarV2ReferenceScreen"
CASES = {"all_37_pickup_return_server_confirmed", "native_empty_half_full_fe",
         "close_reaches_server", "reopen_preserves_energy_and_geometry"}
CAPTURES = {"empty.png": 0, "half.png": 1, "full.png": 2}
CASES.add("cell_acceptance_and_real_fe_charging_server_confirmed")


def f32(value: float) -> float:
    return struct.unpack(">f", struct.pack(">f", value))[0]


def canvas_geometry(r3: bool):
    return (R3_CANVAS, R3_METER) if r3 else ((418, 418), (49, 196, 332, 208))


def expected_geometry(width: int, height: int, gui_scale: int, *, r3=False) -> tuple[dict, float, tuple[int, int, int, int]]:
    if (type(width) is not int or type(height) is not int or width < 320 or height < 240
            or type(gui_scale) is not int or gui_scale not in (1, 2, 3)
            or width // gui_scale < 320 or height // gui_scale < 240):
        raise SmokeFailure("Requested viewport cannot support the explicit GUI scale")
    gw, gh = math.ceil(width / gui_scale), math.ceil(height / gui_scale)
    viewport = dict(requested_gui_scale=gui_scale, actual_gui_scale=gui_scale,
                    gui_width=gw, gui_height=gh, framebuffer_width=width, framebuffer_height=height)
    # Match Java's float fit/origin rounding, including its nextDown guard.
    (cw, ch), (left, top, right, bottom) = canvas_geometry(r3)
    scale = f32(min(1, (gw - 12) / cw, (gh - 12) / ch))
    if scale * cw > gw - 12 or scale * ch > gh - 12:
        bits = struct.unpack(">I", struct.pack(">f", scale))[0]
        scale = struct.unpack(">f", struct.pack(">I", bits - 1))[0]
    ox, oy = f32((gw - cw * scale) / 2), f32((gh - ch * scale) / 2)
    # GuiGraphics scales the integer GUI scissor, not its pre-rounded bounds.
    x0, y0 = math.ceil(ox + left * scale) * gui_scale, math.ceil(oy + top * scale) * gui_scale
    x1, y1 = math.floor(ox + right * scale) * gui_scale, math.floor(oy + bottom * scale) * gui_scale
    return viewport, scale, (x0, y0, x1 - x0, y1 - y0)


def expected_presentation_bounds(width: int, height: int, gui_scale: int, *, r3=False) -> dict:
    """Public container bounds cover the transformed canvas, rounded outwards in GUI pixels."""
    viewport, scale, _ = expected_geometry(width, height, gui_scale, r3=r3)
    (cw, ch), _ = canvas_geometry(r3)
    ox = f32((viewport["gui_width"] - cw * scale) / 2)
    oy = f32((viewport["gui_height"] - ch * scale) / 2)
    left, top = math.floor(ox), math.floor(oy)
    return dict(presentation_gui_left=left, presentation_gui_top=top,
                presentation_gui_width=math.ceil(ox + cw * scale) - left,
                presentation_gui_height=math.ceil(oy + ch * scale) - top)


def validate_viewport(proof: dict, expected: dict) -> None:
    for key, value in expected.items():
        actual = proof.get(key)
        valid_type = type(actual) in (int, float) if key == "actual_gui_scale" else type(actual) is int
        if not valid_type or actual != value:
            raise SmokeFailure(f"Requested/actual GUI scale or viewport differs: {key}")


def png(path: Path, width: int, height: int, expected_hash: str) -> None:
    if not path.is_file() or path.is_symlink():
        raise SmokeFailure("Missing native PNG or unsafe symlink")
    data = path.read_bytes()
    if (len(data) < 33 or data[:16] != b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR"
            or struct.unpack(">II", data[16:24]) != (width, height)
            or hashlib.sha256(data).hexdigest() != expected_hash):
        raise SmokeFailure("Native PNG hash/dimensions differ from evidence")



OWNED_DISPLAY_SCRIPT = r"""import os,pathlib,re,sys
assert re.fullmatch(r':\d+(\.\d+)?',os.environ.get('DISPLAY',''))
game=pathlib.Path(os.environ['IEDCTR_GAMEPLAY_DIR'])
nonce=os.environ['IEDCTR_GAMEPLAY_NONCE']
assert (game/'.iedctr-client-gameplay-nonce').read_text()==nonce
marker=game/'.iedctr-solar-xvfb'
assert not marker.exists()
marker.write_text(nonce+'\n'+os.environ['DISPLAY'])
os.execvpe(sys.argv[1],sys.argv[1:],os.environ)
"""

INPUT_METHOD = "XTest physical slot clicks; observed GLFW cursor and server inventory transitions"


def expected_inputs(width, height, gui_scale, *, r3=False):
    viewport, scale, _ = expected_geometry(width, height, gui_scale, r3=r3)
    (cw, ch), _ = canvas_geometry(r3)
    # Same float origins used by the geometry, before integer public bounds.
    ox = f32((viewport['gui_width'] - cw * scale) / 2)
    oy = f32((viewport['gui_height'] - ch * scale) / 2)
    manifest = json.loads((Path(__file__).resolve().parents[2] /
                          'docs/testing/solar-v2-reference/geometry-manifest.json').read_text())
    targets = [('CELL_READY', 28), ('CELL_PICKED', 0)]
    for i in range(37):
        targets += [('SLOT_READY', i), ('PICKED', 29 if i == 28 else 28)]
    result = []
    for stage, slot in targets:
        x, y = R3_SLOT_ORIGINS[slot] if r3 else manifest['slots'][slot]['canvas_item_origin']
        result.append(dict(stage=stage, target_slot=slot, target_gui_x=ox+(x+8)*scale,
                           target_gui_y=oy+(y+8)*scale))
    return result


def validate_physical_inputs(proof, width, height, gui_scale, *, r3=False):
    inputs = proof.get('physical_inputs')
    expected = expected_inputs(width, height, gui_scale, r3=r3)
    if (proof.get('input_method') != INPUT_METHOD or type(proof.get('physical_slot_clicks')) is not int
            or proof['physical_slot_clicks'] != 76 or not isinstance(inputs, list) or len(inputs) != 76):
        raise SmokeFailure('Missing physical input evidence')
    ids = set()
    for actual, target in zip(inputs, expected):
        if (not isinstance(actual, dict) or type(actual.get('target_slot')) is not int
                or actual.get('target_slot') != target['target_slot'] or actual.get('stage') != target['stage']
                or type(actual.get('menu_id')) is not int or actual['menu_id'] <= 0):
            raise SmokeFailure('Physical input route or menu differs')
        ids.add(actual['menu_id'])
        for axis in ('x', 'y'):
            requested, observed = actual.get('target_gui_'+axis), actual.get('observed_gui_'+axis)
            if (any(type(v) not in (int, float) or not math.isfinite(v) for v in (requested, observed))
                    or abs(requested-target['target_gui_'+axis]) > .0001 or abs(observed-requested) > 1):
                raise SmokeFailure('Physical input cursor coordinates differ')
    if len(ids) != 1:
        raise SmokeFailure('Physical input menu identity differs')

    routes = proof.get('server_routes')
    if not isinstance(routes, list) or len(routes) != 37:
        raise SmokeFailure('Missing server inventory transitions')
    for i, route in enumerate(routes):
        expected_route = dict(source_slot=i, destination_slot=29 if i == 28 else 28,
                              menu_id=next(iter(ids)), picked_source_count=0, picked_carried_count=1,
                              picked_total=1, returned_source_count=0, returned_destination_count=1,
                              returned_carried_count=0, returned_total=1)
        if not isinstance(route, dict) or any(type(route.get(k)) is not int or route[k] != v for k,v in expected_route.items()):
            raise SmokeFailure('Server inventory transition differs')


def validate_proof(proof: dict, nonce: str, source_sha: str, game: Path,
                   logs: str, exit_code: int | None, timed_out: bool,
                   width: int, height: int, language: str, gui_scale: int = 1, *, r3=False) -> dict:
    if not isinstance(proof, dict):
        raise SmokeFailure("Native proof must be a JSON object")
    # Keep the fixture's concrete failure visible even when its exception also
    # triggers the generic fatal-log/exit checks. This never relaxes acceptance.
    error = proof.get("error")
    detail = ("; reported failure: " + " ".join(error.split())[:1000]
              if proof.get("status") == "failed" and isinstance(error, str) and error.strip() else "")
    if timed_out or exit_code != 0 or FATAL_PATTERN.search(logs):
        raise SmokeFailure("Native client did not finish cleanly" + detail)
    if list(game.glob("crash-reports/*")) or list(game.parent.rglob("hs_err_pid*.log")):
        raise SmokeFailure("Native client wrote a crash report")
    viewport, scale, (tx, ty, tw, th) = expected_geometry(width, height, gui_scale, r3=r3)
    validate_viewport(proof, viewport)
    if (proof.get("suite") != (R3_SUITE if r3 else SUITE) or proof.get("nonce") != nonce
            or proof.get("executed_source_sha") != source_sha
            or not re.fullmatch(r"[a-f0-9]{40}", source_sha)
            or proof.get("source_art_sha256") != (R3_ART_SHA if r3 else ART_SHA)
            or proof.get("actual_integrated_world") is not True
            or proof.get("native_visual_acceptance") is not False
            or type(proof.get("menu_slot_count")) is not int or proof["menu_slot_count"] != 37
            or language not in ("en_us", "fr_fr") or proof.get("selected_language") != language):
        raise SmokeFailure("Solar proof identity, locale, bounded scope or slot contract differs")
    if proof.get("status") != "passed_bounded_smoke":
        raise SmokeFailure("Native fixture did not pass" + detail)
    if "error" in proof:
        raise SmokeFailure("Passing native proof must not contain a fixture error")
    if (proof.get("cell_item")!="immersiveengineering:capacitor_lv"
            or any(type(proof.get(k)) is not int for k in ("cell_initial_buffer_fe","cell_initial_item_fe","cell_charged_fe","cell_remaining_buffer_fe"))
            or proof["cell_initial_buffer_fe"]!=1000 or proof["cell_initial_item_fe"]!=0
            or not 0<proof["cell_charged_fe"]<=1000 or proof["cell_remaining_buffer_fe"]<0
            or proof["cell_charged_fe"]+proof["cell_remaining_buffer_fe"]!=1000):
        raise SmokeFailure("Missing real Cell charge and FE conservation evidence")
    routes = proof.get("slot_routes")
    if not isinstance(routes, list) or any(type(i) is not int for i in routes) or routes != list(range(37)):
        raise SmokeFailure("All 37 real slot routes must pass exactly once in order")
    validate_physical_inputs(proof, width, height, gui_scale, r3=r3)
    cases = proof.get("cases")
    if not isinstance(cases, list) or any(not isinstance(c, str) for c in cases) or len(cases) != len(CASES) or set(cases) != CASES:
        raise SmokeFailure("Missing or duplicate native cases")
    captures = proof.get("captures")
    if not isinstance(captures, list) or len(captures) != len(CAPTURES):
        raise SmokeFailure("Incomplete native capture matrix")
    seen, menu_ids, hashes, ring_hashes, capacities = set(), set(), {}, set(), set()
    for capture in captures:
        if not isinstance(capture, dict):
            raise SmokeFailure("Invalid capture object")
        if (type(capture.get("parked_render_frames")) is not int or capture["parked_render_frames"] < 2
                or capture.get("pointer_parked") is not True):
            raise SmokeFailure("Capture lacks completed clean parked renders")
        validate_viewport(capture, viewport)
        for key, expected in expected_presentation_bounds(width, height, gui_scale, r3=r3).items():
            if type(capture.get(key)) is not int or capture[key] != expected:
                raise SmokeFailure(f"Public presentation bounds differ: {key}")
        name = capture.get("name")
        if name not in CAPTURES or name in seen:
            raise SmokeFailure("Duplicate, unexpected or unsafe capture name")
        seen.add(name)
        capacity = capture.get("capacity")
        if (type(capacity) is not int or capacity <= 0
                or type(capture.get("amount")) is not int
                or capture["amount"] != capacity * CAPTURES[name] // 2
                or type(capture.get("comparator")) is not int or capture["comparator"]!=math.ceil(CAPTURES[name]*7.5)
                or type(capture.get("sync_granularity_fe")) is not int or capture["sync_granularity_fe"]!=100
                or capture.get("screen_class") != SCREEN_CLASS
                or type(capture.get("menu_id")) is not int or capture["menu_id"] <= 0
                or capture["menu_id"] != proof["physical_inputs"][0]["menu_id"]
                or type(capture.get("view_scale")) not in (int, float)
                or not math.isfinite(capture["view_scale"])
                or abs(capture["view_scale"] - scale) > .00001
                or type(capture.get("width")) is not int or capture["width"] != width
                or type(capture.get("height")) is not int or capture["height"] != height):
            raise SmokeFailure("Native capture state or transform differs")
        folder = game / "solar-v2-reference-screenshots"
        png(folder / name, width, height, capture.get("sha256"))
        energy_name = name[:-4] + "-energy.png"
        if (capture.get("energy_name") != energy_name
                or type(capture.get("energy_x")) is not int or capture["energy_x"] != tx
                or type(capture.get("energy_y")) is not int or capture["energy_y"] != ty
                or type(capture.get("energy_width")) is not int or capture["energy_width"] != tw
                or type(capture.get("energy_height")) is not int or capture["energy_height"] != th):
            raise SmokeFailure("FE energy crop geometry differs")
        png(folder / energy_name, tw, th, capture.get("energy_sha256"))
        ring = capture.get("frame_exterior_sha256")
        if not isinstance(ring, str) or not re.fullmatch(r"[a-f0-9]{64}", ring):
            raise SmokeFailure("Missing native full artwork exterior digest")
        actual_ring=image_evidence(folder/name,folder/energy_name,width,height,gui_scale,r3=r3)
        if actual_ring!=ring:raise SmokeFailure("Full artwork digest does not match native pixels")
        menu_ids.add(capture["menu_id"])
        capacities.add(capacity)
        ring_hashes.add(ring)
        hashes[name] = capture["energy_sha256"]
    if len(menu_ids) != 1 or len(capacities) != 1:
        raise SmokeFailure("FE energy captures changed menu identity or capacity")
    if len(ring_hashes) != 1:
        raise SmokeFailure("FE energy states changed surrounding artwork pixels")
    samples={}
    for name in CAPTURES:
        w,h,pixels=decode_png(game/'solar-v2-reference-screenshots'/name.replace('.png','-energy.png'))
        samples[name]=[pixels[((h//2)*w+x)*4:((h//2)*w+x+1)*4] for x in (w//4,3*w//4)]
    orange=bytes((242,164,50,255))
    empty, half, full = (samples[name] for name in ('empty.png', 'half.png', 'full.png'))
    if r3:
        # Source-over of the painted glass with the renderer's 176/255 amber fill.
        # Allow one byte for the framebuffer's rounding of each color channel.
        correct_fill = all(abs(after - (target * 176 + before * 79) / 255) <= 1
                           for unlit, lit in zip(empty, full)
                           for before, after, target in zip(unlit[:3], lit[:3], orange[:3]))
    else:
        correct_fill = full == [orange, orange]
    if not correct_fill or half[0] != full[0] or half[1] != empty[1] or any(a == b for a,b in zip(empty,full)):
        raise SmokeFailure("FE meter does not match empty/half/full horizontal fill")
    if len(set(hashes.values())) != 3:
        raise SmokeFailure("Native energy crops did not distinguish empty/half/full")
    if f"IEDCTR_SOLAR_V2_REFERENCE PASSED nonce={nonce}" not in logs:
        raise SmokeFailure("Missing current-run completion marker")
    return proof


SLOT_ORIGINS = ((344, 124), (60, 257), (96, 257), (131, 257), (166, 257), (201, 257), (237, 257), (272, 257), (308, 257), (343, 257), (60, 289), (96, 289), (131, 289), (166, 289), (201, 289), (237, 289), (272, 289), (308, 289), (343, 289), (60, 321), (96, 321), (131, 321), (166, 321), (201, 321), (237, 321), (272, 321), (308, 321), (343, 321), (60, 365), (96, 365), (131, 365), (166, 365), (201, 365), (237, 365), (272, 365), (308, 365), (343, 365))

def decode_png(path: Path) -> tuple[int, int, bytes]:
    """Strict dependency-free decoder for native 8-bit RGB/RGBA noninterlaced PNG."""
    data=path.read_bytes()
    if data[:8]!=b'\x89PNG\r\n\x1a\n':raise SmokeFailure("Invalid PNG signature")
    pos=8; compressed=bytearray(); header=None; ended=False
    while pos<len(data):
        if pos+12>len(data):raise SmokeFailure("Truncated PNG chunk")
        size=struct.unpack('>I',data[pos:pos+4])[0];kind=data[pos+4:pos+8]
        end=pos+12+size
        if end>len(data):raise SmokeFailure("Truncated PNG payload")
        payload=data[pos+8:pos+8+size]
        if zlib.crc32(kind+payload)!=struct.unpack('>I',data[pos+8+size:end])[0]:raise SmokeFailure("PNG CRC differs")
        if kind==b'IHDR':
            if header is not None or pos!=8 or size!=13:raise SmokeFailure("Invalid PNG header")
            header=struct.unpack('>IIBBBBB',payload)
        elif kind==b'IDAT':compressed.extend(payload)
        elif kind==b'IEND':
            if size or end!=len(data):raise SmokeFailure("Invalid PNG ending")
            ended=True;break
        elif kind[:1].isupper():raise SmokeFailure("Unsupported critical PNG chunk")
        pos=end
    if not ended or header is None:raise SmokeFailure("Incomplete PNG")
    w,h,depth,color,compression,filtering,interlace=header
    if not (0<w<=8192 and 0<h<=8192 and depth==8 and color in (2,6) and compression==filtering==interlace==0):raise SmokeFailure("Unsupported native PNG format")
    channels=3 if color==2 else 4;stride=w*channels
    dec=zlib.decompressobj();raw=dec.decompress(compressed,(stride+1)*h+1)
    if not dec.eof or dec.unused_data or len(raw)!=(stride+1)*h:raise SmokeFailure("PNG pixel stream length differs")
    rows=[];previous=bytearray(stride)
    def paeth(a,b,c):
        p=a+b-c;pa,pb,pc=abs(p-a),abs(p-b),abs(p-c)
        return a if pa<=pb and pa<=pc else b if pb<=pc else c
    for y in range(h):
        f=raw[y*(stride+1)];row=bytearray(raw[y*(stride+1)+1:(y+1)*(stride+1)])
        if f>4:raise SmokeFailure("Invalid PNG filter")
        for i in range(stride) if f else ():
            a=row[i-channels] if i>=channels else 0;b=previous[i];c=previous[i-channels] if i>=channels else 0
            predictor=(0,a,b,(a+b)//2,paeth(a,b,c))[f]
            row[i]=(row[i]+predictor)&255
        rows.append(bytes(row) if channels==4 else b''.join(row[i:i+3]+b'\xff' for i in range(0,stride,3)))
        previous=row
    return w,h,b''.join(rows)


def image_evidence(path: Path, crop_path: Path, width: int, height: int, gui_scale: int, *, r3=False) -> str:
    w,h,pixels=decode_png(path);cw,ch,crop=decode_png(crop_path)
    viewport,scale,(tx,ty,tw,th)=expected_geometry(width,height,gui_scale,r3=r3)
    if (w,h,cw,ch)!=(width,height,tw,th):raise SmokeFailure("Decoded PNG dimensions differ")
    actual=b''.join(pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th))
    if actual!=crop:raise SmokeFailure("Energy crop is not the native screenshot region")
    (canvas_w,canvas_h),meter=canvas_geometry(r3)
    ox=f32((viewport['gui_width']-canvas_w*scale)/2);oy=f32((viewport['gui_height']-canvas_h*scale)/2)
    sx=lambda x:(ox+x*scale)*gui_scale
    sy=lambda y:(oy+y*scale)*gui_scale
    rects=[meter]+[(x,y,x+16,y+16) for x,y in (R3_SLOT_ORIGINS if r3 else SLOT_ORIGINS)]
    rects=[(math.floor(sx(l))-2,math.floor(sy(t))-2,math.ceil(sx(r))+2,math.ceil(sy(b))+2) for l,t,r,b in rects]
    digest=hashlib.sha256()
    for y in range(math.ceil(sy(0)),math.floor(sy(canvas_h))):
        spans=[(l,r) for l,t,r,b in rects if t<=y<=b]
        for x in range(math.ceil(sx(0)),math.floor(sx(canvas_w))):
            if not any(l<=x<=r for l,r in spans):digest.update(pixels[(y*w+x)*4:(y*w+x+1)*4])
    return digest.hexdigest()

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--language", choices=("en_us", "fr_fr"), default="en_us")
    parser.add_argument("--width", type=int, default=1280)
    parser.add_argument("--height", type=int, default=720)
    parser.add_argument("--gui-scale", type=int, choices=(1, 2, 3), default=1)
    parser.add_argument("--prepare-timeout", type=int, default=600)
    parser.add_argument("--timeout", type=int, default=600)
    parser.add_argument("--tooltip-probe", action="store_true")
    parser.add_argument("--legacy-v2", action="store_true", help="Run the retained Solar V2 profile with its explicit opt-out")
    args = parser.parse_args()
    if args.tooltip_probe and (args.width,args.height,args.gui_scale)!=(320,260,1):
        parser.error("Tooltip probe currently qualifies only 320x260 GUI scale 1")
    if sys.platform != "linux" or min(args.prepare_timeout, args.timeout) <= 0:
        parser.error("Requires Linux and positive bounded timeouts")
    try:
        expected_geometry(args.width, args.height, args.gui_scale, r3=not args.legacy_v2)
    except SmokeFailure as error:
        parser.error(str(error))
    project = args.project.resolve()
    # No uncommitted candidate may borrow the passing status of its base commit.
    clean = subprocess.run(["git", "status", "--porcelain", "--untracked-files=all"], cwd=project,
                           check=True, capture_output=True, text=True)
    if clean.stdout.strip():
        parser.error("Requires a clean committed candidate; base SHA alone cannot identify uncommitted code")
    source_sha = subprocess.run(["git", "rev-parse", "HEAD"], cwd=project, check=True,
                                capture_output=True, text=True).stdout.strip()
    if not re.fullmatch(r"[a-f0-9]{40}", source_sha):
        parser.error("Missing exact source SHA")
    art_folder, art_sha = ("solar_v2_reference", ART_SHA) if args.legacy_v2 else ("solar_gui11_r3", R3_ART_SHA)
    art = project / "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/textures/gui" / art_folder / "background.png"
    if hashlib.sha256(art.read_bytes()).hexdigest() != art_sha:
        parser.error("Solar artwork differs from the selected reference")
    missing = [name for name in ("java", "Xvfb", "xvfb-run", "xauth") if not shutil.which(name)]
    if missing:
        parser.error("Missing native prerequisites: " + ", ".join(missing))
    (project / "build").mkdir(exist_ok=True)
    evidence = Path(tempfile.mkdtemp(prefix="solar-v2-reference-native-", dir=project / "build"))
    game = evidence / "run"
    game.mkdir()
    nonce = secrets.token_hex(16)
    (game / ".iedctr-client-gameplay-nonce").write_text(nonce, encoding="utf-8")
    (game / "options.txt").write_text(
        "onboardAccessibility:false\ntutorialStep:none\nrenderDistance:2\nsimulationDistance:2\n"
        f"maxFps:60\npauseOnLostFocus:false\nsoundCategory_master:0.0\nguiScale:{args.gui_scale}\n"
        f"lang:{args.language}\n", encoding="utf-8")
    init = evidence / "solar.init.gradle"
    init.write_text("""gradle.projectsEvaluated {
    rootProject.extensions.getByName('neoForge').runs.named('solarPackagedDefaultClient') {
        gameDirectory.set(rootProject.file(System.getenv('IEDCTR_GAMEPLAY_DIR')))
        systemProperty 'iedctr.clientGameplayNonce', System.getenv('IEDCTR_GAMEPLAY_NONCE')
        systemProperty 'iedctr.clientGameplayDirectory', System.getenv('IEDCTR_GAMEPLAY_DIR')
        systemProperty 'iedctr.solarPackagedNative', 'true'
        systemProperty 'iedctr.solarTooltipProbe', System.getenv('IEDCTR_SOLAR_TOOLTIP_PROBE')
        if (System.getenv('IEDCTR_SOLAR_LEGACY_V2') == 'true') {
            systemProperty 'iedctr.solarPackagedLegacyV2', 'true'
            systemProperty('iedctr.dev.solarGui11R3', 'false')
        }
        if (System.getenv('IEDCTR_EXPECTED_JAR')) {
            systemProperty 'iedctr.expectedModJar', System.getenv('IEDCTR_EXPECTED_JAR')
            systemProperty 'iedctr.expectedModJarSha256', System.getenv('IEDCTR_EXPECTED_JAR_SHA256')
        }
        systemProperty 'iedctr.executedSourceSha', System.getenv('IEDCTR_EXECUTED_SOURCE_SHA')
        systemProperty 'iedctr.requestedGuiScale', System.getenv('IEDCTR_GUI_SCALE')
        systemProperty 'iedctr.requestedWidth', System.getenv('IEDCTR_SCREEN_WIDTH')
        systemProperty 'iedctr.requestedHeight', System.getenv('IEDCTR_SCREEN_HEIGHT')
        programArgument '--width'
        programArgument System.getenv('IEDCTR_SCREEN_WIDTH')
        programArgument '--height'
        programArgument System.getenv('IEDCTR_SCREEN_HEIGHT')
    }
}
""", encoding="utf-8")
    guard = evidence / "owned_display.py"
    guard.write_text(OWNED_DISPLAY_SCRIPT, encoding="utf-8")
    env = dict(os.environ, IEDCTR_SOLAR_TOOLTIP_PROBE=str(args.tooltip_probe).lower(),
               IEDCTR_SOLAR_LEGACY_V2=str(args.legacy_v2).lower(), IEDCTR_GAMEPLAY_DIR=str(game), IEDCTR_GAMEPLAY_NONCE=nonce,
               IEDCTR_EXECUTED_SOURCE_SHA=source_sha, IEDCTR_SCREEN_WIDTH=str(args.width),
               IEDCTR_SCREEN_HEIGHT=str(args.height), IEDCTR_GUI_SCALE=str(args.gui_scale),
               LIBGL_ALWAYS_SOFTWARE="1", ALSOFT_DRIVERS="null")
    gradle = ["bash", str(project / "gradlew"), "--no-daemon", "--init-script", str(init), "--stacktrace", "-Pinclude_solar_packaged_validation=true"]
    presentation = "explicit legacy Solar V2" if args.legacy_v2 else "default Solar GUI11 R3"
    print(f"{presentation} isolated native evidence: {evidence} ({args.width}x{args.height}, GUI scale {args.gui_scale}, {args.language})", flush=True)
    try:
        code, expired = run_bounded(gradle + ["prepareSolarPackagedDefaultClientRun", "verifySolarPackagedRuntime"], project, env,
                                    evidence / "prepare.log", args.prepare_timeout)
        if expired or code != 0:
            raise SmokeFailure(f"Solar client preparation failed (exit={code}, timeout={expired})")
        report = json.loads((project/'build/reports/solar-packaged-runtime.json').read_text())
        jar = Path(report['jar_path']).resolve(strict=True)
        jar_hash = hashlib.sha256(jar.read_bytes()).hexdigest()
        if jar_hash != report['jar_sha256']:
            raise SmokeFailure('Prepared production JAR changed')
        (evidence/'packaged-runtime.json').write_text(json.dumps(report, indent=2))
        (evidence/'artifact-identity.json').write_text(json.dumps(dict(
            executed_source_sha=source_sha, nonce=nonce, jar_path=str(jar), jar_sha256=jar_hash), indent=2))
        # Archive the actual tested ordinary JAR, not just its reported digest.
        shutil.copyfile(jar, evidence/'tested-production.jar')
        env.update(IEDCTR_EXPECTED_JAR=str(jar), IEDCTR_EXPECTED_JAR_SHA256=jar_hash)
        log = evidence / "client.log"
        code, expired = run_bounded(["xvfb-run", "-a", "-s", f"-screen 0 {args.width}x{args.height}x24"]
                                    + [sys.executable, str(guard)] + gradle + ["runSolarPackagedDefaultClient"], project, env, log, args.timeout)
        proof = json.loads((game / "client-solar-v2-reference-result.json").read_text())
        logs = log.with_suffix(".observed.log").read_text(errors="replace")
        for name in ("latest.log", "debug.log"):
            runtime = game / "logs" / name
            if runtime.is_file():
                logs += "\n" + runtime.read_text(errors="replace")
        final_status = subprocess.run(["git", "status", "--porcelain", "--untracked-files=all"], cwd=project,
                                      check=True, capture_output=True, text=True).stdout.strip()
        final_sha = subprocess.run(["git", "rev-parse", "HEAD"], cwd=project, check=True,
                                   capture_output=True, text=True).stdout.strip()
        if final_status or final_sha != source_sha:
            raise SmokeFailure("Candidate changed during native execution; source identity is not exact")
        from solar_packaged_proof import validate_proof as validate_packaged_proof
        validate_packaged_proof(proof, nonce, source_sha, game, logs, code, expired,
                                args.width, args.height, args.language, report, args.gui_scale,
                                presentation="legacy-v2" if args.legacy_v2 else "r3")
        if hashlib.sha256(jar.read_bytes()).hexdigest() != jar_hash:
            raise SmokeFailure('Production JAR changed during execution')
        if args.tooltip_probe:
            from solar_tooltip_proof import validate_tooltip
            validate_tooltip(json.loads((game/'solar-fe-tooltip.json').read_text()), game, nonce, source_sha, args.language)
            lang = json.loads((project / "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/lang" / (args.language + ".json")).read_text())
            validate_tooltip(json.loads((game/"solar-cell-tooltip.json").read_text()), game, nonce, source_sha, args.language, capture_name="solar-cell-tooltip.png", expected_text=lang["gui.immersive_engineer_decor_controls_tool_reforged.small_solar_panel.cell_tooltip"])
        print(f"PASS bounded ordinary-JAR {presentation} proof.")
        return 0
    except (SmokeFailure, OSError, ValueError, KeyError, TypeError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
