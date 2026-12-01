"""Synthetic rejection tests; no Minecraft execution is implied."""
import copy
import hashlib
from pathlib import Path
import tempfile
import unittest
import warnings
import zipfile
from client_mixin_smoke import SmokeFailure
from solar_packaged_proof import CLASSES, HARNESS, MOD, PREFIX, R3_TEXTURES, TEXTURES, validate_runtime

ROOT = Path(__file__).resolve().parents[2]


class RuntimeTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.prepare_runtime()

    def prepare_runtime(self, presentation=None):
        classes = CLASSES + [PREFIX+'utility.SolarGui11Geometry'] if presentation == 'r3' else CLASSES
        textures = R3_TEXTURES if presentation == 'r3' else TEXTURES
        selectors = ['iedctr.dev.solarGui11R3=false'] if presentation == 'legacy-v2' else []
        jar = Path(self.temp.name)/'normal.jar'
        with zipfile.ZipFile(jar, 'w') as archive:
            for name in classes:
                archive.writestr(name.replace('.', '/')+'.class', name.encode())
            for name in textures:
                archive.write(ROOT/'src/main/resources/assets'/MOD/name, 'assets/'+MOD+'/'+name)
        digest = hashlib.sha256(jar.read_bytes()).hexdigest()
        root = 'union:/exact-normal-jar/'
        self.report = dict(jar_path=str(jar), jar_sha256=digest, fixture_free_jar=True,
            split_packages=False, loaded_development_mods=[HARNESS],
            runtime_classpath=[str(jar), '/isolated/harness'], forbidden_main_outputs=['/main/classes', '/main/resources'])
        self.proof = dict(packaged_runtime=dict(jar_path=str(jar), jar_sha256=digest,
            fixture_free_jar=True, separate_harness_module=True,
            production_selectors_absent=not selectors, production_selectors=selectors,
            harness_mod_id=HARNESS, harness_mod_path='/isolated/harness', mod_root_uri=root,
            class_origins=[{'class': n, 'resource_uri': root+n.replace('.', '/')+'.class',
                'code_source_uri': root, 'sha256': hashlib.sha256(n.encode()).hexdigest()} for n in classes],
            active_textures=[dict(path=n, sha256=h, pack='mod/'+MOD) for n, h in textures.items()]))

    def check(self, proof=None, report=None):
        return validate_runtime(self.proof if proof is None else proof, self.report if report is None else report)

    def test_valid_runtime(self):
        self.check()


    def test_selector_absence_is_mandatory(self):
        for field,value in [('production_selectors',None),('production_selectors',['iedctr.dev.solarV2Reference=true']),('opt_in_selector',None),('opt_in_selector','iedctr.dev.solarV2Reference=false'),('production_selectors_absent',False)]:
            p=copy.deepcopy(self.proof);p['packaged_runtime'][field]=value
            with self.subTest(field=field,value=value),self.assertRaises(SmokeFailure):self.check(p)

    def test_v2_receipts_cannot_qualify_the_default_r3_profile(self):
        with self.assertRaisesRegex(SmokeFailure, 'Incomplete class provenance'):
            validate_runtime(self.proof, self.report, presentation='r3')
        self.proof['packaged_runtime'].update(
            production_selectors_absent=False,
            production_selectors=['iedctr.dev.solarGui11R3=false'])
        validate_runtime(self.proof, self.report, presentation='legacy-v2')
        with self.assertRaisesRegex(SmokeFailure, 'independent default Solar'):
            validate_runtime(self.proof, self.report, presentation='r3')

    def test_java_equivalent_uri(self):
        for row in self.proof['packaged_runtime']['class_origins']:
            row['code_source_uri'] = 'file:'+self.report['jar_path']
        self.check()

    def test_reject_runtime_corruption(self):
        mutations = [lambda p: p.pop('packaged_runtime'),
            lambda p: p['packaged_runtime'].update(production_selectors_absent=False),
            lambda p: p['packaged_runtime'].update(separate_harness_module=False),
            lambda p: p['packaged_runtime'].update(jar_sha256='0'*64),
            lambda p: p['packaged_runtime'].update(harness_mod_id=MOD),
            lambda p: p['packaged_runtime'].update(harness_mod_path=self.report['jar_path']),
            lambda p: p['packaged_runtime']['class_origins'].pop(),
            lambda p: p['packaged_runtime']['class_origins'][0].update(resource_uri='file:/main/classes/foo.class'),
            lambda p: p['packaged_runtime']['class_origins'][0].update(code_source_uri='file:/source-output/'),
            lambda p: p['packaged_runtime']['class_origins'][0].update(sha256='0'*64),
            lambda p: p['packaged_runtime']['active_textures'][0].update(pack='file/override.zip'),
            lambda p: p['packaged_runtime']['active_textures'][0].update(sha256='0'*64),
            lambda p: p['packaged_runtime']['active_textures'].pop()]
        for change in mutations:
            proof = copy.deepcopy(self.proof)
            change(proof)
            with self.subTest(change=change), self.assertRaises(SmokeFailure): self.check(proof)

    def test_reject_unsafe_uris(self):
        for field in ('code_source_uri', 'resource_uri'):
            for suffix in ('?other=true', '#other'):
                proof = copy.deepcopy(self.proof)
                proof['packaged_runtime']['class_origins'][0][field] += suffix
                with self.subTest(field=field, suffix=suffix), self.assertRaises(SmokeFailure): self.check(proof)

    def test_reject_main_output_and_wrong_registration(self):
        for field, value in [('loaded_development_mods', [MOD, HARNESS]), ('split_packages', True),
            ('fixture_free_jar', False), ('runtime_classpath', [self.report['jar_path'], '/main/else/../classes']),
            ('runtime_classpath', ['/other.jar']), ('forbidden_main_outputs', [])]:
            report = copy.deepcopy(self.report)
            report[field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure): self.check(report=report)

    def test_reject_leaked_harness_and_duplicate_entries(self):
        for name in ('com/oblixorprime/iedctrtest/solar/Leak.class', CLASSES[0].replace('.', '/')+'.class'):
            with zipfile.ZipFile(self.report['jar_path'], 'a') as archive:
                with warnings.catch_warnings():
                    warnings.simplefilter('ignore', UserWarning)
                    archive.writestr(name, b'bad')
            digest = hashlib.sha256(Path(self.report['jar_path']).read_bytes()).hexdigest()
            self.report['jar_sha256'] = self.proof['packaged_runtime']['jar_sha256'] = digest
            with self.subTest(name=name), self.assertRaises(SmokeFailure): self.check()


    def test_strict_boolean_flags(self):
        for target, fields in [('report', ('fixture_free_jar', 'split_packages')),
                ('runtime', ('fixture_free_jar', 'separate_harness_module', 'production_selectors_absent'))]:
            for field in fields:
                for value in (0, 1, 'true', 'false', None):
                    proof, report = copy.deepcopy(self.proof), copy.deepcopy(self.report)
                    (report if target == 'report' else proof['packaged_runtime'])[field] = value
                    with self.subTest(target=target, field=field, value=value), self.assertRaises(SmokeFailure):
                        self.check(proof, report)

    def test_jar_bytes_not_just_reported_digest(self):
        with open(self.report['jar_path'], 'ab') as stream:
            stream.write(b'changed archive bytes')
        with self.assertRaises(SmokeFailure): self.check()

    def test_substring_module_and_resource_origins_rejected(self):
        for field in ('code_source_uri', 'resource_uri'):
            for prefix, suffix in (('union:/unrelated/', ''), ('', '-other'), ('', '/../other/')):
                proof = copy.deepcopy(self.proof)
                row = proof['packaged_runtime']['class_origins'][0]
                row[field] = prefix+row[field]+suffix
                with self.subTest(field=field, prefix=prefix, suffix=suffix), self.assertRaises(SmokeFailure):
                    self.check(proof)

    def test_root_query_fragment_and_missing_slash_rejected(self):
        for root in ('union:/exact-normal-jar', 'union:/exact-normal-jar/?x=1/',
                     'union:/exact-normal-jar/#other/', None):
            proof = copy.deepcopy(self.proof)
            proof['packaged_runtime']['mod_root_uri'] = root
            with self.subTest(root=root), self.assertRaises(SmokeFailure): self.check(proof)

    def test_malformed_paths_rejected(self):
        for target, field in (('report', 'jar_path'), ('runtime', 'jar_path'), ('runtime', 'harness_mod_path')):
            for value in (None, False, 1, [], ''):
                proof, report = copy.deepcopy(self.proof), copy.deepcopy(self.report)
                (report if target == 'report' else proof['packaged_runtime'])[field] = value
                with self.subTest(target=target, field=field, value=value), self.assertRaises(SmokeFailure):
                    self.check(proof, report)

    def test_old_in_production_driver_rejected(self):
        name = 'com/oblixorprime/engineersdecorreforged/client/validation/NativeSolarV2ReferenceValidation.class'
        with zipfile.ZipFile(self.report['jar_path'], 'a') as archive:
            archive.writestr(name, b'legacy test driver')
        digest = hashlib.sha256(Path(self.report['jar_path']).read_bytes()).hexdigest()
        self.report['jar_sha256'] = self.proof['packaged_runtime']['jar_sha256'] = digest
        with self.assertRaisesRegex(SmokeFailure, 'Driver leaked'): self.check()

    def test_classpath_symlink_cannot_hide_main_outputs(self):
        main = Path(self.temp.name)/'main'
        main.mkdir()
        alias = Path(self.temp.name)/'alias'
        alias.symlink_to(main, target_is_directory=True)
        self.report['forbidden_main_outputs'] = [str(main)]
        self.report['runtime_classpath'].append(str(alias))
        with self.assertRaises(SmokeFailure): self.check()

    def test_reordered_or_duplicate_classes_rejected(self):
        for reverse in (False, True):
            proof = copy.deepcopy(self.proof)
            rows = proof['packaged_runtime']['class_origins']
            if reverse: rows.reverse()
            else: rows[-1] = copy.deepcopy(rows[0])
            with self.subTest(reverse=reverse), self.assertRaises(SmokeFailure): self.check(proof)


    def test_rehashed_class_and_artwork_bytes_rejected(self):
        jar = Path(self.report['jar_path'])
        original = jar.read_bytes()
        for entry in (CLASSES[0].replace('.', '/')+'.class', 'assets/'+MOD+'/'+next(iter(TEXTURES))):
            with zipfile.ZipFile(jar) as archive:
                entries = {name: archive.read(name) for name in archive.namelist()}
            entries[entry] = b'changed bytes'
            with zipfile.ZipFile(jar, 'w') as archive:
                for name, data in entries.items(): archive.writestr(name, data)
            digest = hashlib.sha256(jar.read_bytes()).hexdigest()
            self.report['jar_sha256'] = self.proof['packaged_runtime']['jar_sha256'] = digest
            with self.subTest(entry=entry), self.assertRaises(SmokeFailure): self.check()
            jar.write_bytes(original)

    def test_missing_or_unreadable_archive_rejected(self):
        jar = Path(self.report['jar_path'])
        jar.write_bytes(b'not a ZIP archive')
        digest = hashlib.sha256(jar.read_bytes()).hexdigest()
        self.report['jar_sha256'] = self.proof['packaged_runtime']['jar_sha256'] = digest
        with self.assertRaises(SmokeFailure): self.check()
        jar.unlink()
        with self.assertRaises(SmokeFailure): self.check()

    def test_other_test_namespace_leak_rejected(self):
        with zipfile.ZipFile(self.report['jar_path'], 'a') as archive:
            archive.writestr('com/oblixorprime/iedctrtest/unrelated/Leak.class', b'test driver')
        digest = hashlib.sha256(Path(self.report['jar_path']).read_bytes()).hexdigest()
        self.report['jar_sha256'] = self.proof['packaged_runtime']['jar_sha256'] = digest
        with self.assertRaisesRegex(SmokeFailure, 'Driver leaked'): self.check()


    def relocated_evidence(self):
        archive = Path(self.temp.name)/'tested-production.jar'
        Path(self.report['jar_path']).rename(archive)
        original_path = '/unavailable-ci-run/worker/build/libs/normal.jar'
        self.report['jar_path'] = original_path
        self.report['runtime_classpath'][0] = original_path
        self.proof['packaged_runtime']['jar_path'] = original_path
        for row in self.proof['packaged_runtime']['class_origins']:
            row['code_source_uri'] = 'file:'+original_path
        return archive

    def test_relocated_archive_preserves_evidence_and_original_uri(self):
        archive = self.relocated_evidence()
        before = copy.deepcopy((self.proof, self.report))
        self.assertIs(validate_runtime(self.proof, self.report, archive_path=archive), self.proof)
        self.assertEqual(before, (self.proof, self.report))
        with self.assertRaises(SmokeFailure): self.check()

    def test_relocated_changed_archive_rejected(self):
        archive = self.relocated_evidence()
        archive.write_bytes(archive.read_bytes()+b'changed')
        with self.assertRaises(SmokeFailure):
            validate_runtime(self.proof, self.report, archive_path=archive)

    def test_relocated_origin_must_not_be_substituted(self):
        archive = self.relocated_evidence()
        for field, value in [('code_source_uri', archive.as_uri()),
                             ('resource_uri', archive.as_uri()+'/Other.class'),
                             ('code_source_uri', 'file:/other-ci-run/normal.jar')]:
            proof = copy.deepcopy(self.proof)
            proof['packaged_runtime']['class_origins'][0][field] = value
            with self.subTest(field=field, value=value), self.assertRaises(SmokeFailure):
                validate_runtime(proof, self.report, archive_path=archive)

    def test_relocated_paths_must_be_absolute_and_originals_must_match(self):
        archive = self.relocated_evidence()
        for target, field, value in [('report', 'jar_path', 'normal.jar'),
                ('runtime', 'jar_path', 'normal.jar'), ('runtime', 'jar_path', '/other/normal.jar'),
                ('runtime', 'harness_mod_path', 'harness'),
                ('report', 'runtime_classpath', ['normal.jar']),
                ('report', 'runtime_classpath', [str(archive)]),
                ('report', 'forbidden_main_outputs', ['main/classes'])]:
            proof, report = copy.deepcopy(self.proof), copy.deepcopy(self.report)
            (report if target == 'report' else proof['packaged_runtime'])[field] = value
            with self.subTest(target=target, field=field, value=value), self.assertRaises(SmokeFailure):
                validate_runtime(proof, report, archive_path=archive)


