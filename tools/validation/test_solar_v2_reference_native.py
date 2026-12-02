import copy
import hashlib
import math
import os
import subprocess
import sys
from pathlib import Path
import struct
import tempfile
import unittest
import zlib

from solar_v2_reference_native import (ART_SHA, CASES, CAPTURES, R3_ART_SHA, R3_SUITE, SCREEN_CLASS, SUITE,
                                    SmokeFailure, OWNED_DISPLAY_SCRIPT, INPUT_METHOD, expected_inputs, expected_geometry, expected_presentation_bounds, validate_proof, image_evidence, decode_png)


def png_bytes(w,h,seed):
    def chunk(name,data):
        return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress((b'\0'+bytes([seed,0,0,255])*w)*h))+chunk(b'IEND',b'')


def png_rows(w,h,rows):
    def chunk(name,data):
        return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+r for r in rows)))+chunk(b'IEND',b'')


class NativeSolarV2ProofTest(unittest.TestCase):
    CACHE={}
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.game=Path(self.tmp.name)/'run';self.folder=self.game/'solar-v2-reference-screenshots';self.folder.mkdir(parents=True)
        self.nonce='a'*32;self.sha='b'*40
        self.logs=f'IEDCTR_SOLAR_V2_REFERENCE PASSED nonce={self.nonce}'
        self.proof={'suite':SUITE,'nonce':self.nonce,'executed_source_sha':self.sha,'status':'passed_bounded_smoke',
                    'source_art_sha256':ART_SHA,'actual_integrated_world':True,'native_visual_acceptance':False,
                    'selected_language':'en_us','menu_slot_count':37,'slot_routes':list(range(37)),
                    'cases':sorted(CASES),'captures':[], 'cell_item':'immersiveengineering:capacitor_lv',
                    'cell_initial_buffer_fe':1000,'cell_initial_item_fe':0,'cell_charged_fe':256,'cell_remaining_buffer_fe':744}
        self.proof['input_method']=INPUT_METHOD;self.proof['physical_slot_clicks']=76
        self.proof['server_routes']=[dict(source_slot=i,destination_slot=29 if i==28 else 28,menu_id=1,
            picked_source_count=0,picked_carried_count=1,picked_total=1,returned_source_count=0,
            returned_destination_count=1,returned_carried_count=0,returned_total=1) for i in range(37)]
        self.set_captures(720)

    def set_captures(self,height,width=1280,gui_scale=1,*,r3=False):
        self.width=width;self.height=height;self.gui_scale=gui_scale;self.proof['captures']=[]
        self.proof.update(suite=R3_SUITE if r3 else SUITE, source_art_sha256=R3_ART_SHA if r3 else ART_SHA)
        self.proof['physical_inputs']=[dict(e,observed_gui_x=e['target_gui_x'],observed_gui_y=e['target_gui_y'],menu_id=1)
                                       for e in expected_inputs(width,height,gui_scale,r3=r3)]
        key=(width,height,gui_scale,r3)
        if key in self.CACHE:
            metadata,files=self.CACHE[key]
            self.proof.update(copy.deepcopy(metadata))
            for name,data in files.items():(self.folder/name).write_bytes(data)
            return
        viewport,scale,(tx,ty,tw,th)=expected_geometry(width,height,gui_scale,r3=r3)
        # R3 test colors use a non-black substrate and a separately calculated
        # 176/255 source-over result for amber (242,164,50).
        unlit = bytes((30,50,70,255) if r3 else (0,0,0,255))
        lit = bytes((176,129,56,255) if r3 else (242,164,50,255))
        self.proof.update(viewport)
        for i,(name,fraction) in enumerate(CAPTURES.items()):
            rows=[]
            for y in range(height):
                row=bytearray(bytes([30,30,30,255])*width)
                if ty<=y<ty+th:
                    row[tx*4:(tx+tw)*4]=unlit*tw
                    fill=tw*fraction//2
                    row[tx*4:(tx+fill)*4]=lit*fill
                rows.append(bytes(row))
            data=png_rows(width,height,rows);(self.folder/name).write_bytes(data)
            tn=name[:-4]+'-energy.png';tank=png_rows(tw,th,[row[tx*4:(tx+tw)*4] for row in rows[ty:ty+th]]);(self.folder/tn).write_bytes(tank)
            ring=image_evidence(self.folder/name,self.folder/tn,width,height,gui_scale,r3=r3)
            self.proof['captures'].append({'parked_render_frames':2,'pointer_parked':True,'name':name,'sha256':hashlib.sha256(data).hexdigest(),
                **viewport,**expected_presentation_bounds(width,height,gui_scale,r3=r3),'width':width,'height':height,'view_scale':scale,'menu_id':1,'screen_class':SCREEN_CLASS,
                'capacity':64000,'amount':64000*fraction//2,'comparator':math.ceil(fraction*7.5),'sync_granularity_fe':100,'energy_name':tn,'energy_width':tw,'energy_height':th,
                'energy_x':tx,'energy_y':ty,
                'energy_sha256':hashlib.sha256(tank).hexdigest(),'frame_exterior_sha256':ring})
        self.CACHE[key]=({k:copy.deepcopy(self.proof[k]) for k in (*viewport,'captures')},
                         {f.name:f.read_bytes() for f in self.folder.glob('*.png')})

    def validate(self,proof=None,**kwargs):
        opts=dict(logs=self.logs,exit_code=0,timed_out=False,width=self.width,height=self.height,
                  language=self.proof['selected_language'],gui_scale=self.gui_scale);opts.update(kwargs)
        return validate_proof(self.proof if proof is None else proof,self.nonce,self.sha,self.game,**opts)

    def test_physical_evidence_fail_closed(self):
        for key,value in [('input_method','Screen.mouseClicked'),('physical_slot_clicks',True),
                          ('physical_slot_clicks',74),('physical_inputs',[]),('server_routes',[])]:
            p=copy.deepcopy(self.proof);p[key]=value
            with self.subTest(key=key),self.assertRaises(SmokeFailure):self.validate(p)
        for section in ('physical_inputs','server_routes'):
            p=copy.deepcopy(self.proof);del p[section]
            with self.assertRaises(SmokeFailure):self.validate(p)
            for key in self.proof[section][0]:
                for value in (None,True,'wrong',float('nan'),-123):
                    p=copy.deepcopy(self.proof);p[section][0][key]=value
                    with self.subTest(section=section,key=key,value=value),self.assertRaises(SmokeFailure):self.validate(p)
        p=copy.deepcopy(self.proof);p['physical_inputs'][2]=p['physical_inputs'][3]
        with self.assertRaises(SmokeFailure):self.validate(p)
        p=copy.deepcopy(self.proof);p['physical_inputs'][0]['observed_gui_x']+=2
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_clean_render_evidence_required(self):
        for key,value in [('parked_render_frames',0),('parked_render_frames',1),('parked_render_frames',True),
                          ('parked_render_frames',2.0),('pointer_parked',False),('pointer_parked',1)]:
            p=copy.deepcopy(self.proof);p['captures'][0][key]=value
            with self.subTest(key=key,value=value),self.assertRaises(SmokeFailure):self.validate(p)

    def test_owned_display_marker(self):
        guard=Path(self.tmp.name)/'guard.py';guard.write_text(OWNED_DISPLAY_SCRIPT)
        marker=self.game/'.iedctr-client-gameplay-nonce';marker.write_text(self.nonce)
        env=dict(os.environ,DISPLAY=':777',IEDCTR_GAMEPLAY_DIR=str(self.game),IEDCTR_GAMEPLAY_NONCE=self.nonce)
        command=[sys.executable,str(guard),sys.executable,'-c','pass']
        result=subprocess.run(command,env=env,capture_output=True)
        self.assertEqual(result.returncode,0,result.stderr)
        self.assertEqual((self.game/'.iedctr-solar-xvfb').read_text(),self.nonce+'\n:777')
        self.assertNotEqual(subprocess.run(command,env=env,capture_output=True).returncode,0)
    def test_owned_display_rejects_invalid_display_or_nonce(self):
        guard=Path(self.tmp.name)/'guard.py';guard.write_text(OWNED_DISPLAY_SCRIPT)
        (self.game/'.iedctr-client-gameplay-nonce').write_text(self.nonce)
        for display,nonce in [('remote:0',self.nonce),('',self.nonce),(':777','stale')]:
            env=dict(os.environ,DISPLAY=display,IEDCTR_GAMEPLAY_DIR=str(self.game),IEDCTR_GAMEPLAY_NONCE=nonce)
            result=subprocess.run([sys.executable,str(guard),sys.executable,'-c','pass'],env=env,capture_output=True)
            self.assertNotEqual(result.returncode,0)
            self.assertFalse((self.game/'.iedctr-solar-xvfb').exists())

    def test_complete_bounded_en720(self):self.validate()
    def test_complete_bounded_fr260(self):
        self.set_captures(260);self.proof['selected_language']='fr_fr';self.validate()
    def test_complete_bounded_hd_scales_1_2_3(self):
        for gui_scale in (1,2,3):
            with self.subTest(gui_scale=gui_scale):
                self.set_captures(1080,1920,gui_scale);self.validate()
    def test_expected_framebuffer_geometry(self):
        profiles=[(1280,720,1,(480,347,283,12)),(1280,260,1,(546,123,166,6)),
                  (1920,1080,1,(800,527,283,12)),(1920,1080,2,(640,514,566,24)),
                  (1920,1080,3,(561,510,705,27))]
        for w,h,s,crop in profiles:
            self.assertEqual(expected_geometry(w,h,s)[2],crop)
    def test_public_presentation_bounds_fixed_profiles(self):
        profiles=[(1280,720,1,(431,151,418,418)),(1280,260,1,(516,6,248,248)),
                  (1920,1080,1,(751,331,418,418)),(1920,1080,2,(271,61,418,418)),
                  (1920,1080,3,(146,6,348,348))]
        for w,h,scale,bounds in profiles:
            with self.subTest(width=w,height=h,scale=scale):
                actual=expected_presentation_bounds(w,h,scale)
                self.assertEqual(tuple(actual.values()),bounds)
    def test_old_untransformed_public_bounds_rejected(self):
        self.set_captures(1080,1920,3)
        p=copy.deepcopy(self.proof)
        for capture in p['captures']:
            capture.update(presentation_gui_left=0,presentation_gui_top=0,
                           presentation_gui_width=418,presentation_gui_height=418)
        with self.assertRaisesRegex(SmokeFailure,'Public presentation bounds differ'):
            self.validate(p)
    def test_jei_overlap_pixel_rejected_with_self_consistent_metadata(self):
        self.set_captures(1080,1920,3)
        p=copy.deepcopy(self.proof)
        capture=next(c for c in p['captures'] if c['name']=='full.png')
        path=self.folder/capture['name'];w,h,pixels=decode_png(path)
        changed=bytearray(pixels)
        changed[(802*w+1476)*4]^=1  # Actual old JEI overlap, outside FE and slot masks.
        data=png_rows(w,h,[bytes(changed[y*w*4:(y+1)*w*4]) for y in range(h)])
        path.write_bytes(data);capture['sha256']=hashlib.sha256(data).hexdigest()
        capture['frame_exterior_sha256']=image_evidence(path,self.folder/capture['energy_name'],w,h,3)
        with self.assertRaisesRegex(SmokeFailure,'FE energy states changed surrounding artwork pixels'):
            self.validate(p)
    def test_public_bounds_metadata_fail_closed(self):
        self.set_captures(1080,1920,3)
        for key,expected in expected_presentation_bounds(1920,1080,3).items():
            for value in (None,True,float(expected),expected+1):
                with self.subTest(key=key,value=value):
                    p=copy.deepcopy(self.proof)
                    if value is None:del p['captures'][0][key]
                    else:p['captures'][0][key]=value
                    with self.assertRaisesRegex(SmokeFailure,'Public presentation bounds differ'):
                        self.validate(p)
    def test_odd_framebuffer_scale_3(self):
        self.set_captures(1081,1921,3);self.validate()
    def test_impossible_or_invalid_viewport(self):
        for width,height,scale in [(1280,719,3),(1280,260,2),(319,240,1),(320,239,1),
                                   (1920,1080,0),(1920,1080,4),(1920,1080,True),
                                   (1920.0,1080,1),(1920,1080.0,1)]:
            with self.subTest(width=width,height=height,gui_scale=scale):
                with self.assertRaises(SmokeFailure):expected_geometry(width,height,scale)
    def test_scale_1_fallback_cannot_pass_scale_3_request(self):
        self.set_captures(1080,1920,1)
        with self.assertRaises(SmokeFailure):self.validate(gui_scale=3)
        # Changing only the requested scale cannot disguise actual scale 1.
        self.proof['requested_gui_scale']=3
        with self.assertRaises(SmokeFailure):self.validate(gui_scale=3)
    def test_viewport_metadata_fail_closed(self):
        self.set_captures(1080,1920,3)
        for capture in (False,True):
            for key,value in [('requested_gui_scale',1),('requested_gui_scale',3.0),
                              ('actual_gui_scale',1),('actual_gui_scale',float('nan')),
                              ('actual_gui_scale',float('inf')),('actual_gui_scale',True),
                              ('gui_width',1920),('gui_height',1080),('gui_width',640.0),
                              ('framebuffer_width',640),('framebuffer_height',360)]:
                with self.subTest(capture=capture,key=key,value=value):
                    p=copy.deepcopy(self.proof);target=p['captures'][0] if capture else p;target[key]=value
                    with self.assertRaises(SmokeFailure):self.validate(p)
            for key in ('requested_gui_scale','actual_gui_scale','gui_width','gui_height',
                        'framebuffer_width','framebuffer_height'):
                with self.subTest(capture=capture,missing=key):
                    p=copy.deepcopy(self.proof);target=p['captures'][0] if capture else p;del target[key]
                    with self.assertRaises(SmokeFailure):self.validate(p)
    def test_unscaled_energy_crop_cannot_pass(self):
        self.set_captures(1080,1920,3)
        p=copy.deepcopy(self.proof);c=p['captures'][0]
        c['energy_width']=30;c['energy_height']=58
        data=png_bytes(30,58,0);(self.folder/c['energy_name']).write_bytes(data)
        c['energy_sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaises(SmokeFailure):self.validate(p)
        # Even correct metadata and hash must not disguise wrong PNG dimensions.
        p['captures'][0]['energy_width']=90;p['captures'][0]['energy_height']=174
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_identity_and_scope_fail_closed(self):
        for key,value in [('suite','other'),('nonce','stale'),('executed_source_sha','0'*40),('source_art_sha256','0'*64),
                          ('status','passed'),('actual_integrated_world',False),('native_visual_acceptance',True),
                          ('menu_slot_count',39),('selected_language','de_de')]:
            with self.subTest(key=key):
                p=copy.deepcopy(self.proof);p[key]=value
                with self.assertRaises(SmokeFailure):self.validate(p)
    def test_missing_duplicate_or_bool_slot_routes(self):
        for value in [list(range(36)),list(range(36))+[35],[False]+list(range(1,37))]:
            p=copy.deepcopy(self.proof);p['slot_routes']=value
            with self.assertRaises(SmokeFailure):self.validate(p)
    def test_cases_must_be_complete(self):
        for value in [[],sorted(CASES)+[sorted(CASES)[0]]]:
            p=copy.deepcopy(self.proof);p['cases']=value
            with self.assertRaises(SmokeFailure):self.validate(p)
    def test_capture_metadata_rejected(self):
        for key,value in [('name','../escape.png'),('width',1279),('view_scale',float('nan')),('view_scale',.1),
                          ('capacity',0),('amount',1),('comparator',9),('sync_granularity_fe',1),('screen_class','MachineScreen'),('menu_id',0),
                          ('energy_x',620),('energy_y',244),('energy_width',999),('energy_height',999),
                          ('energy_name','../evil.png'),('frame_exterior_sha256','0'*64)]:
            with self.subTest(key=key):
                p=copy.deepcopy(self.proof);p['captures'][0][key]=value
                with self.assertRaises(SmokeFailure):self.validate(p)
    def test_capture_missing_or_duplicate(self):
        p=copy.deepcopy(self.proof);p['captures'].pop()
        with self.assertRaises(SmokeFailure):self.validate(p)
        p=copy.deepcopy(self.proof);p['captures'][1]=p['captures'][0]
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_wrong_menu_or_capacity(self):
        p=copy.deepcopy(self.proof);p['captures'][0]['menu_id']=2
        with self.assertRaises(SmokeFailure):self.validate(p)
        p=copy.deepcopy(self.proof);p['captures'][0]['capacity']=32000
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_tampered_native_image(self):
        (self.folder/'empty.png').write_bytes(b'not a PNG')
        with self.assertRaises(SmokeFailure):self.validate()
    def test_missing_native_image(self):
        (self.folder/'empty-energy.png').unlink()
        with self.assertRaises(SmokeFailure):self.validate()
    def test_symlink_image(self):
        path=self.folder/'empty.png';target=self.folder/'actual.png';path.rename(target);path.symlink_to(target)
        with self.assertRaises(SmokeFailure):self.validate()
    def test_duplicate_energy_crops(self):
        src=self.folder/'empty-energy.png';data=src.read_bytes()
        p=copy.deepcopy(self.proof)
        for c in p['captures']:
            (self.folder/c['energy_name']).write_bytes(data);c['energy_sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_cell_charge_evidence_required(self):
        for key,value in [('cell_item','minecraft:stone'),('cell_charged_fe',0),('cell_charged_fe',True),
                          ('cell_remaining_buffer_fe',1000),('cell_initial_item_fe',1)]:
            p=copy.deepcopy(self.proof);p[key]=value
            with self.assertRaises(SmokeFailure):self.validate(p)
    def test_forged_exterior_digest_rejected(self):
        p=copy.deepcopy(self.proof)
        for c in p['captures']:c['frame_exterior_sha256']='0'*64
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_crop_must_match_screenshot(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0]
        data=png_bytes(c['energy_width'],c['energy_height'],99)
        (self.folder/c['energy_name']).write_bytes(data);c['energy_sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_png_crc_rejected_even_with_matching_file_hash(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0];path=self.folder/c['name']
        data=bytearray(path.read_bytes());data[-1]^=1;path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaises(SmokeFailure):self.validate(p)
    def test_failed_fixture_surfaces_reported_error(self):
        p=copy.deepcopy(self.proof);p['status']='failed'
        p['error']='java.lang.IllegalStateException: Cell acceptance contract differs'
        p['slot_routes']=[];p['captures']=[];p['cases']=[]
        with self.assertRaisesRegex(SmokeFailure,'Native fixture did not pass; reported failure: .*Cell acceptance contract differs'):
            self.validate(p)
    def test_unclean_failed_fixture_keeps_reported_error(self):
        p=copy.deepcopy(self.proof);p['status']='failed';p['error']='Authoritative server Cell rejected capacitor'
        for kwargs in (dict(exit_code=1),dict(timed_out=True),dict(logs='FATAL java.lang.IllegalStateException: Cell contract differs')):
            with self.subTest(kwargs=kwargs):
                with self.assertRaisesRegex(SmokeFailure,'Native client did not finish cleanly; reported failure: Authoritative server Cell rejected capacitor'):
                    self.validate(p,**kwargs)
    def test_failed_fixture_diagnostic_is_bounded_single_line(self):
        p=copy.deepcopy(self.proof);p['status']='failed';p['error']='Bad contract\n\t'+'x'*2000
        with self.assertRaises(SmokeFailure) as result:self.validate(p)
        message=str(result.exception)
        self.assertNotIn('\n',message);self.assertNotIn('\t',message)
        self.assertTrue(message.startswith('Native fixture did not pass; reported failure: Bad contract '))
        self.assertLessEqual(len(message),len('Native fixture did not pass; reported failure: ')+1000)
    def test_failed_fixture_without_error_still_rejects(self):
        for error in (None,42,{},'',False):
            with self.subTest(error=error):
                p=copy.deepcopy(self.proof);p['status']='failed';p['error']=error
                with self.assertRaisesRegex(SmokeFailure,'Native fixture did not pass'):self.validate(p)
    def test_error_cannot_be_attached_to_passing_proof(self):
        for error in ('Cell acceptance contract differs',None,''):
            with self.subTest(error=error):
                p=copy.deepcopy(self.proof);p['error']=error
                with self.assertRaisesRegex(SmokeFailure,'Passing native proof must not contain a fixture error'):self.validate(p)
    def test_non_object_proof_rejected(self):
        for proof in ([],['status'],False,'passed'):
            with self.subTest(proof=proof):
                with self.assertRaisesRegex(SmokeFailure,'Native proof must be a JSON object'):self.validate(proof)
    def test_unclean_finish(self):
        for kwargs in [dict(exit_code=1),dict(timed_out=True),dict(logs='no marker')]:
            with self.assertRaises(SmokeFailure):self.validate(**kwargs)
    def test_crash_report(self):
        d=self.game/'crash-reports';d.mkdir();(d/'crash.txt').write_text('crash')
        with self.assertRaises(SmokeFailure):self.validate()

if __name__=='__main__':unittest.main()
