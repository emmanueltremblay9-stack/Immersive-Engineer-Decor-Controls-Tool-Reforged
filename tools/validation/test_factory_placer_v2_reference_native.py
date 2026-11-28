"""Synthetic pixels test validator rejection, never claim native execution."""
import copy
import hashlib
from pathlib import Path
import math
import struct
import tempfile
import unittest
import zlib
from factory_placer_v2_reference_native import *


def png_rows(w,h,rows):
    def chunk(name,data):return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+r for r in rows)))+chunk(b'IEND',b'')


def fake_class_bytes(name):
    return ('Synthetic class bytes for validator rejection only: '+name).encode()


def mechanical_identity(jar_path='/synthetic/runtime.jar'):
    uri='union:/isolated/runtime.jar%230!/'
    return dict(jar_path=jar_path,jar_sha256='0'*64,mod_root_uri=uri,
        mechanical_class_origins=[dict(**{'class':name},resource_uri=uri+name.replace('.','/')+'.class',
            code_source_uri=uri,sha256=hashlib.sha256(fake_class_bytes(name)).hexdigest()) for name in MECHANICAL_CLASSES],
        mechanical_texture_origins=[dict(resource=f'{MOD_NAMESPACE}:textures/gui/gui11_v5c/04_mechanical_r1/{asset}.png',
            sha256=values[0],source_pack='mod/'+MOD_NAMESPACE) for asset,values in MECHANICAL_RESOURCES.items()])


class MechanicalRuntimeReceiptTest(unittest.TestCase):
    """Synthetic receipts/fake class bytes test rejection, never Java execution."""
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.jar=Path(self.tmp.name)/'runtime.jar';self.identity=mechanical_identity(str(self.jar))
        self.entries={name.replace('.','/')+'.class':fake_class_bytes(name) for name in MECHANICAL_CLASSES}
        for asset in MECHANICAL_RESOURCES:
            self.entries[f'assets/{MOD_NAMESPACE}/textures/gui/gui11_v5c/04_mechanical_r1/{asset}.png']=(DEFAULT_SOURCE.parent/'04_mechanical_r1'/f'{asset}.png').read_bytes()
        self.write_jar()

    def write_jar(self):
        with zipfile.ZipFile(self.jar,'w') as archive:
            for name,data in self.entries.items():archive.writestr(name,data)
        self.identity['jar_sha256']=hashlib.sha256(self.jar.read_bytes()).hexdigest()

    def test_matching_receipt_and_fixture_jar(self):
        validate_mechanical_runtime_metadata(self.identity)
        validate_mechanical_packaged_runtime(self.identity,self.jar)

    def test_missing_or_duplicate_origins_fail_closed(self):
        for key in ('mechanical_class_origins','mechanical_texture_origins'):
            for mode in ('missing','empty','duplicate'):
                identity=copy.deepcopy(self.identity)
                if mode=='missing':del identity[key]
                elif mode=='empty':identity[key]=[]
                else:identity[key][-1]=identity[key][0]
                with self.subTest(key=key,mode=mode),self.assertRaises(SmokeFailure):validate_mechanical_runtime_metadata(identity)

    def test_wrong_texture_pack_hash_or_path_rejected(self):
        for key,value in [('source_pack','file/replacement.zip'),('sha256','0'*64),('resource','other:texture.png')]:
            identity=copy.deepcopy(self.identity);identity['mechanical_texture_origins'][0][key]=value
            with self.subTest(key=key),self.assertRaises(SmokeFailure):validate_mechanical_runtime_metadata(identity)

    def test_wrong_class_origin_rejected(self):
        for key,value in [('resource_uri','file:/wrong/FactoryPlacerMechanicalArtwork.class'),
                          ('code_source_uri','file:/source-output/'),('sha256',True),('class',MECHANICAL_CLASSES[1])]:
            identity=copy.deepcopy(self.identity);identity['mechanical_class_origins'][0][key]=value
            with self.subTest(key=key),self.assertRaises(SmokeFailure):validate_mechanical_runtime_metadata(identity)

    def test_forged_class_hash_rejected_against_actual_jar(self):
        self.identity['mechanical_class_origins'][0]['sha256']='0'*64
        with self.assertRaisesRegex(SmokeFailure,'loaded class bytes'):validate_mechanical_packaged_runtime(self.identity,self.jar)

    def test_tampered_atlas_rejected_even_when_jar_hash_updated(self):
        key=f'assets/{MOD_NAMESPACE}/textures/gui/gui11_v5c/04_mechanical_r1/manual.png'
        self.entries[key]=b'wrong atlas';self.write_jar()
        with self.assertRaisesRegex(SmokeFailure,'active texture bytes'):validate_mechanical_packaged_runtime(self.identity,self.jar)

    def test_missing_class_rejected_even_when_jar_hash_updated(self):
        del self.entries[MECHANICAL_CLASSES[0].replace('.','/')+'.class'];self.write_jar()
        with self.assertRaisesRegex(SmokeFailure,'loaded class bytes'):validate_mechanical_packaged_runtime(self.identity,self.jar)