class ComposedProofTests(unittest.TestCase):
    def setUp(self):
        from test_solar_v2_reference_native import NativeSolarV2ProofTest
        self.physical = NativeSolarV2ProofTest()
        self.physical.setUp()
        self.addCleanup(self.physical.doCleanups)
        self.runtime = RuntimeTests()
        self.runtime.setUp()
        self.addCleanup(self.runtime.doCleanups)
        self.physical.proof['packaged_runtime'] = self.runtime.proof['packaged_runtime']

    def check(self, **kwargs):
        from solar_packaged_proof import validate_proof
        p = self.physical
        params = dict(proof=p.proof, nonce=p.nonce, source_sha=p.sha, game=p.game,
                      logs=p.logs, exit_code=0, timed_out=False, width=p.width,
                      height=p.height, language='en_us', gui_scale=p.gui_scale,
                      report=self.runtime.report)
        params.update(kwargs)
        return validate_proof(**params)

    def test_full_synthetic_png_and_runtime_evidence(self): self.check()

    def test_explicit_v2_receipt(self):
        self.runtime.prepare_runtime('legacy-v2')
        self.physical.proof['packaged_runtime'] = self.runtime.proof['packaged_runtime']
        self.check(presentation='legacy-v2')

    def test_compact_r3_receipt_and_invalid_meter(self):
        from solar_v2_reference_native import decode_png
        from test_solar_v2_reference_native import png_rows
        self.runtime.prepare_runtime('r3')
        p = self.physical
        p.proof['packaged_runtime'] = self.runtime.proof['packaged_runtime']
        p.set_captures(260, 320, r3=True)
        self.assertEqual(
            (208,110,38,4),
            tuple(p.proof['captures'][0]['energy_'+field] for field in ('x','y','width','height')))
        self.check(presentation='r3')
        for image, rgba in (('full.png', (242,164,50,255)), ('half.png', (176,129,56,255))):
            # Wrong opaque blend at full or amber spilled into the unlit half.
            # Change the same sample in both PNGs and recalculate their hashes.
            with self.subTest(image=image):
                p.set_captures(260, 320, r3=True)
                capture = next(c for c in p.proof['captures'] if c['name'] == image)
                dx, dy = 3 * capture['energy_width'] // 4, capture['energy_height'] // 2
                for name, digest, x, y in (
                    (image, 'sha256', capture['energy_x']+dx, capture['energy_y']+dy),
                    (capture['energy_name'], 'energy_sha256', dx, dy),
                ):
                    path = p.folder / name
                    w, h, pixels = decode_png(path)
                    offset = 4 * (y * w + x)
                    pixels = pixels[:offset] + bytes(rgba) + pixels[offset+4:]
                    data = png_rows(w, h, [pixels[i:i+4*w] for i in range(0,len(pixels),4*w)])
                    path.write_bytes(data)
                    capture[digest] = hashlib.sha256(data).hexdigest()
                with self.assertRaisesRegex(SmokeFailure, 'FE meter does not match empty/half/full'):
                    self.check(presentation='r3')
        with self.subTest(crop='shifted'):
            p.set_captures(260, 320, r3=True)
            p.proof['captures'][0]['energy_x'] += 1
            with self.assertRaisesRegex(SmokeFailure, 'FE energy crop geometry differs'):
                self.check(presentation='r3')

    def test_physical_suite_and_inputs_still_required(self):
        for field, value in [('suite', 'native-solar-v2-reference-v1'), ('suite', 'native-solar-v2-reference-v2'), ('physical_inputs', []),
                             ('physical_slot_clicks', 0), ('server_routes', [])]:
            proof = copy.deepcopy(self.physical.proof)
            proof[field] = value
            with self.subTest(field=field), self.assertRaises(SmokeFailure): self.check(proof=proof)

    def test_composed_gate_accepts_archived_bytes_without_rewriting_evidence(self):
        archive = self.runtime.relocated_evidence()
        self.check(archive_path=archive)

    def test_runtime_still_required(self):
        proof = copy.deepcopy(self.physical.proof)
        proof.pop('packaged_runtime')
        with self.assertRaises(SmokeFailure): self.check(proof=proof)

    def test_strict_process_values(self):
        for params in (dict(exit_code=False), dict(timed_out=0), dict(exit_code=1),
                       dict(timed_out=True), dict(logs='missing completion')):
            with self.subTest(params=params), self.assertRaises(SmokeFailure): self.check(**params)


if __name__ == '__main__': unittest.main()
