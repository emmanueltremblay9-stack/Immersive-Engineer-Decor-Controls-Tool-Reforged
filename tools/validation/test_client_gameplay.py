"""Evidence-gate regressions, separate from the actual native gameplay run."""

import copy
import hashlib
import math
from pathlib import Path
import struct
import unittest
import zlib

from client_gameplay import (EXPECTED_CASES, SUITE, validate_corrected_machine_gui_proof,
                             validate_proof, validate_smelter_gui_proof,
                             thermal_vertical_fit)
from client_mixin_smoke import SmokeFailure


class NativeGameplayProofTests(unittest.TestCase):
    def setUp(self):
        self.nonce = "a" * 32
        self.proof = {"suite": SUITE, "nonce": self.nonce, "status": "passed", "expected_cases": 10,
                      "actual_integrated_world": True, "fixture_attack_context_verified": True, "cases": []}
        for index, name in enumerate(sorted(EXPECTED_CASES)):
            mode, approach = name.split("-")
            expected = 1 if mode == "survival" else 0
            self.proof["cases"].append({"case": name, "mode": mode, "approach": approach,
                "immediate_client_prediction_lamp_only": True, "authoritative_lamp_only": True,
                "release_allows_native_deck_mining": True, "immediate_client_prediction_deck_removed": True,
                "authoritative_deck_removed": True, "active_attack_binding": True,
                "synchronous_lamp_completion_event": True, "client_lamp_removal_notifications": 1,
                "equal_id_cross_side_players_verified": True, "survival_lamp_hold_checks": 20 * expected,
                "lamp_completion_action": "STOP_DESTROY_BLOCK" if expected else "START_DESTROY_BLOCK",
                "deck_completion_action": "STOP_DESTROY_BLOCK" if expected else "START_DESTROY_BLOCK",
                "lamp_sequence": 2 * index + 1,
                "lamp_ack_applied": 2 * index + 1, "deck_sequence": 2 * index + 2,
                "deck_ack_applied": 2 * index + 2, "held_ticks": 25, "held_attack_cancellations": 27,
                "held_extra_mining_packets": 0, "lamp_drops_or_inventory": expected,
                "lamp_tool_damage": expected, "native_mining_ticks": 20 * expected})
        self.logs = f"IEDCTR_CLIENT_GAMEPLAY PASSED nonce={self.nonce} cases=10"

    def check(self, proof=None, **overrides):
        args = dict(proof=self.proof if proof is None else proof, nonce=self.nonce,
                    logs=self.logs, exit_code=0, timed_out=False, crash_files=[])
        args.update(overrides)
        return validate_proof(**args)

    def test_complete_proof(self):
        self.assertEqual(self.check(), self.proof)

    def test_rejects_timeout_even_with_success_marker(self):
        with self.assertRaises(SmokeFailure): self.check(timed_out=True)

    def test_rejects_failed_process(self):
        with self.assertRaises(SmokeFailure): self.check(exit_code=1)

    def test_rejects_load_only_stale_failed_and_wrong_scope(self):
        for patch in ({}, {"status": "running"}, {"status": "failed"}, {"nonce": "b" * 32},
                      {"suite": "client-mixin-load"}, {"actual_integrated_world": False},
                      {"fixture_attack_context_verified": False}):
            proof = copy.deepcopy(self.proof) if patch else {}
            proof.update(patch)
            with self.subTest(patch=patch), self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_incomplete_duplicate_and_mislabeled_cases(self):
        for mutate in (lambda p: p["cases"].pop(),
                       lambda p: p["cases"].__setitem__(1, p["cases"][0]),
                       lambda p: p["cases"][0].update(mode="survival")):
            proof = copy.deepcopy(self.proof)
            mutate(proof)
            with self.assertRaises(SmokeFailure): self.check(proof)

    def test_requires_each_prediction_authority_and_input_assertion(self):
        for key, value in (("immediate_client_prediction_lamp_only", False), ("authoritative_lamp_only", False),
                           ("release_allows_native_deck_mining", False), ("immediate_client_prediction_deck_removed", False),
                           ("authoritative_deck_removed", False), ("lamp_ack_applied", 0), ("deck_ack_applied", 0),
                           ("deck_sequence", 1), ("held_ticks", 0), ("held_attack_cancellations", 0),
                           ("held_extra_mining_packets", 1), ("lamp_drops_or_inventory", 1), ("lamp_tool_damage", 1),
                           ("native_mining_ticks", -1), ("active_attack_binding", False),
                           ("synchronous_lamp_completion_event", False), ("client_lamp_removal_notifications", 0),
                           ("client_lamp_removal_notifications", 2), ("client_lamp_removal_notifications", True),
                           ("equal_id_cross_side_players_verified", False), ("survival_lamp_hold_checks", 1)):
            proof = copy.deepcopy(self.proof)
            proof["cases"][0][key] = value
            with self.subTest(key=key), self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_server_only_or_missing_input_context_evidence(self):
        for key in ("active_attack_binding", "synchronous_lamp_completion_event", "client_lamp_removal_notifications"):
            proof = copy.deepcopy(self.proof)
            del proof["cases"][0][key]
            with self.subTest(key=key), self.assertRaises(SmokeFailure): self.check(proof)
        proof = copy.deepcopy(self.proof)
        del proof["fixture_attack_context_verified"]
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_requires_every_survival_hold_to_keep_its_side_intent(self):
        for checks in (0, 1, True, 21):
            proof = copy.deepcopy(self.proof)
            case = next(case for case in proof["cases"] if case["mode"] == "survival")
            case["survival_lamp_hold_checks"] = checks
            with self.subTest(checks=checks), self.assertRaises(SmokeFailure): self.check(proof)

    def test_survival_start_ack_cannot_qualify_completion(self):
        for stage in ("lamp", "deck"):
            proof = copy.deepcopy(self.proof)
            case = next(case for case in proof["cases"] if case["mode"] == "survival")
            case[f"{stage}_completion_action"] = "START_DESTROY_BLOCK"
            with self.subTest(stage=stage), self.assertRaises(SmokeFailure): self.check(proof)

    def test_requires_real_sequences_not_boolean_json_values(self):
        proof = copy.deepcopy(self.proof)
        proof["cases"][0]["lamp_sequence"] = True
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_crashes_fatals_and_missing_completion_marker(self):
        for args in ({"crash_files": [Path("crash.txt")]}, {"logs": self.logs + "\nNoSuchMethodError"},
                     {"logs": "Loaded Engineer's Decor"}, {"logs": self.logs.replace(self.nonce, "b" * 32)}):
            with self.subTest(args=args), self.assertRaises(SmokeFailure): self.check(**args)