class NativePlacerProofTest(unittest.TestCase):
    CACHE={}
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.game=Path(self.tmp.name)/'run';self.folder=self.game/'factory-placer-v2-reference-screenshots';self.folder.mkdir(parents=True)
        self.nonce='a'*32;self.sha='b'*40;self.logs=f'IEDCTR_FACTORY_PLACER_V2_REFERENCE PASSED nonce={self.nonce}'
        self.proof=dict(suite=SUITE,nonce=self.nonce,executed_source_sha=self.sha,status='passed_bounded_smoke',source_art_sha256=ACTIVE_ART_SHA,
            actual_integrated_world=True,native_visual_acceptance=False,selected_language='en_us',menu_slot_count=54,
            machine_saved_slot_count=27,machine_visible_slot_count=18,slot_routes=list(range(54)),cases=sorted(CASES),
            route_pickup_server_acks=54,route_return_server_acks=54,initial_item_total=46,final_item_total=46,
            hidden_slot_sentinels_before=copy.deepcopy(SENTINELS),hidden_slot_sentinels_after=copy.deepcopy(SENTINELS),
            placement=copy.deepcopy(PLACEMENT),control_routes=copy.deepcopy(CONTROL_ROUTES),manual_trigger_server_acks=3,
            packaged_runtime=mechanical_identity())
        self.set_captures(1280,720,1)

    def set_captures(self,width,height,scale):
        self.width,self.height,self.scale=width,height,scale
        key=width,height,scale
        if key in self.CACHE:
            metadata,files=self.CACHE[key];self.proof.update(copy.deepcopy(metadata))
            for name,data in files.items():(self.folder/name).write_bytes(data)
            return
        viewport,view_scale,(tx,ty,tw,th)=expected_geometry(width,height,scale)
        self.proof.update(viewport);self.proof['captures']=[];sx,sy=transform(width,height,scale)
        # Synthetic nearest-neighbor rendering of the verified retained artwork.
        # This is validator test data, not evidence of a native game run.
        sw,sh,art=load_source()
        background=bytearray(bytes((30,30,30,255))*width*height)
        factor=view_scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*scale
        x0,x1=math.ceil(sx(0)),math.floor(sx(CANVAS_SIZE))
        source_x=[min(sw-1,max(0,math.floor((x+.5-sx(0))/factor))) for x in range(x0,x1)]
        for y in range(math.ceil(sy(0)),math.floor(sy(CANVAS_SIZE))):
            yy=min(sh-1,max(0,math.floor((y+.5-sy(0))/factor)))
            background[(y*width+x0)*4:(y*width+x1)*4]=b''.join(art[(yy*sw+x)*4:(yy*sw+x+1)*4] for x in source_x)
        # Row samples represent the opaque framebuffer, with the near-opaque art
        # composited over the fixture's dark world background.
        for l,t,r,b in INDICATORS[:3]:
            x,y=math.floor(sx((l+r)/2)),math.floor(sy((t+b)/2))
            offset=(y*width+x)*4
            red,green,blue,alpha=background[offset:offset+4]
            background[offset:offset+4]=bytes((*((c*alpha+30*(255-alpha)+127)//255
                                                for c in (red,green,blue)),255))
        # Composite original button tiles over a known opaque fixture backdrop.
        # R1 preserves native alpha 253/254; a raw alpha tile is not a framebuffer.
        def draw_button(pixels,control,stage):
            asset,left,top,bw,bh=BUTTONS[control]
            aw,ah,atlas=load_mechanical(asset)
            for px,py,ux,uy in button_samples(width,height,scale,control):
                ux=max(0,min(bw-1,ux));uy=max(0,min(bh-1,uy))
                offset=(uy*aw+stage*bw+ux)*4
                red,green,blue,alpha=atlas[offset:offset+4]
                pixels[(py*width+px)*4:(py*width+px+1)*4]=bytes((*((c*alpha+30*(255-alpha)+127)//255
                                                                              for c in (red,green,blue)),255))
        for control in BUTTONS:draw_button(background,control,0)
        for name,(logic,selected) in CAPTURES.items():
            pixels=bytearray(background)
            def paint(rect,color):
                l,t,r,b=rect
                for y in range(math.floor(sy(t)),math.ceil(sy(b))):
                    for x in range(math.floor(sx(l)),math.ceil(sx(r))):pixels[(y*width+x)*4:(y*width+x+1)*4]=color
            x,y=SLOT_ORIGINS[selected]
            # Rasterize exact border coverage at pixel centers, not expanded edges.
            for rect in selection_rects(width,height,scale,selected):
                xs,ys=rasterized_edge(*rect)
                for py in ys:
                    for px in xs:
                        pixels[(py*width+px)*4:(py*width+px+1)*4]=ROW_ACTIVE
            paint(INDICATORS[selected//6],ROW_ACTIVE)
            data=png_rows(width,height,[pixels[y*width*4:(y+1)*width*4] for y in range(height)])
            cn=name[:-4]+'-controls.png';crop=png_rows(tw,th,[pixels[(y*width+tx)*4:(y*width+tx+tw)*4] for y in range(ty,ty+th)])
            (self.folder/name).write_bytes(data);(self.folder/cn).write_bytes(crop)
            self.proof['captures'].append(dict(name=name,sha256=hashlib.sha256(data).hexdigest(),**viewport,
                **expected_presentation_bounds(width,height,scale),width=width,height=height,view_scale=view_scale,
                menu_id=2 if name in ('reopened.png','reloaded.png') else 1,screen_class=SCREEN_CLASS,logic=logic,selected_slot=selected,signal=0,
                controls_name=cn,controls_x=tx,controls_y=ty,controls_width=tw,controls_height=th,controls_sha256=hashlib.sha256(crop).hexdigest(),
                frame_exterior_sha256=image_evidence(self.folder/name,self.folder/cn,width,height,scale)))
        self.proof['mechanical_captures']=[]
        for index,(name,(control,phase,logic)) in enumerate(MECHANICAL_CAPTURES.items()):
            pixels=bytearray(background)
            stages=[3 if key==control and phase=='held' else 0 for key in BUTTONS]
            for key,stage in zip(BUTTONS,stages):draw_button(pixels,key,stage)
            data=png_rows(width,height,[pixels[y*width*4:(y+1)*width*4] for y in range(height)])
            (self.folder/name).write_bytes(data)
            self.proof['mechanical_captures'].append(dict(name=name,sha256=hashlib.sha256(data).hexdigest(),**viewport,
                width=width,height=height,view_scale=view_scale,menu_id=1,screen_class=SCREEN_CLASS,
                control=control,phase=phase,button_stages=stages,logic=logic,selected_slot=0,signal=0,
                input_method='screen_events',release_outside=phase=='released',monotonic_ms=1000+index*200))
        world=png_rows(width,height,[bytes((10,10,10,255))*width]*height);(self.folder/'placement-world.png').write_bytes(world)
        self.proof['world_capture']=dict(name='placement-world.png',width=width,height=height,sha256=hashlib.sha256(world).hexdigest(),
            screen_class='none',target_block='minecraft:stone',target=[0,80,1],server_confirmed=True,**viewport)
        self.CACHE[key]=({k:copy.deepcopy(self.proof[k]) for k in (*viewport,'captures','mechanical_captures','world_capture')},{p.name:p.read_bytes() for p in self.folder.glob('*.png')})

    def validate(self,p=None,**kwargs):
        opts=dict(logs=self.logs,exit_code=0,timed_out=False,width=self.width,height=self.height,language=self.proof['selected_language'],gui_scale=self.scale);opts.update(kwargs)
        return validate_proof(self.proof if p is None else p,self.nonce,self.sha,self.game,**opts)

    def test_five_profiles(self):
        for w,h,s,lang in [(1280,720,1,'en_us'),(1280,260,1,'fr_fr'),(1920,1080,1,'en_us'),(1920,1080,2,'en_us'),(1920,1080,3,'en_us')]:
            with self.subTest(w=w,h=h,s=s):self.set_captures(w,h,s);self.proof['selected_language']=lang;self.validate()

    def test_identity_and_scope(self):
        for k,v in [('suite','wrong'),('nonce','stale'),('executed_source_sha','0'*40),('source_art_sha256','0'*64),('actual_integrated_world',1),('native_visual_acceptance',True),('selected_language','de_de'),('status','passed'),('menu_slot_count',True),('machine_visible_slot_count',27),('machine_saved_slot_count',18)]:
            p=copy.deepcopy(self.proof);p[k]=v
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_conservation_and_ack_fields(self):
        for k in ['route_pickup_server_acks','route_return_server_acks','initial_item_total','final_item_total','manual_trigger_server_acks']:
            for value in [0,True,46.0,None]:
                p=copy.deepcopy(self.proof);p[k]=value
                with self.subTest(key=k,value=value),self.assertRaises(SmokeFailure):self.validate(p)
        for k in ['hidden_slot_sentinels_before','hidden_slot_sentinels_after','placement','control_routes']:
            p=copy.deepcopy(self.proof);p[k]=[]
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)
        for k in PLACEMENT:
            p=copy.deepcopy(self.proof);p['placement'][k]=None
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_routes_cases_and_missing_capture(self):
        for k,v in [('slot_routes',list(range(53))),('slot_routes',[False]+list(range(1,54))),('slot_routes',list(range(53))+[52]),('cases',[]),('cases',sorted(CASES)+[sorted(CASES)[0]]),('captures',[])]:
            p=copy.deepcopy(self.proof);p[k]=v
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_capture_metadata(self):
        for k,v in [('name','../escape.png'),('logic',True),('signal',True),('signal',1),('selected_slot',6),('menu_id',0),('view_scale',float('nan')),('screen_class','other'),('controls_name','other.png'),('controls_x',0),('frame_exterior_sha256','0'*64)]:
            p=copy.deepcopy(self.proof);p['captures'][0][k]=v
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_all_viewport_fields_fail_closed(self):
        viewport,_,_=expected_geometry(self.width,self.height,self.scale)
        for target in ['root','capture','world']:
            for k in viewport:
                p=copy.deepcopy(self.proof);d=p if target=='root' else p['captures'][0] if target=='capture' else p['world_capture'];d[k]=True
                with self.subTest(target=target,key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_public_presentation_bounds(self):
        for k in expected_presentation_bounds(self.width,self.height,self.scale):
            p=copy.deepcopy(self.proof);p['captures'][0][k]+=1
            with self.subTest(key=k),self.assertRaises(SmokeFailure):self.validate(p)

    def test_same_menu_reopen_rejected(self):
        p=copy.deepcopy(self.proof);p['captures'][-2]['menu_id']=1
        with self.assertRaises(SmokeFailure):self.validate(p)

    def test_png_crc_and_hash(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0];path=self.folder/c['name'];data=bytearray(path.read_bytes());data[-1]^=1;path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaises(SmokeFailure):self.validate(p)

    def test_crop_detached_from_full_image(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0];w,h=c['controls_width'],c['controls_height'];data=png_rows(w,h,[bytes((99,0,0,255))*w]*h)
        (self.folder/c['controls_name']).write_bytes(data);c['controls_sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaisesRegex(SmokeFailure,'not the native screenshot'):self.validate(p)

    def test_old_flat_indicator_rejected_with_matching_hashes(self):
        p=copy.deepcopy(self.proof);c=p['captures'][3]
        path=self.folder/c['name'];w,h,raw=decode_png(path);pixels=bytearray(raw)
        # The old green rectangle must fail even when all file hashes are fresh.
        sx,sy=transform(w,h,self.scale)
        for y in range(math.floor(sy(120)),math.ceil(sy(141))):
            for x in range(math.floor(sx(232)),math.ceil(sx(238))):
                pixels[(y*w+x)*4:(y*w+x+1)*4]=ACTIVE
        data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)])
        path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
        tx,ty,tw,th=c['controls_x'],c['controls_y'],c['controls_width'],c['controls_height']
        crop=png_rows(tw,th,[pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th)])
        (self.folder/c['controls_name']).write_bytes(crop);c['controls_sha256']=hashlib.sha256(crop).hexdigest()
        c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaisesRegex(SmokeFailure,'Mechanical button pixels'):self.validate(p)

    def test_removed_mechanical_provenance_cannot_pass_native_proof(self):
        for key in ('mechanical_class_origins','mechanical_texture_origins'):
            p=copy.deepcopy(self.proof);del p['packaged_runtime'][key]
            with self.subTest(key=key),self.assertRaisesRegex(SmokeFailure,'origin matrix incomplete'):self.validate(p)

    def test_mechanical_capture_contract(self):
        for key,value in [('mechanical_captures',[]),('mechanical_captures',self.proof['mechanical_captures'][:-1])]:
            p=copy.deepcopy(self.proof);p[key]=value
            with self.subTest(value=len(value)),self.assertRaisesRegex(SmokeFailure,'mechanical capture matrix'):self.validate(p)
        for key,value in [('phase','rest'),('button_stages',[3,3,3]),('monotonic_ms',True),('control','MANUAL_TRIGGER'),
                          ('input_method','forced_frame'),('release_outside',True),('logic',0),('menu_id',True)]:
            p=copy.deepcopy(self.proof);p['mechanical_captures'][1][key]=value
            with self.subTest(key=key),self.assertRaises(SmokeFailure):self.validate(p)

    def test_rest_image_cannot_substitute_for_pressed_image(self):
        p=copy.deepcopy(self.proof);rest,held=p['mechanical_captures'][:2]
        data=(self.folder/rest['name']).read_bytes();(self.folder/held['name']).write_bytes(data)
        held['sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaisesRegex(SmokeFailure,'Mechanical button pixels'):self.validate(p)

    def test_neighbor_button_press_cannot_satisfy_selected_control(self):
        p=copy.deepcopy(self.proof);selected=p['mechanical_captures'][1];neighbor=p['mechanical_captures'][4]
        data=(self.folder/neighbor['name']).read_bytes();(self.folder/selected['name']).write_bytes(data)
        selected['sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaisesRegex(SmokeFailure,'Mechanical button pixels'):self.validate(p)

    def test_pressed_image_cannot_substitute_for_restored_image(self):
        p=copy.deepcopy(self.proof);held,released=p['mechanical_captures'][1:3]
        data=(self.folder/held['name']).read_bytes();(self.folder/released['name']).write_bytes(data)
        released['sha256']=hashlib.sha256(data).hexdigest()
        with self.assertRaisesRegex(SmokeFailure,'Mechanical button pixels'):self.validate(p)

    def test_mechanical_timing_must_be_observed(self):
        p=copy.deepcopy(self.proof);p['mechanical_captures'][1]['monotonic_ms']=1000
        with self.assertRaisesRegex(SmokeFailure,'held and settled release intervals'):self.validate(p)

    def test_exterior_mutation_with_recomputed_hash(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0];path=self.folder/c['name'];w,h,px=decode_png(path);pixels=bytearray(px)
        sw,sh,src=load_source()
        x,y=next((x,y) for x,y,tx,ty in source_samples(w,h,self.scale)
                 if all(src[(iy*sw+ix)*4+3]==255 for iy in range(ty-1,ty+2) for ix in range(tx-1,tx+2)))
        i=(y*w+x)*4;pixels[i:i+4]=bytes((255,0,255,255))
        data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)]);path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest();c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaises(SmokeFailure):self.validate(p)

    def test_missing_and_symlink_image(self):
        path=self.folder/'normal.png';target=self.folder/'actual.png';path.rename(target);path.symlink_to(target)
        with self.assertRaises(SmokeFailure):self.validate()
        path.unlink()
        with self.assertRaises(SmokeFailure):self.validate()

    def test_invalid_requested_viewports(self):
        for w,h,s in [(319,240,1),(1280,260,2),(1920,1080,True),(1920,1080,4),(1280.0,720,1)]:
            with self.assertRaises(SmokeFailure):expected_geometry(w,h,s)

    def test_unclean_finish_and_fixture_diagnostic(self):
        for kwargs in [dict(exit_code=1),dict(timed_out=True),dict(logs='no marker'),dict(logs='FATAL java.lang.IllegalStateException')]:
            with self.assertRaises(SmokeFailure):self.validate(**kwargs)
        p=copy.deepcopy(self.proof);p.update(status='failed',error='Specific failure\n details')
        with self.assertRaisesRegex(SmokeFailure,'reported failure: Specific failure details'):self.validate(p)
        p['status']='passed_bounded_smoke'
        with self.assertRaises(SmokeFailure):self.validate(p)

    def test_crash_report(self):
        d=self.game/'crash-reports';d.mkdir();(d/'crash.txt').write_text('crash')
        with self.assertRaises(SmokeFailure):self.validate()

    def test_world_capture_required(self):
        for key in ['world_capture']:
            p=copy.deepcopy(self.proof);del p[key]
            with self.assertRaises(SmokeFailure):self.validate(p)

    def test_non_object_and_passing_error(self):
        for value in ([],False,'passed'):
            with self.assertRaises(SmokeFailure):self.validate(value)
        p=copy.deepcopy(self.proof);p['error']=None
        with self.assertRaises(SmokeFailure):self.validate(p)

    def test_complete_but_forged_control_route(self):
        for key,value in [('server_confirmed',1),('logic',3),('selected_slot',1),('control','MANUAL_TRIGGER')]:
            p=copy.deepcopy(self.proof);p['control_routes'][0][key]=value
            with self.subTest(key=key),self.assertRaises(SmokeFailure):self.validate(p)

    def test_world_metadata_cannot_substitute_for_png(self):
        (self.folder/'placement-world.png').unlink()
        with self.assertRaises(SmokeFailure):self.validate()

    def test_invalid_png_structure(self):
        path=self.folder/'bad.png'
        for data in (b'not png',b'\x89PNG\r\n\x1a\n',png_rows(1,1,[bytes((0,0,0,255))])+b'extra'):
            path.write_bytes(data)
            with self.assertRaises(SmokeFailure):decode_png(path)

    def test_consistently_wrong_artwork_rejected_with_recomputed_evidence(self):
        p=copy.deepcopy(self.proof)
        for c in p['captures']:
            path=self.folder/c['name'];w,h,pixels=decode_png(path);pixels=bytearray(pixels)
            for x,y,_,_ in source_samples(w,h,self.scale):pixels[(y*w+x)*4:(y*w+x+1)*4]=bytes((30,30,30,255))
            data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)]);path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
            tx,ty,tw,th=c['controls_x'],c['controls_y'],c['controls_width'],c['controls_height']
            crop=png_rows(tw,th,[pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th)])
            (self.folder/c['controls_name']).write_bytes(crop);c['controls_sha256']=hashlib.sha256(crop).hexdigest()
            c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaisesRegex(SmokeFailure,'differs from retained source'):self.validate(p)

    def test_authorized_transparent_exterior_uses_world_pixels(self):
        # This source sample lies in the manifest-approved transparent exterior.
        # It may show the world behind the panel; opaque retained artwork must
        # still match exact native pixels. Change only one capture to model a
        # placed world block behind the transparent panel area.
        x,y=442,143
        c=self.proof['captures'][6]
        w,h=c['width'],c['height'];path=self.folder/c['name']
        _,_,pixels=decode_png(path);pixels=bytearray(pixels)
        pixels[(y*w+x)*4:(y*w+x+1)*4]=bytes((24,31,38,255))
        data=png_rows(w,h,[pixels[row*w*4:(row+1)*w*4] for row in range(h)])
        path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
        tx,ty,tw,th=c['controls_x'],c['controls_y'],c['controls_width'],c['controls_height']
        crop=png_rows(tw,th,[pixels[(row*w+tx)*4:(row*w+tx+tw)*4] for row in range(ty,ty+th)])
        (self.folder/c['controls_name']).write_bytes(crop);c['controls_sha256']=hashlib.sha256(crop).hexdigest()
        c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        self.validate()

    def test_source_hash_verified_even_after_cache_populated(self):
        source=self.game/'wrong-source.png';source.write_bytes(b'wrong source')
        with self.assertRaisesRegex(SmokeFailure,'artwork hash differs'):self.validate(source_path=source)

    def test_forged_signal_lamp_pixels_rejected(self):
        p=copy.deepcopy(self.proof);c=p['captures'][0];path=self.folder/c['name'];w,h,pixels=decode_png(path);pixels=bytearray(pixels)
        sx,sy=transform(w,h,self.scale);l,t,r,b=INDICATORS[3];x,y=math.floor(sx((l+r)/2)),math.floor(sy((t+b)/2))
        pixels[(y*w+x)*4:(y*w+x+1)*4]=bytes((255,193,122,255))
        data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)]);path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
        tx,ty,tw,th=c['controls_x'],c['controls_y'],c['controls_width'],c['controls_height']
        crop=png_rows(tw,th,[pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th)])
        (self.folder/c['controls_name']).write_bytes(crop);c['controls_sha256']=hashlib.sha256(crop).hexdigest()
        c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaisesRegex(SmokeFailure,'Mechanical button pixels'):self.validate(p)

    def test_source_row_alpha_is_composited_in_opaque_native_capture(self):
        from factory_placer_v2_reference_native import opaque_composite_matches
        source=bytes((98,93,93,253))
        self.assertTrue(opaque_composite_matches(bytes((98,93,93,255)),source))
        self.assertFalse(opaque_composite_matches(bytes((104,93,93,255)),source))
        self.assertFalse(opaque_composite_matches(source,source))
        self.assertFalse(opaque_composite_matches(bytes((98,93,93,255)),bytes((98,93,93,128))))

    def test_stable_gray_unselected_rows_rejected(self):
        p=copy.deepcopy(self.proof)
        for c in p['captures']:
            path=self.folder/c['name'];w,h,pixels=decode_png(path);pixels=bytearray(pixels);sx,sy=transform(w,h,self.scale)
            for i,(l,t,r,b) in enumerate(INDICATORS[:3]):
                if i==c['selected_slot']//6:continue
                for y in range(math.floor(sy(t)),math.ceil(sy(b))):
                    for x in range(math.floor(sx(l)),math.ceil(sx(r))):pixels[(y*w+x)*4:(y*w+x+1)*4]=INACTIVE
            data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)]);path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
            tx,ty,tw,th=c['controls_x'],c['controls_y'],c['controls_width'],c['controls_height']
            crop=png_rows(tw,th,[pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th)])
            (self.folder/c['controls_name']).write_bytes(crop);c['controls_sha256']=hashlib.sha256(crop).hexdigest()
            c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaisesRegex(SmokeFailure,'Unselected row indicator differs from retained source'):self.validate(p)

    def test_odd_canvas_half_pixel_edges_flip_only_vertical_ownership(self):
        self.assertEqual(outline_samples(1280,720,1,0),[(531,264),(539,273),(531,281),(522,273)])
        self.assertEqual([list(axis) for axis in rasterized_edge(5,8,6,9)],[[5],[8]])

    def test_outline_samples_exist_for_all_captured_slots_in_five_profiles(self):
        for w,h,s in [(1280,720,1),(1280,260,1),(1920,1080,1),(1920,1080,2),(1920,1080,3)]:
            for slot in range(18):
                with self.subTest(w=w,h=h,s=s,slot=slot):self.assertEqual(len(outline_samples(w,h,s,slot)),4)

    def test_permanent_slot_zero_outline_rejected(self):
        p=copy.deepcopy(self.proof)
        # Replace every slot1 capture's outline samples with retained source,
        # retaining a slot0 outline. Crop/hash/ring metadata remain consistent.
        sw,sh,art=load_source();sx,sy=transform(self.width,self.height,self.scale)
        _,vs,_=expected_geometry(self.width,self.height,self.scale);factor=vs*f32(CANVAS_SIZE/SOURCE_EXTENT)*self.scale
        for c in p['captures']:
            if c['selected_slot']!=1:continue
            path=self.folder/c['name'];w,h,pixels=decode_png(path);pixels=bytearray(pixels)
            for x,y in outline_samples(w,h,self.scale,1):
                tx,ty=math.floor((x+.5-sx(0))/factor),math.floor((y+.5-sy(0))/factor)
                pixels[(y*w+x)*4:(y*w+x+1)*4]=art[(ty*sw+tx)*4:(ty*sw+tx+1)*4]
            for x,y in outline_samples(w,h,self.scale,0):pixels[(y*w+x)*4:(y*w+x+1)*4]=ROW_ACTIVE
            data=png_rows(w,h,[pixels[y*w*4:(y+1)*w*4] for y in range(h)]);path.write_bytes(data);c['sha256']=hashlib.sha256(data).hexdigest()
            c['frame_exterior_sha256']=image_evidence(path,self.folder/c['controls_name'],w,h,self.scale)
        with self.assertRaisesRegex(SmokeFailure,'Selected-slot outline pixels'):self.validate(p)

if __name__=='__main__':unittest.main()