class NativeSmelterGuiProofTests(unittest.TestCase):
    """Synthetic schema/mutation unit tests, never real framebuffer acceptance."""

    def setUp(self):
        import tempfile
        self.temp = tempfile.TemporaryDirectory()
        self.directory = Path(self.temp.name)
        self.image_dir = self.directory / "smelter-gui-screenshots"
        self.image_dir.mkdir()
        self.nonce = "a" * 32
        self.source_sha = "1" * 40
        self.pr_head_sha = "2" * 40
        self.window_width, self.window_height = 1280, 260
        width, height = 1280, 260
        scale, origin_x, origin_y = thermal_vertical_fit(width, height)
        self.proof = {
            "suite": "native-smelter-gui-v2", "schema_version": 2,
            "nonce": self.nonce, "status": "passed", "actual_integrated_world": True,
            "executed_source_sha": self.source_sha, "pull_request_head_sha": self.pr_head_sha,
            "language": "fr_fr", "selected_language": "fr_fr",
            "translated_machine_name": "Petit fourneau de fusion de minéraux",
            "screen_identity": "com.oblixorprime.engineersdecorreforged.client.ThermalVerticalScreen",
            "client_menu_identity": "com.oblixorprime.engineersdecorreforged.menu.MachineMenu",
            "server_menu_identity": "com.oblixorprime.engineersdecorreforged.menu.MachineMenu",
            "machine_kind": "SMALL_MINERAL_SMELTER",
            "client_menu_id": 4, "server_menu_id": 4, "server_menu_context_valid": True,
            "visible_machine_slots": 2, "total_slots": 38,
            "machine_slot_backing_indices": [0, 2], "data_fields": 17,
            "live_state": {
                "selected_mode": -1, "batch_mode": -1, "queued_mode": -1,
                "batch_progress": 52, "thermal": 95, "input_item": "minecraft:cobblestone",
                "output_item": "minecraft:magma_block", "output_count": 2,
                "tank_amount": 2500, "tank_capacity": 4000,
                "energy": 11984, "energy_capacity": 16000, "fe_rate": 16, "status": 1,
            },
            "window_width": self.window_width, "window_height": self.window_height,
            "screen": {
                "gui_width": width, "gui_height": height, "panel_width": 279, "panel_height": 312,
                "view_scale": scale, "origin_x": origin_x, "origin_y": origin_y,
                "output_slot_visible": True, "output_slot_insertion_forbidden": True,
                "legacy_drawer_and_mode_tabs_absent": True, "resize_restored": True,
            },
            "output_transfer": {
                "method": "integrated_server_MachineMenu.quickMoveStack",
                "source_menu_slot": 1, "source_container_slot": 2,
                "moved_magma": 2, "output_after": 0, "player_magma_after": 2,
            },
            "screenshots": [],
            "screenshot_method": "Minecraft Screenshot.takeScreenshot(getMainRenderTarget())",
        }
        for name, progress, energy, status, phase, output in (
            ("progress-empty.png", 0, 0, 3, 0, 2),
            ("progress-mid.png", 50, 0, 3, 1, 2),
            ("progress-full.png", 90, 0, 3, 2, 2),
            ("screen-active.png", 52, 11984, 1, 2, 2),
            ("output-extracted.png", 52, 11984, 1, 2, 0),
        ):
            # These controlled bytes test proof validation, not native acceptance.
            data = (b"\x89PNG\r\n\x1a\n" + bytes((0, 0, 0, 13)) + b"IHDR"
                    + struct.pack(">II", self.window_width, self.window_height)
                    + bytes((8, 6, 0, 0, 0)) + bytes(4) + bytes(1100) + name.encode())
            (self.image_dir / name).write_bytes(data)
            self.proof["screenshots"].append({
                "name": name, "sha256": hashlib.sha256(data).hexdigest(),
                "width": self.window_width, "height": self.window_height,
                "batch_progress": progress, "energy": energy,
                "status": status, "phase": phase, "output_count": output,
            })
        self.logs = f"IEDCTR_SMELTER_GUI PASSED nonce={self.nonce}"

    def tearDown(self):
        self.temp.cleanup()

    def check(self, proof=None, **overrides):
        args = dict(proof=self.proof if proof is None else proof, nonce=self.nonce,
                    executed_sha=self.source_sha, pr_head_sha=self.pr_head_sha,
                    directory=self.directory, window_width=self.window_width,
                    window_height=self.window_height, language="fr_fr", logs=self.logs)
        args.update(overrides)
        return validate_smelter_gui_proof(**args)

    def test_accepts_thermal_vertical_schema_as_unit_control(self):
        self.assertEqual(self.check(), self.proof)

    def test_independent_rectangular_fit_matches_both_native_viewports(self):
        # Native JSON dimensions are screen-logical pixels. These two test
        # profiles run with GUI scale 1, so logical and framebuffer sizes agree.
        scale, x, y = thermal_vertical_fit(1280, 720)
        self.assertAlmostEqual(scale, 0.78)
        self.assertAlmostEqual(x, 531.19)
        self.assertAlmostEqual(y, 238.32)
        scale, x, y = thermal_vertical_fit(1280, 260)
        self.assertAlmostEqual(scale, 0.78)
        self.assertAlmostEqual(x, 531.19)
        self.assertAlmostEqual(y, 8.32)

    def test_rejects_legacy_and_freezer_canvases_for_v5c_smelter(self):
        for dimensions in ((347, 381), (281, 313)):
            proof = copy.deepcopy(self.proof)
            proof["screen"]["panel_width"], proof["screen"]["panel_height"] = dimensions
            with self.subTest(dimensions=dimensions), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_obsolete_drawer_and_mode_tabs(self):
        for field in ("drawer_accessible_messages", "drawer_input_method", "translated_lava_mode"):
            proof = copy.deepcopy(self.proof)
            proof[field] = []
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)
        for field in ("output_slot_visible", "output_slot_insertion_forbidden",
                      "legacy_drawer_and_mode_tabs_absent", "resize_restored"):
            proof = copy.deepcopy(self.proof)
            proof["screen"][field] = False
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_wrong_screen_menu_and_source_identity(self):
        for field, value in (
            ("screen_identity", "SmallMineralSmelterHybridScreen"),
            ("client_menu_identity", "FixtureMenu"),
            ("server_menu_context_valid", False),
            ("machine_slot_backing_indices", [0, 1]),
            ("visible_machine_slots", 1), ("data_fields", 16),
            ("executed_source_sha", "3" * 40),
            ("pull_request_head_sha", "4" * 40),
            ("nonce", "b" * 32),
        ):
            proof = copy.deepcopy(self.proof)
            proof[field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_fabricated_legacy_modes_or_server_state(self):
        for field, value in (
            ("selected_mode", 0), ("batch_mode", 0), ("queued_mode", 0),
            ("batch_progress", 0), ("tank_amount", 0), ("energy", 0),
            ("status", 3), ("output_count", 0),
        ):
            proof = copy.deepcopy(self.proof)
            proof["live_state"][field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_missing_output_transfer(self):
        for field, value in (
            ("method", "synthetic_move"), ("moved_magma", 1),
            ("output_after", 2), ("player_magma_after", 0),
        ):
            proof = copy.deepcopy(self.proof)
            proof["output_transfer"][field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_wrong_fitted_viewport_and_locale(self):
        for field, value in (("panel_width", 234), ("panel_height", 314),
                             ("view_scale", 1.0), ("origin_y", 0.0)):
            proof = copy.deepcopy(self.proof)
            proof["screen"][field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)
        for field, value in (("selected_language", "en_us"), ("translated_machine_name", "LAVA")):
            proof = copy.deepcopy(self.proof)
            proof[field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_wrong_capture_hash_phase_and_missing_image(self):
        proof = copy.deepcopy(self.proof)
        proof["screenshots"][0]["sha256"] = "0" * 64
        with self.assertRaises(SmokeFailure):
            self.check(proof)
        proof = copy.deepcopy(self.proof)
        next(c for c in proof["screenshots"] if c["name"] == "progress-full.png")["phase"] = 0
        with self.assertRaises(SmokeFailure):
            self.check(proof)
        proof = copy.deepcopy(self.proof)
        next(c for c in proof["screenshots"] if c["name"] == "output-extracted.png")["output_count"] = 2
        with self.assertRaises(SmokeFailure):
            self.check(proof)
        (self.image_dir / "screen-active.png").unlink()
        with self.assertRaises(SmokeFailure):
            self.check()
        (self.image_dir / "screen-active.png").write_bytes(b"stale")
        with self.assertRaises(SmokeFailure):
            self.check()

    def test_rejects_active_capture_without_paid_heating(self):
        # A server quickMove result is not evidence of a live, paid heating frame.
        proof = copy.deepcopy(self.proof)
        active = next(c for c in proof["screenshots"] if c["name"] == "screen-active.png")
        active["batch_progress"] = 0
        with self.assertRaisesRegex(SmokeFailure, "active capture lacks real heating"):
            self.check(proof)

    def test_rejects_post_extraction_capture_with_output_still_present(self):
        # A successful quickMove report cannot substitute for the post-transfer frame.
        proof = copy.deepcopy(self.proof)
        extracted = next(c for c in proof["screenshots"] if c["name"] == "output-extracted.png")
        extracted["output_count"] = 2
        with self.assertRaisesRegex(SmokeFailure, "post-transfer screenshot predates actual extraction"):
            self.check(proof)

    def test_rejects_missing_marker_and_wrong_window(self):
        with self.assertRaises(SmokeFailure):
            self.check(logs="")
        with self.assertRaises(SmokeFailure):
            self.check(window_height=720)


class CorrectedMachineGuiProofTests(unittest.TestCase):
    MACHINES = {
        "fluid_barrel": ("FLUID_BARREL", 2, 201, 226, 32000, 0),
        "small_milking_machine": ("SMALL_MILKING_MACHINE", 2, 283, 283, 4000, 0),
        "small_block_breaker": ("SMALL_BLOCK_BREAKER", 1, 272, 280, 0, 32000),
        "small_solar_panel": ("SMALL_SOLAR_PANEL", 1, 228, 212, 0, 64000),
        "small_freezer": ("SMALL_FREEZER", 2, 281, 313, 0, 16000),
        "small_fluid_funnel": ("SMALL_FLUID_FUNNEL", 2, 308, 289, 3000, 0),
        "passive_fluid_accumulator": ("PASSIVE_FLUID_ACCUMULATOR", 2, 303, 303, 4000, 0),
    }

    V5C_ANCHORS = {
        "small_milking_machine": [(70, 109), (197, 109)],
        "small_block_breaker": [(213, 98)],
        "small_fluid_funnel": [(63, 75), (230, 75)],
        "passive_fluid_accumulator": [(66, 109), (222, 109)],
    }

    def setUp(self):
        import tempfile
        self.temp = tempfile.TemporaryDirectory()
        self.directory = Path(self.temp.name)
        self.image_dir = self.directory / "corrected-machine-gui-screenshots"
        self.image_dir.mkdir()
        self.nonce = "a" * 32
        self.source_sha = "b" * 40
        self.pr_head_sha = "c" * 40
        self.window_width = 1280
        self.window_height = 260
        self.proof = {
            "schema_version": 2,
            "coverage_scope": "seven-registered-machine-menus-including-thermal-vertical-freezer-excluding-tree-cutter",
            "tree_cutter_qualification": "independent:tree-cutter-v3-native.yml",
            "barrel_legacy_selector": "iedctr.dev.barrelV5Reference=false", "barrel_qualification": "legacy-diagnostic-only",
            "solar_legacy_selector": "iedctr.dev.solarV2Reference=false", "solar_qualification": "legacy-diagnostic-only",
            "freezer_legacy_selector": "iedctr.dev.freezerV5LiveEnergy=false", "freezer_qualification": "legacy-diagnostic-only",
            "suite": "native-corrected-machine-gui-v1", "barrel_fixture_fluid": "minecraft:water", "nonce": self.nonce, "status": "passed",
            "actual_integrated_world": True, "executed_source_sha": self.source_sha,
            "pull_request_head_sha": self.pr_head_sha, "language": "fr_fr", "selected_language": "fr_fr",
            "window_width": self.window_width, "window_height": self.window_height,
            "screenshot_method": "Native Minecraft panel crops with cursor outside and separate full-window hover captures",
            "cases": [], "screenshots": [],
        }
        for machine, (kind, slot_count, panel_width, panel_height, fluid_capacity, energy_capacity) in self.MACHINES.items():
            is_freezer = machine == "small_freezer"
            anchors = self.V5C_ANCHORS.get(machine)
            panel_x = (1280 - panel_width) // 2
            panel_y = math.trunc((self.window_height - panel_height) / 2)
            crop_y = max(0, panel_y)
            crop_height = min(self.window_height, panel_y + panel_height) - crop_y
            screen_identity = ("com.oblixorprime.engineersdecorreforged.client.ThermalVerticalScreen" if is_freezer else
                               f"com.oblixorprime.engineersdecorreforged.client.MachineScreen${machine.title().replace('_', '')}Screen")
            menu_identity = "com.oblixorprime.engineersdecorreforged.menu.MachineMenu"
            slots = []
            for index in range(slot_count):
                insertion_allowed = not (machine == "small_freezer" and index == 1)
                x, y = anchors[index] if anchors else (20 + index * 18, 30)
                slots.append({"container_index": index, "x": x, "y": y,
                              "layout_x": x, "layout_y": y,
                              "active": True, "center_hit_test": True,
                              "insertion_allowed": insertion_allowed})
            case = {
                "machine_id": machine, "machine_kind": kind, "screen_identity": screen_identity,
                "client_menu_identity": menu_identity, "server_menu_identity": menu_identity,
                "client_menu_id": 2, "server_menu_id": 2, "menu_context_matches": True,
                "visible_machine_slots": slot_count, "total_slots": 39 if is_freezer else slot_count + 36,
                "panel_width": panel_width, "panel_height": panel_height, "gui_width": 1280,
                "gui_height": self.window_height, "geometry_matches_layout": not is_freezer,
                "fluid_amount": fluid_capacity, "fluid_capacity": fluid_capacity,
                "energy": energy_capacity, "energy_capacity": energy_capacity,
                "progress": 25 if machine == "small_freezer" else 0,
                "freezer_progress_ticks": 45 if machine == "small_freezer" else 0,
                "language": "fr_fr", "captured_states": (["empty", "mid", "full-hover", "input-occupied", "output-occupied"]
                    if machine == "small_milking_machine" else ["empty", "mid", "full-hover"]),
            }
            if is_freezer:
                thermal_view = self._thermal_crop_fields()
                case.update(visible_screen_slots=38, protocol_machine_slots=3,
                            reserved_index_1_hidden=True,
                            geometry_matches_thermal_vertical_geometry=True,
                            view_scale=thermal_view["view_scale"],
                            origin_x=thermal_view["origin_x"], origin_y=thermal_view["origin_y"])
                freezer_x = (44, 66, 89, 111, 133, 155, 177, 199, 222)
                freezer_y = (182, 205, 229)
                hotbar_x = freezer_x
                freezer_anchors = {0: (133, 54), 2: (133, 146)}
                freezer_anchors.update({3 + row * 9 + col: (x, y) for row, y in enumerate(freezer_y)
                                for col, x in enumerate(freezer_x)})
                freezer_anchors.update({30 + col: (x, 262) for col, x in enumerate(hotbar_x)})
                menu_slots = []
                for index in range(39):
                    backing = index if index < 3 else 9 + index - 3 if index < 30 else index - 30
                    if index == 1:
                        menu_slots.append({"menu_index": index, "container_index": backing,
                                           "x": -2000, "y": -2000, "active": False,
                                           "insertion_allowed": False})
                    else:
                        x, y = freezer_anchors[index]
                        menu_slots.append({"menu_index": index, "container_index": backing,
                                           "x": x, "y": y, "layout_x": x, "layout_y": y,
                                           "active": True, "insertion_allowed": True})
                case["menu_slots"] = menu_slots
            else:
                case["presentation"] = "gui11-v5c" if anchors else "legacy"
                case["machine_slots"] = slots
            self.proof["cases"].append(case)
            states = ("empty", "mid", "full-hover")
            for state in states:
                name = f"{machine}-{state}.png"
                if fluid_capacity:
                    fluid_amount = 0 if state == "empty" else fluid_capacity // 2 if state == "mid" else fluid_capacity
                    energy = 0
                else:
                    energy = 0 if state == "empty" else energy_capacity // 2 if state == "mid" else energy_capacity
                    fluid_amount = 0
                capture = {"name": name, "state": state, "kind": kind,
                           "screen_identity": screen_identity, "menu_id": 2, "server_menu_id": 2,
                           "fluid_amount": fluid_amount, "energy": energy,
                           "progress": 25 if machine == "small_freezer" and state == "mid" else 0}
                capture["capture_mode"] = "native_thermal_canvas_crop" if is_freezer else "gui_panel"
                capture["panel_cursor_outside"] = True
                capture["panel_tooltips_suppressed"] = False if is_freezer else True
                if is_freezer:
                    capture.update(self._thermal_crop_fields())
                if anchors:
                    capture.update(crop_x=panel_x, crop_y=crop_y)
                if machine == "fluid_barrel":
                    top = 73 if state == "mid" else 38
                    capture["barrel_fluid_pixels"] = {
                        "x": 99, "y": top, "width": 16, "height": 107 - top,
                        # Synthetic gate metadata, not a claim of native rendered pixels.
                        "distinct_rgba_colors": 1 if state == "empty" else 8,
                        "fluid_id": "minecraft:empty" if state == "empty" else "minecraft:water",
                    }
                    if state != "empty":
                        capture["barrel_fluid_pixels"].update(
                            still_texture="minecraft:block/water_still", tint_argb="ff3f76e4")
                if machine == "small_milking_machine":
                    capture["tank_pixels"] = {
                        "x": 130, "y": 64 + panel_y - crop_y, "width": 29, "height": 52,
                        "encoding": "rgba8-row-major",
                        # Synthetic metadata exercises the gate; not a native render claim.
                        "sha256": hashlib.sha256(state.encode()).hexdigest(),
                    }
                    capture["machine_slot_items"] = [
                        {"container_index": 0, "item_id": "minecraft:air", "count": 0, "empty": True},
                        {"container_index": 1, "item_id": "minecraft:air", "count": 0, "empty": True},
                    ]
                capture_width = capture["width"] if is_freezer else panel_width
                capture_height = capture["height"] if is_freezer else crop_height if anchors else panel_height
                if state == "full-hover":
                    capture["hover"] = {"slot_index": 0, "slot_hitbox_center_verified": True}
                    if anchors:
                        capture["hover"].update(slot_local_x=anchors[0][0], slot_local_y=anchors[0][1])
                image = self.image_dir / name
                image.write_bytes(self._png(capture_width, capture_height))
                capture["width"] = capture_width
                capture["height"] = capture_height
                capture["sha256"] = hashlib.sha256(image.read_bytes()).hexdigest()
                if state == "full-hover":
                    tooltip_name = f"{machine}-full-hover-window.png"
                    tooltip = self.image_dir / tooltip_name
                    tooltip.write_bytes(self._png(self.window_width, self.window_height))
                    capture["tooltip_name"] = tooltip_name
                    capture["tooltip_capture_mode"] = "full_window_tooltip"
                    capture["tooltip_width"] = self.window_width
                    capture["tooltip_height"] = self.window_height
                    capture["tooltip_sha256"] = hashlib.sha256(tooltip.read_bytes()).hexdigest()
                self.proof["screenshots"].append(capture)
            if machine == "small_milking_machine":
                occupied_states = {
                    "input-occupied": [
                        {"container_index": 0, "item_id": "minecraft:bucket", "count": 3, "empty": False},
                        {"container_index": 1, "item_id": "minecraft:air", "count": 0, "empty": True},
                    ],
                    "output-occupied": [
                        {"container_index": 0, "item_id": "minecraft:bucket", "count": 3, "empty": False},
                        {"container_index": 1, "item_id": "minecraft:milk_bucket", "count": 1, "empty": False},
                    ],
                }
                for state, machine_slot_items in occupied_states.items():
                    name = f"small_milking_machine-{state}.png"
                    capture = {"name": name, "state": state, "kind": kind,
                               "screen_identity": screen_identity, "menu_id": 2, "server_menu_id": 2,
                               "fluid_amount": 0, "energy": 0, "progress": 0,
                               "machine_slot_items": machine_slot_items,
                               "capture_mode": "gui_panel", "panel_cursor_outside": True,
                               "panel_tooltips_suppressed": True,
                               "width": panel_width, "height": crop_height,
                               "crop_x": panel_x, "crop_y": crop_y}
                    image = self.image_dir / name
                    image.write_bytes(self._png(panel_width, crop_height))
                    capture["sha256"] = hashlib.sha256(image.read_bytes()).hexdigest()
                    self.proof["screenshots"].append(capture)
                self.proof["cases"][-1]["slot_item_transfers"] = {
                    "player_to_machine_input": {
                        "source_menu_index": 29, "source_player_inventory_index": 0,
                        "destination_container_index": 0, "item_id": "minecraft:bucket",
                        "source_count_before": 3, "moved_count": 3, "source_count_after": 0,
                        "destination_item_id": "minecraft:bucket", "destination_count_after": 3,
                        "quick_move_succeeded": True,
                    },
                    "machine_output_to_player": {
                        "source_menu_index": 1, "source_container_index": 1,
                        "destination_player_inventory_index": 8, "destination_menu_index": 37,
                        "item_id": "minecraft:milk_bucket", "source_count_before": 1,
                        "moved_count": 1, "source_count_after": 0,
                        "destination_inventory_count_after": 1, "quick_move_succeeded": True,
                    },
                }
            if machine == "small_freezer":
                name = "small_freezer-near-end.png"
                capture = {"name": name, "state": "near-end", "kind": kind,
                           "screen_identity": screen_identity, "menu_id": 2, "server_menu_id": 2,
                           "fluid_amount": 0, "energy": 8, "progress": 0,
                           "freezer_progress_ticks": 178, "freezer_phase": 3,
                           "capture_mode": "native_thermal_canvas_crop", "panel_cursor_outside": True,
                           "panel_tooltips_suppressed": False}
                capture.update(self._thermal_crop_fields())
                image = self.image_dir / name
                image.write_bytes(self._png(capture["width"], capture["height"]))
                capture["sha256"] = hashlib.sha256(image.read_bytes()).hexdigest()
                self.proof["screenshots"].append(capture)
        self.logs = f"IEDCTR_CORRECTED_MACHINE_GUI PASSED nonce={self.nonce}"

    def tearDown(self):
        self.temp.cleanup()

    def _thermal_crop_fields(self):
        def f32(value):
            return struct.unpack("!f", struct.pack("!f", value))[0]
        gui_width, gui_height = 1280, self.window_height
        margin = min(6.0, (min(gui_width, gui_height) - 1.0) / 2.0)
        scale = f32(min(0.78, (gui_width - 2 * margin) / 281.0,
                        (gui_height - 2 * margin) / 313.0))
        origin_x = f32((gui_width - 281.0 * scale) / 2.0)
        origin_y = f32((gui_height - 313.0 * scale) / 2.0)
        width = math.floor(f32(f32(281.0 * scale) * 1.0) + 0.5)
        height = math.floor(f32(f32(313.0 * scale) * 1.0) + 0.5)
        return {"panel_width": 281, "panel_height": 313,
                "framebuffer_width": self.window_width, "framebuffer_height": self.window_height,
                "crop_x": math.floor(origin_x + 0.5), "crop_y": math.floor(origin_y + 0.5),
                "view_scale": scale, "origin_x": origin_x, "origin_y": origin_y,
                "gui_width": gui_width, "gui_height": gui_height,
                "energy_capacity": 16000,
                "width": width, "height": height}

    @staticmethod
    def _png(width, height):
        def chunk(kind, payload):
            return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF)
        header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
        pixels = (b"\x00" + b"\x20\x30\x40\xff" * width) * height
        image_data = zlib.compress(pixels, 1)
        return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
                + chunk(b"tEXt", b"fixture\x00" + b"x" * 1200)
                + chunk(b"IDAT", image_data) + chunk(b"IEND", b""))

    def check(self, proof=None, **overrides):
        args = dict(proof=self.proof if proof is None else proof, nonce=self.nonce,
                    executed_sha=self.source_sha, pr_head_sha=self.pr_head_sha,
                    directory=self.directory, window_width=self.window_width,
                    window_height=self.window_height, language="fr_fr", logs=self.logs)
        args.update(overrides)
        return validate_corrected_machine_gui_proof(**args)

    def test_live_corrected_gui_requires_fitted_schema(self):
        with self.assertRaises(SmokeFailure):
            self.check(require_fitted_panels=True)

    def test_fitted_schema_rejects_raw_logical_canvas_as_screen_bounds(self):
        proof = copy.deepcopy(self.proof)
        proof["schema_version"] = 3
        milking = next(c for c in proof["cases"] if c["machine_id"] == "small_milking_machine")
        # Previously the 283-pixel canvas was centered without fitting, with
        # its upper and lower edges outside this real 260-pixel profile.
        milking["screen_bounds"] = [498, -11, 781, 272]
        with self.assertRaisesRegex(SmokeFailure, "Live fitted screen bounds differ for small_milking_machine"):
            self.check(proof, require_fitted_panels=True)

    def test_requires_explicit_legacy_diagnostic_not_default_qualification(self):
        for field, values in {
            "freezer_legacy_selector": [None, "iedctr.dev.freezerV5LiveEnergy=true", "false"],
            "freezer_qualification": [None, "normal-dynamic"],
            "barrel_legacy_selector": [None, "iedctr.dev.barrelV5Reference=true", "false"],
            "barrel_qualification": [None, "default", "packaged-default"],
            "solar_legacy_selector": [None, "iedctr.dev.solarV2Reference=true", "false", "iedctr.dev.solarV2Reference=FALSE"],
            "solar_qualification": [None, "default", "packaged-default"],
        }.items():
            for value in values:
                bad = copy.deepcopy(self.proof)
                bad[field] = value
                with self.subTest(field=field, value=value), self.assertRaises(SmokeFailure):
                    self.check(bad)

    def test_requires_solar_legacy_proof_fields(self):
        for field in ("solar_legacy_selector", "solar_qualification"):
            bad = copy.deepcopy(self.proof)
            del bad[field]
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(bad)

    def test_lava_and_milk_require_matching_native_identity_and_texture(self):
        for fluid, texture in (("lava", "minecraft:block/lava_still"), ("milk", "neoforge:block/milk_still")):
            proof = copy.deepcopy(self.proof)
            proof["barrel_fixture_fluid"] = "minecraft:" + fluid
            for capture in proof["screenshots"]:
                if capture["name"] in ("fluid_barrel-mid.png", "fluid_barrel-full-hover.png"):
                    capture["barrel_fluid_pixels"].update(fluid_id="minecraft:" + fluid, still_texture=texture)
            self.check(proof, barrel_fluid=fluid)
            with self.assertRaises(SmokeFailure): self.check(proof)
            for state in ("mid", "full-hover"):
                for field, value in (("fluid_id", "minecraft:water"), ("still_texture", "minecraft:block/water_still")):
                    bad = copy.deepcopy(proof)
                    next(c for c in bad["screenshots"] if c["name"] == f"fluid_barrel-{state}.png")["barrel_fluid_pixels"][field] = value
                    with self.assertRaises(SmokeFailure): self.check(bad, barrel_fluid=fluid)

    def test_missing_or_unsupported_barrel_fixture_fluid_fails(self):
        proof = copy.deepcopy(self.proof)
        del proof["barrel_fixture_fluid"]
        with self.assertRaises(SmokeFailure): self.check(proof)
        with self.assertRaises(SmokeFailure): self.check(barrel_fluid="oil")

    def test_accepts_seven_live_menus_with_explicit_independent_tree_qualification(self):
        self.assertEqual(self.check(), self.proof)

    def test_rejects_missing_capture_bad_hash_or_wrong_live_slot_geometry(self):
        missing = copy.deepcopy(self.proof)
        missing["screenshots"].pop()
        with self.assertRaises(SmokeFailure): self.check(missing)
        bad_hash = copy.deepcopy(self.proof)
        bad_hash["screenshots"][0]["sha256"] = "0" * 64
        with self.assertRaises(SmokeFailure): self.check(bad_hash)
        bad_slot = copy.deepcopy(self.proof)
        bad_slot["cases"][1]["machine_slots"][0]["x"] += 1
        with self.assertRaises(SmokeFailure): self.check(bad_slot)

    def test_rejects_relocated_milking_slot_even_with_agreeing_layout_metadata(self):
        proof = copy.deepcopy(self.proof)
        milking = next(case for case in proof["cases"] if case["machine_id"] == "small_milking_machine")
        slot = milking["machine_slots"][0]
        slot["x"] += 1
        slot["layout_x"] += 1
        with self.assertRaisesRegex(SmokeFailure, "approved V5C artwork for small_milking_machine index 0"):
            self.check(proof)
        milking["presentation"] = "legacy"
        with self.assertRaisesRegex(SmokeFailure, "Wrong active artwork presentation"):
            self.check(proof)

    def test_rejects_milking_crop_or_hover_from_the_old_presentation(self):
        for field, value in (("crop_y", 1), ("hover", {"slot_index": 0, "slot_hitbox_center_verified": True,
                                                       "slot_local_x": 51, "slot_local_y": 91})):
            proof = copy.deepcopy(self.proof)
            capture = next(c for c in proof["screenshots"] if c["name"] == "small_milking_machine-full-hover.png")
            capture[field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure):
                self.check(proof)

    def test_rejects_panel_capture_with_cursor_over_the_gui(self):
        proof = copy.deepcopy(self.proof)
        proof["screenshots"][0]["panel_cursor_outside"] = False
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_panel_capture_with_tooltips_visible(self):
        proof = copy.deepcopy(self.proof)
        proof["screenshots"][0]["panel_tooltips_suppressed"] = False
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_separation_keeps_every_machine_case_and_panel_required(self):
        self.assertEqual(len(self.proof["cases"]), 7)
        self.assertEqual(len(self.proof["screenshots"]), 24)
        for machine in self.MACHINES:
            with self.subTest(machine=machine):
                proof = copy.deepcopy(self.proof)
                proof["cases"] = [case for case in proof["cases"] if case["machine_id"] != machine]
                with self.assertRaises(SmokeFailure): self.check(proof)
        for capture in self.proof["screenshots"]:
            with self.subTest(capture=capture["name"]):
                proof = copy.deepcopy(self.proof)
                proof["screenshots"] = [item for item in proof["screenshots"] if item["name"] != capture["name"]]
                with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_missing_or_changed_coverage_scope(self):
        for field in ("schema_version", "coverage_scope", "tree_cutter_qualification"):
            for value in (None, "legacy-badge-only", True):
                with self.subTest(field=field, value=value):
                    proof = copy.deepcopy(self.proof)
                    if value is None:
                        del proof[field]
                    else:
                        proof[field] = value
                    with self.assertRaises(SmokeFailure): self.check(proof)

    def test_thermal_freezer_proves_two_machine_slots_and_reserved_protocol_index(self):
        freezer = next(case for case in self.proof["cases"] if case["machine_id"] == "small_freezer")
        self.assertEqual((freezer["visible_machine_slots"], freezer["protocol_machine_slots"],
                          freezer["visible_screen_slots"], freezer["total_slots"]), (2, 3, 38, 39))
        self.assertEqual([slot["menu_index"] for slot in freezer["menu_slots"] if slot["active"]][:2], [0, 2])
        self.assertFalse(freezer["menu_slots"][1]["active"])
        self.assertEqual(len({(slot["x"], slot["y"]) for slot in freezer["menu_slots"] if slot["active"]}), 38)

    def test_rejects_wrong_thermal_slots_canvas_crop_or_transform(self):
        mutations = (
            lambda p: next(c for c in p["cases"] if c["machine_id"] == "small_freezer").update(visible_machine_slots=3),
            lambda p: next(c for c in p["cases"] if c["machine_id"] == "small_freezer")["menu_slots"][1].update(active=True),
            lambda p: next(c for c in p["cases"] if c["machine_id"] == "small_freezer")["menu_slots"][2].update(x=168),
            lambda p: next(c for c in p["cases"] if c["machine_id"] == "small_freezer")["menu_slots"].pop(1),
            lambda p: next(c for c in p["screenshots"] if c["name"] == "small_freezer-mid.png").update(capture_mode="gui_panel"),
            lambda p: next(c for c in p["screenshots"] if c["name"] == "small_freezer-mid.png").update(crop_x=0),
            lambda p: next(c for c in p["screenshots"] if c["name"] == "small_freezer-mid.png").update(framebuffer_width=640),
            lambda p: next(c for c in p["screenshots"] if c["name"] == "small_freezer-mid.png").update(panel_height=235),
        )
        for mutate in mutations:
            with self.subTest(mutation=mutate):
                proof = copy.deepcopy(self.proof)
                mutate(proof)
                with self.assertRaises(SmokeFailure):
                    self.check(proof)

    def test_rejects_legacy_tree_badge_claim_or_extra_capture(self):
        proof = copy.deepcopy(self.proof)
        proof["tree_cutter_badge_only_capture"] = {}
        with self.assertRaises(SmokeFailure): self.check(proof)
        proof = copy.deepcopy(self.proof)
        proof["screenshots"].append({"name": "small_tree_cutter-badge-only.png"})
        with self.assertRaises(SmokeFailure): self.check(proof)
        (self.image_dir / "small_tree_cutter-badge-only.png").write_bytes(self._png(228, 212))
        with self.assertRaises(SmokeFailure): self.check()

    def test_rejects_freezer_frame_that_did_not_capture_near_completion(self):
        proof = copy.deepcopy(self.proof)
        near_end = next(item for item in proof["screenshots"] if item["name"] == "small_freezer-near-end.png")
        near_end["freezer_progress_ticks"] = 0
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_stale_freezer_phase_despite_near_complete_progress(self):
        # Near-complete work cannot substitute for synchronized frost phase 3.
        proof = copy.deepcopy(self.proof)
        near = next(image for image in proof["screenshots"]
                    if image["name"] == "small_freezer-near-end.png")
        self.assertEqual(near["freezer_progress_ticks"], 178)
        near["freezer_phase"] = 2
        with self.assertRaisesRegex(SmokeFailure, "Freezer near-end"):
            self.check(proof)

    def test_rejects_missing_malformed_or_duplicate_milking_tank_pixels(self):
        name = "small_milking_machine-mid.png"
        for mutation in ("missing", "hash", "roi", "encoding", "duplicate"):
            with self.subTest(mutation=mutation):
                proof = copy.deepcopy(self.proof)
                capture = next(item for item in proof["screenshots"] if item["name"] == name)
                if mutation == "missing":
                    del capture["tank_pixels"]
                elif mutation == "hash":
                    capture["tank_pixels"]["sha256"] = "not-a-hash"
                elif mutation == "roi":
                    capture["tank_pixels"]["x"] = 146  # Amount label is not tank evidence.
                elif mutation == "encoding":
                    capture["tank_pixels"]["encoding"] = "png-file"
                else:
                    full = next(item for item in proof["screenshots"]
                                if item["name"] == "small_milking_machine-full-hover.png")
                    capture["tank_pixels"]["sha256"] = full["tank_pixels"]["sha256"]
                with self.assertRaises(SmokeFailure):
                    self.check(proof)

    def test_rejects_incorrect_milking_items_or_quick_move_counts(self):
        proof = copy.deepcopy(self.proof)
        empty = next(item for item in proof["screenshots"]
                     if item["name"] == "small_milking_machine-empty.png")
        empty["machine_slot_items"][0].update(item_id="minecraft:bucket", count=1, empty=False)
        with self.assertRaises(SmokeFailure): self.check(proof)

        proof = copy.deepcopy(self.proof)
        occupied = next(item for item in proof["screenshots"]
                        if item["name"] == "small_milking_machine-input-occupied.png")
        occupied["machine_slot_items"][0]["count"] = 2
        with self.assertRaises(SmokeFailure): self.check(proof)

        proof = copy.deepcopy(self.proof)
        occupied = next(item for item in proof["screenshots"]
                        if item["name"] == "small_milking_machine-output-occupied.png")
        occupied["machine_slot_items"][1]["item_id"] = "minecraft:bucket"
        with self.assertRaises(SmokeFailure): self.check(proof)

        proof = copy.deepcopy(self.proof)
        case = next(item for item in proof["cases"] if item["machine_id"] == "small_milking_machine")
        case["slot_item_transfers"]["player_to_machine_input"]["moved_count"] = 2
        with self.assertRaises(SmokeFailure): self.check(proof)

        proof = copy.deepcopy(self.proof)
        case = next(item for item in proof["cases"] if item["machine_id"] == "small_milking_machine")
        case["slot_item_transfers"]["machine_output_to_player"]["destination_menu_index"] = 36
        with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_flat_or_missing_barrel_sprite_evidence(self):
        for state in ("empty", "mid", "full-hover"):
            for mutation in ("missing", "roi", "color_count", "fluid_id", "texture", "tint"):
                if state == "empty" and mutation in ("texture", "tint"):
                    continue
                with self.subTest(state=state, mutation=mutation):
                    proof = copy.deepcopy(self.proof)
                    capture = next(item for item in proof["screenshots"]
                                   if item["name"] == f"fluid_barrel-{state}.png")
                    sample = capture["barrel_fluid_pixels"]
                    if mutation == "missing": del capture["barrel_fluid_pixels"]
                    elif mutation == "roi": sample["x"] = 95  # Glass highlight cannot prove textured fluid.
                    elif mutation == "color_count": sample["distinct_rgba_colors"] = 2 if state == "empty" else 1
                    elif mutation == "fluid_id": sample["fluid_id"] = "minecraft:lava"
                    elif mutation == "texture": sample["still_texture"] = "minecraft:missingno"
                    elif mutation == "tint": sample["tint_argb"] = "3f76e4"  # Missing alpha channel.
                    with self.assertRaises(SmokeFailure): self.check(proof)

    def test_rejects_wrong_locale_or_missing_freezer_progress(self):
        bad_locale = copy.deepcopy(self.proof)
        bad_locale["selected_language"] = "en_us"
        with self.assertRaises(SmokeFailure): self.check(bad_locale)
        freezer = next(case for case in self.proof["cases"] if case["machine_id"] == "small_freezer")
        freezer_mid = next(image for image in self.proof["screenshots"] if image["name"] == "small_freezer-mid.png")
        freezer_mid["progress"] = 0
        with self.assertRaises(SmokeFailure): self.check()

    def test_rejects_missing_or_mismatched_full_window_tooltip_capture(self):
        proof = copy.deepcopy(self.proof)
        hovered = next(item for item in proof["screenshots"] if item["name"] == "fluid_barrel-full-hover.png")
        tooltip = self.image_dir / hovered["tooltip_name"]
        tooltip.unlink()
        with self.assertRaises(SmokeFailure): self.check(proof)
        tooltip.write_bytes(self._png(self.window_width, self.window_height))
        hovered["tooltip_sha256"] = "0" * 64
        with self.assertRaises(SmokeFailure): self.check(proof)


if __name__ == "__main__":
    unittest.main()

