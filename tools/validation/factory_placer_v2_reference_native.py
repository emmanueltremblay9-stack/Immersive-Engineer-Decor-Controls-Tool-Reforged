#!/usr/bin/env python3
"""Bounded native Factory Placer V2 validation in a fresh nonce-owned integrated world."""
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
import zipfile
from client_mixin_smoke import FATAL_PATTERN, SmokeFailure, run_bounded


SUITE = 'native-factory-placer-v2-reference-v1'
ART_SHA = 'bc0f0426f308435585e66f39c6a34c08b38173a3f7927ac0fadafe9d161eb99d'
ACTIVE_ART_SHA = 'd7bce151b9baad808b69954ffa574b174534a3cefceff8aed76bb65060d8700c'
CANVAS_SIZE = 323
SOURCE_EXTENT = 1254
SCREEN_CLASS = 'com.oblixorprime.engineersdecorreforged.client.FactoryPlacerV2ReferenceScreen'
MOD_NAMESPACE = 'immersive_engineer_decor_controls_tool_reforged'
MECHANICAL_CLASSES = (
    'com.oblixorprime.engineersdecorreforged.client.FactoryPlacerMechanicalArtwork',
    'com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerButtonAnimation',
)
MECHANICAL_RESOURCES = {
    'base': ('2c9eeaaeb75c8e3390a14d88e14675e7d13cc4135763a20e4652c0a3e6d28f18', 1254, 1254),
    'manual': ('7d25c8a9b05b39828c9d709d82ce73ca636bc41dea57b36af7f20951ed5ec474', 436, 104),
    'redstone': ('01f290871ab1aec3ad32c1972a09372fac631babaf640693686d522abb05bb43', 444, 104),
    'cycle': ('5ab6c561a7f2826dca6fa1a3c10acf65bea31d406e53063453006d45d52afba9', 448, 104),
    'row_selection': ('6aeb775fb708d9698424c365a2308fccd16a285f4c80e98eb1389e6a2ee1390d', 352, 232),
}
# The three crops match the authored masks in source pixels, not the rounded hitboxes.
ROW_TILES = ((733, 198, 352, 79, 0), (734, 287, 352, 77, 79), (734, 373, 352, 76, 156))
def row_regions():
    scale = f32(CANVAS_SIZE/SOURCE_EXTENT)
    return [(x*scale, y*scale, (x+w)*scale, (y+h)*scale) for x,y,w,h,_ in ROW_TILES]
# Native source coordinates, not the rounded logical hitboxes.
BUTTONS = {
    'MANUAL_TRIGGER': ('manual', 713, 455, 109, 104),
    'INVERSION': ('redstone', 848, 455, 111, 104),
    'TRIGGER_MODE': ('cycle', 985, 455, 112, 104),
}
MECHANICAL_CAPTURES = {
    f'mechanical-{asset}-{phase}.png': (control, phase, logic if phase != 'rest' else 0)
    for control, asset, logic in [('INVERSION', 'redstone', 1), ('TRIGGER_MODE', 'cycle', 2), ('MANUAL_TRIGGER', 'manual', 0)]
    for phase in ('rest', 'held', 'released')
}
CAPTURES = {'normal.png':(0,0),'row-middle.png':(0,6),'row-bottom.png':(0,12),
            'inverted.png':(1,0),'continuous.png':(2,0),'placed.png':(0,1),
            'reopened.png':(0,1),'reloaded.png':(0,1)}


def require(condition, message):
    if not condition: raise SmokeFailure(message)


def validate_viewport(proof, expected):
    for key,value in expected.items():
        actual=proof.get(key)
        valid=type(actual) in (int,float) if key=='actual_gui_scale' else type(actual) is int
        require(valid and actual==value, f'Requested/actual viewport differs: {key}')


def png(path,width,height,expected_hash):
    require(path.is_file() and not path.is_symlink(), 'Missing native PNG or unsafe symlink')
    require(hashlib.sha256(path.read_bytes()).hexdigest()==expected_hash,'Native PNG hash differs')
    w,h,_=decode_png(path)
    require((w,h)==(width,height),'Native PNG dimensions differ')


def validate_proof(proof,nonce,source_sha,game,logs,exit_code,timed_out,width,height,language,gui_scale=1,source_path=None):
    source=load_source(source_path)
    for asset in MECHANICAL_RESOURCES:load_mechanical(asset,verify=True)
    require(type(proof) is dict,'Native proof must be a JSON object')
    error=proof.get('error')
    detail='; reported failure: '+' '.join(error.split())[:1000] if proof.get('status')=='failed' and isinstance(error,str) and error.strip() else ''
    require(not timed_out and type(exit_code) is int and exit_code==0 and not FATAL_PATTERN.search(logs),'Native client did not finish cleanly'+detail)
    require(not list(game.glob('crash-reports/*')) and not list(game.parent.rglob('hs_err_pid*.log')),'Native client wrote a crash report')
    viewport,scale,crop=expected_geometry(width,height,gui_scale)
    require(proof.get('status')=='passed_bounded_smoke','Native fixture did not pass'+detail)
    validate_viewport(proof,viewport)
    require(proof.get('suite')==SUITE and proof.get('nonce')==nonce
        and proof.get('executed_source_sha')==source_sha and re.fullmatch(r'[a-f0-9]{40}',source_sha)
        and proof.get('source_art_sha256')==ACTIVE_ART_SHA and proof.get('actual_integrated_world') is True
        and proof.get('native_visual_acceptance') is False and language in ('en_us','fr_fr','fr_ca')
        and proof.get('selected_language')==language,'Proof identity, locale or bounded scope differs')
    require('error' not in proof,'Passing native proof must not contain a fixture error')
    validate_mechanical_runtime_metadata(proof.get('packaged_runtime'))
    for key,value in {'menu_slot_count':54,'machine_saved_slot_count':27,'machine_visible_slot_count':18,
                      'route_pickup_server_acks':54,'route_return_server_acks':54}.items():
        require(type(proof.get(key)) is int and proof[key]==value,f'Slot contract differs: {key}')
    routes=proof.get('slot_routes')
    require(type(routes) is list and all(type(i) is int for i in routes) and routes==list(range(54)), 'All 54 real slot routes must pass exactly once in order')
    cases=proof.get('cases')
    require(type(cases) is list and all(type(i) is str for i in cases) and len(cases)==len(CASES) and set(cases)==CASES,'Missing or duplicate native cases')
    validate_server_evidence(proof)
    require(strict_equal(proof.get('control_routes'),CONTROL_ROUTES),'Control server acknowledgments differ')
    require(type(proof.get('manual_trigger_server_acks')) is int and proof['manual_trigger_server_acks']==3,'Manual trigger acknowledgment differs')
    captures=proof.get('captures')
    require(type(captures) is list and len(captures)==len(CAPTURES),'Incomplete native capture matrix')
    seen=set();rings=set();menus={};images={}
    folder=game/'factory-placer-v2-reference-screenshots'
    require(not folder.is_symlink(),'Unsafe screenshot directory symlink')
    tx,ty,tw,th=crop
    for c in captures:
        require(type(c) is dict,'Invalid capture object')
        name=c.get('name')
        require(type(name) is str and name in CAPTURES and name not in seen,'Duplicate, unexpected or unsafe capture name')
        seen.add(name);validate_viewport(c,viewport)
        for key,value in expected_presentation_bounds(width,height,gui_scale).items():
            require(type(c.get(key)) is int and c[key]==value,f'Public presentation bounds differ: {key}')
        for key,value in {'logic':CAPTURES[name][0],'selected_slot':CAPTURES[name][1], 'signal':0, 'width':width,'height':height}.items():
            require(type(c.get(key)) is int and c[key]==value,f'Native capture state differs: {key}')
        require(c.get('screen_class')==SCREEN_CLASS and type(c.get('menu_id')) is int and c['menu_id']>0
            and type(c.get('view_scale')) in (int,float) and math.isfinite(c['view_scale']) and abs(c['view_scale']-scale)<.00001,'Native capture identity/transform differs')
        menus[name]=c['menu_id'];cn=name[:-4]+'-controls.png'
        for key,value in {'controls_name':cn,'controls_x':tx,'controls_y':ty,'controls_width':tw,'controls_height':th}.items():
            require(type(c.get(key)) is type(value) and c[key]==value,'Controls crop geometry differs')
        png(folder/name,width,height,c.get('sha256'));png(folder/cn,tw,th,c.get('controls_sha256'))
        ring=image_evidence(folder/name,folder/cn,width,height,gui_scale)
        require(ring==c.get('frame_exterior_sha256'),'Full artwork digest does not match native pixels')
        rings.add(ring);images[name]=decode_png(folder/name)[2]
        validate_source_pixels(images[name],width,height,gui_scale,source)
    require(len({menus[n] for n in list(CAPTURES)[:6]})==1 and menus['reopened.png']!=menus['placed.png'],'Unexpected menu identity transitions')
    require(len(rings)==1,'Control states changed surrounding artwork pixels')
    require(menus['reloaded.png']==menus['reopened.png'] and menus['reopened.png']>menus['placed.png'],'Reopen/reload menu identity differs')
    validate_world_capture(proof,game,viewport,width,height)
    validate_control_pixels(images,width,height,gui_scale,source)
    validate_mechanical_captures(proof,folder,width,height,gui_scale,source)
    require(f'IEDCTR_FACTORY_PLACER_V2_REFERENCE PASSED nonce={nonce}' in logs,'Missing current-run completion marker')
    return proof

CASES = {'all_54_pickup_return_server_confirmed','hidden_9_saved_slots_preserved',
 'repeated_row_selection_server_confirmed','repeated_inversion_and_trigger_mode_server_confirmed',
 'repeated_manual_trigger_server_confirmed','one_block_placement_consumes_one_server_item',
 'close_reaches_server','reopen_preserves_inventory_and_state','resource_reload_preserves_inventory_and_state'}
SENTINELS=[{'slot':18+i,'item':'minecraft:gold_block','count':i+1} for i in range(9)]
PLACEMENT={'block':'minecraft:stone','before_count':2,'after_count':1,'server_confirmed':True,
           'target':[0,80,1],'item_total_before':47,'item_total_after':46,'world_drop_count':0}


def strict_equal(actual,expected):
    if type(actual) is not type(expected):return False
    if isinstance(expected,dict):return actual.keys()==expected.keys() and all(strict_equal(actual[k],v) for k,v in expected.items())
    if isinstance(expected,list):return len(actual)==len(expected) and all(strict_equal(a,b) for a,b in zip(actual,expected))
    return actual==expected


def validate_server_evidence(proof):
    for key,value in {'initial_item_total':46,'final_item_total':46,
         'hidden_slot_sentinels_before':SENTINELS,'hidden_slot_sentinels_after':SENTINELS,'placement':PLACEMENT}.items():
        require(strict_equal(proof.get(key),value),f'Authoritative server evidence differs: {key}')


def validate_world_capture(proof,game,viewport,width,height):
    c=proof.get('world_capture');require(type(c) is dict,'Missing world placement screenshot')
    validate_viewport(c,viewport)
    for key,value in {'name':'placement-world.png','width':width,'height':height,'screen_class':'none',
                      'target_block':'minecraft:stone','target':[0,80,1],'server_confirmed':True}.items():
        require(strict_equal(c.get(key),value),'World placement screenshot metadata differs')
    png(game/'factory-placer-v2-reference-screenshots'/'placement-world.png',width,height,c.get('sha256'))

def f32(value):return struct.unpack('>f',struct.pack('>f',value))[0]


def expected_geometry(width,height,gui_scale):
    require(type(width) is int and type(height) is int and type(gui_scale) is int
            and gui_scale in (1,2,3) and width//gui_scale>=320 and height//gui_scale>=240
            and width<=8192 and height<=8192,'Requested viewport cannot support the explicit GUI scale')
    gw,gh=math.ceil(width/gui_scale),math.ceil(height/gui_scale)
    viewport=dict(requested_gui_scale=gui_scale,actual_gui_scale=gui_scale,gui_width=gw,gui_height=gh,framebuffer_width=width,framebuffer_height=height)
    scale=f32(min(1,(gw-12)/CANVAS_SIZE,(gh-12)/CANVAS_SIZE))
    if scale*CANVAS_SIZE>gw-12 or scale*CANVAS_SIZE>gh-12:scale=struct.unpack('>f',struct.pack('>I',struct.unpack('>I',struct.pack('>f',scale))[0]-1))[0]
    ox,oy=f32((gw-CANVAS_SIZE*scale)/2),f32((gh-CANVAS_SIZE*scale)/2)
    x0,y0=math.ceil((ox+181*scale)*gui_scale),math.ceil((oy+49*scale)*gui_scale)
    x1,y1=math.floor((ox+284*scale)*gui_scale),math.floor((oy+145*scale)*gui_scale)
    return viewport,scale,(x0,y0,x1-x0,y1-y0)


def transform(width,height,gui_scale):
    v,s,_=expected_geometry(width,height,gui_scale)
    ox,oy=f32((v['gui_width']-CANVAS_SIZE*s)/2),f32((v['gui_height']-CANVAS_SIZE*s)/2)
    return lambda x:(ox+x*s)*gui_scale,lambda y:(oy+y*s)*gui_scale


def expected_presentation_bounds(width,height,gui_scale):
    sx,sy=transform(width,height,gui_scale)
    left,top=math.floor(sx(0)/gui_scale),math.floor(sy(0)/gui_scale)
    return dict(presentation_gui_left=left,presentation_gui_top=top,
                presentation_gui_width=math.ceil(sx(CANVAS_SIZE)/gui_scale)-left,presentation_gui_height=math.ceil(sy(CANVAS_SIZE)/gui_scale)-top)


SLOT_ORIGINS = (
    (45, 66), (67, 66), (90, 66), (112, 66), (134, 66), (157, 66), (45, 91), (67, 91), (90, 91),
    (112, 91), (134, 91), (157, 91), (45, 116), (67, 116), (90, 116), (112, 116), (134, 116), (157, 116),
    (53, 176), (79, 176), (103, 176), (129, 176), (153, 176), (178, 176), (203, 176), (228, 176), (254, 176),
    (53, 202), (79, 202), (103, 202), (129, 202), (153, 202), (178, 202), (203, 202), (229, 202), (254, 202),
    (53, 229), (79, 229), (103, 229), (129, 229), (153, 229), (178, 229), (203, 229), (229, 229), (254, 229),
    (54, 267), (79, 267), (104, 267), (129, 267), (153, 267), (178, 267), (203, 267), (227, 267), (252, 267),
)
INDICATORS = [(193, 55, 276, 57), (193, 78, 276, 80), (193, 100, 276, 102),
              (186, 120, 208, 141), (221, 120, 249, 141), (256, 120, 282, 141)]
INVERSION_X = (221, 232, 243)
TRIGGER_X = (256, 272)

def image_evidence(path,crop_path,width,height,gui_scale):
    """Hash unchanged opaque artwork outside controls and item footprints.

    The artwork has a transparent exterior. In an integrated test world, placing
    the machine changes the scene visible through those pixels; hashing the full
    canvas therefore treats an expected world change as a GUI regression.
    """
    w,h,pixels=decode_png(path);cw,ch,crop=decode_png(crop_path)
    _,_,(tx,ty,tw,th)=expected_geometry(width,height,gui_scale)
    require((w,h,cw,ch)==(width,height,tw,th),'Decoded PNG dimensions differ')
    actual=b''.join(pixels[(y*w+tx)*4:(y*w+tx+tw)*4] for y in range(ty,ty+th))
    require(actual==crop,'Controls crop is not the native screenshot region')
    sx,sy=transform(width,height,gui_scale)
    sw,sh,art=load_source()
    _,view_scale,_=expected_geometry(width,height,gui_scale)
    factor=view_scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*gui_scale
    rects=row_regions()+INDICATORS[3:]+[(x-1,y-1,x+17,y+17) for x,y in SLOT_ORIGINS]
    rects=[(math.floor(sx(l))-2,math.floor(sy(t))-2,math.ceil(sx(r))+2,math.ceil(sy(b))+2) for l,t,r,b in rects]
    digest=hashlib.sha256()
    left,right=math.ceil(sx(0)),math.floor(sx(CANVAS_SIZE))
    for y in range(math.ceil(sy(0)),math.floor(sy(CANVAS_SIZE))):
        source_y=min(sh-1,max(0,math.floor((y+.5-sy(0))/factor)))
        cursor=left
        for l,r in sorted((l,r) for l,t,r,b in rects if t<=y<=b):
            if l>cursor:
                for x in range(cursor,min(l,right)):
                    source_x=min(sw-1,max(0,math.floor((x+.5-sx(0))/factor)))
                    if art[(source_y*sw+source_x)*4+3] == 255:
                        digest.update(pixels[(y*w+x)*4:(y*w+x+1)*4])
            cursor=max(cursor,r+1)
            if cursor>=right:break
        if cursor<right:
            for x in range(cursor,right):
                source_x=min(sw-1,max(0,math.floor((x+.5-sx(0))/factor)))
                if art[(source_y*sw+source_x)*4+3] == 255:
                    digest.update(pixels[(y*w+x)*4:(y*w+x+1)*4])
    return digest.hexdigest()


def opaque_composite_matches(observed, source):
    """Bound an opaque framebuffer sample blended over the darkened world."""
    alpha=source[3]
    if observed[3]!=255 or alpha<253:
        return False
    for drawn,foreground in zip(observed[:3],source[:3],strict=True):
        minimum=(foreground*alpha+127)//255
        maximum=(foreground*alpha+255*(255-alpha)+127)//255
        if not minimum<=drawn<=maximum:
            return False
    return True


def validate_control_pixels(images,width,height,gui_scale,source):
    sx,sy=transform(width,height,gui_scale)
    for name,(logic,selected) in CAPTURES.items():
        edges=outline_samples(width,height,gui_scale,selected)
        require(bool(edges),'No reliable selected-slot outline raster samples')
        for x,y in edges:
            require(images[name][(y*width+x)*4:(y*width+x+1)*4]==ROW_ACTIVE,'Selected-slot outline pixels differ from observed cursor')
        sw,sh,art=source
        _,view_scale,_=expected_geometry(width,height,gui_scale)
        factor=view_scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*gui_scale
        for slot in range(18):
            if slot==selected:continue
            for x,y in outline_samples(width,height,gui_scale,slot):
                tx,ty=math.floor((x+.5-sx(0))/factor),math.floor((y+.5-sy(0))/factor)
                actual=images[name][(y*width+x)*4:(y*width+x+1)*4]
                require(any(actual==art[(yy*sw+xx)*4:(yy*sw+xx+1)*4]
                            for yy in range(max(0,ty-1),min(sh,ty+2))
                            for xx in range(max(0,tx-1),min(sw,tx+2))),
                        'Unselected-slot outline differs from retained source')
        validate_button_pixels(images[name],width,height,gui_scale,(0,0,0))
        validate_row_pixels(images[name],width,height,gui_scale,selected//6)


def row_samples(width, height, gui_scale, row):
    """Sample the full row interior, independently of its action hitbox."""
    sx,sy=transform(width,height,gui_scale)
    _,scale,_=expected_geometry(width,height,gui_scale)
    factor=scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*gui_scale
    l,t,r,b=row_regions()[row]
    for y in range(math.ceil(sy(t))+1,math.floor(sy(b))-1,2):
        for x in range(math.ceil(sx(l))+1,math.floor(sx(r))-1,2):
            yield x,y,math.floor((x+.5-sx(0))/factor),math.floor((y+.5-sy(0))/factor)


def row_source_sample(row, recessed, x, y):
    left,top,_,_,atlas_y=ROW_TILES[row]
    if recessed:
        w,_,art=load_mechanical('row_selection')
        x,y=x-left,y-top+atlas_y
    else:
        w,_,art=load_mechanical('base')
    return art[(y*w+x)*4:(y*w+x+1)*4]


def validate_row_pixels(pixels,width,height,gui_scale,selected_row):
    for row,(left,top,w,h,_) in enumerate(ROW_TILES):
        active=row==selected_row
        count=distinctive=0
        for x,y,tx,ty in row_samples(width,height,gui_scale,row):
            neighbors=[(xx,yy) for yy in range(max(top,ty-1),min(top+h,ty+2))
                       for xx in range(max(left,tx-1),min(left+w,tx+2))]
            expected=[row_source_sample(row,active,xx,yy) for xx,yy in neighbors]
            # Keep the existing near-opaque compositor bound. A few original row
            # texels have alpha 252 and are verified by the pinned texture receipt.
            if not expected or any(texel[3]<253 for texel in expected):
                continue
            actual=pixels[(y*width+x)*4:(y*width+x+1)*4]
            require(any(opaque_composite_matches(actual,texel) for texel in expected),
                    f'Row face pixels differ from confirmed state: row {row} at ({x},{y})')
            count+=1
            if active and not any(opaque_composite_matches(actual,row_source_sample(row,False,xx,yy))
                                  for xx,yy in neighbors):
                distinctive+=1
        require(count>=100,'Insufficient row face pixel samples')
        if active:
            require(distinctive>=25,'Confirmed row lacks observable recessed artwork')


def validate_mechanical_runtime_metadata(identity):
    """Require the complete R1 receipt without claiming to execute its classes."""
    # Reuse the existing URI normalization rather than substring-matching paths.
    from factory_placer_delivery_evidence import uri_identity
    require(type(identity) is dict, 'Missing mechanical packaged runtime identity')
    root=identity.get('mod_root_uri');root_id=uri_identity(root)
    jar_path=identity.get('jar_path')
    require(type(jar_path) is str and Path(jar_path).is_absolute(), 'Missing mechanical JAR path')
    jar_uri=uri_identity(Path(jar_path).as_uri())
    origins=identity.get('mechanical_class_origins')
    require(type(origins) is list and len(origins)==len(MECHANICAL_CLASSES), 'Mechanical class origin matrix incomplete')
    for name,origin in zip(MECHANICAL_CLASSES,origins,strict=True):
        require(type(origin) is dict and origin.get('class')==name, 'Mechanical class identity differs')
        digest=origin.get('sha256');entry=name.replace('.','/')+'.class'
        require(type(digest) is str and re.fullmatch(r'[a-f0-9]{64}',digest), 'Mechanical class digest missing')
        require(uri_identity(origin.get('resource_uri'))==uri_identity(root.rstrip('/')+'/'+entry)
                and uri_identity(origin.get('code_source_uri')) in (root_id,jar_uri),
                'Mechanical class origin is outside the packaged mod root')
    textures=identity.get('mechanical_texture_origins')
    require(type(textures) is list and len(textures)==len(MECHANICAL_RESOURCES), 'Mechanical texture origin matrix incomplete')
    for (asset,(digest,_,_)),origin in zip(MECHANICAL_RESOURCES.items(),textures,strict=True):
        expected=dict(resource=f'{MOD_NAMESPACE}:textures/gui/gui11_v5c/04_mechanical_r1/{asset}.png',
                      sha256=digest,source_pack='mod/'+MOD_NAMESPACE)
        require(type(origin) is dict and all(strict_equal(origin.get(key),value) for key,value in expected.items()),
                'Mechanical texture digest, identity or source pack differs')


def validate_mechanical_packaged_runtime(identity,jar):
    """Additional R1 checks after the shared exact-JAR gate, for full AND default."""
    validate_mechanical_runtime_metadata(identity)
    jar=Path(jar)
    require(jar.is_file() and not jar.is_symlink() and jar.suffix=='.jar', 'Missing mechanical normal JAR')
    require(str(jar.resolve())==identity['jar_path']
            and hashlib.sha256(jar.read_bytes()).hexdigest()==identity.get('jar_sha256'),
            'Mechanical runtime JAR identity differs')
    with zipfile.ZipFile(jar) as archive:
        names=archive.namelist()
        require(len(names)==len(set(names)), 'Duplicate mechanical JAR entries')
        for origin in identity['mechanical_class_origins']:
            entry=origin['class'].replace('.','/')+'.class'
            require(entry in names and hashlib.sha256(archive.read(entry)).hexdigest()==origin['sha256'],
                    'Mechanical loaded class bytes differ from normal JAR')
        for origin in identity['mechanical_texture_origins']:
            namespace,path=origin['resource'].split(':',1);entry=f'assets/{namespace}/{path}'
            require(entry in names and hashlib.sha256(archive.read(entry)).hexdigest()==origin['sha256'],
                    'Mechanical active texture bytes differ from normal JAR')


_MECHANICAL_CACHE = {}


def load_mechanical(asset,verify=False):
    """Pin the original R1 bytes; no generated image can substitute for them."""
    require(asset in MECHANICAL_RESOURCES, 'Unexpected mechanical asset')
    if verify or asset not in _MECHANICAL_CACHE:
        path=DEFAULT_SOURCE.parent/'04_mechanical_r1'/f'{asset}.png'
        require(path.is_file() and not path.is_symlink(), 'Missing mechanical R1 resource')
        digest,w,h=MECHANICAL_RESOURCES[asset]
        require(hashlib.sha256(path.read_bytes()).hexdigest()==digest, 'Mechanical R1 resource hash differs')
        if asset not in _MECHANICAL_CACHE:
            image=decode_png(path)
            require(image[:2]==(w,h), 'Mechanical R1 resource dimensions differ')
            _MECHANICAL_CACHE[asset]=image
    return _MECHANICAL_CACHE[asset]


def button_samples(width,height,gui_scale,control):
    sx,sy=transform(width,height,gui_scale)
    _,scale,_=expected_geometry(width,height,gui_scale)
    factor=scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*gui_scale
    _,left,top,w,h=BUTTONS[control]
    # Compare every covered framebuffer pixel, including the static rim.
    xs,ys=rasterized_edge(sx(left*f32(CANVAS_SIZE/SOURCE_EXTENT)),sy(top*f32(CANVAS_SIZE/SOURCE_EXTENT)),
                         sx((left+w)*f32(CANVAS_SIZE/SOURCE_EXTENT)),sy((top+h)*f32(CANVAS_SIZE/SOURCE_EXTENT)))
    for y in ys:
        for x in xs:
            yield x,y,math.floor((x+.5-sx(0))/factor)-left,math.floor((y+.5-sy(0))/factor)-top


def button_candidates(control,stage,tx,ty):
    asset,_,_,w,h=BUTTONS[control]
    aw,_,atlas=load_mechanical(asset)
    return [atlas[(yy*aw+stage*w+xx)*4:(yy*aw+stage*w+xx+1)*4]
            for yy in range(max(0,ty-1),min(h,ty+2))
            for xx in range(max(0,tx-1),min(w,tx+2))]


def validate_button_pixels(pixels,width,height,gui_scale,stages):
    distinctive=[0,0,0]
    for index,control in enumerate(BUTTONS):
        stage=stages[index];count=0
        for x,y,tx,ty in button_samples(width,height,gui_scale,control):
            actual=pixels[(y*width+x)*4:(y*width+x+1)*4]
            candidates=button_candidates(control,stage,tx,ty)
            require(any(opaque_composite_matches(actual,px) for px in candidates),
                    f'Mechanical button pixels differ from R1: {control} S{stage} at ({x},{y})')
            if stage and not any(opaque_composite_matches(actual,px) for px in button_candidates(control,0,tx,ty)):
                distinctive[index]+=1
            count+=1
        require(count>=100, 'Insufficient mechanical button pixel samples')
    return distinctive


def validate_mechanical_captures(proof,folder,width,height,gui_scale,source):
    captures=proof.get('mechanical_captures')
    require(type(captures) is list and len(captures)==len(MECHANICAL_CAPTURES), 'Incomplete mechanical capture matrix')
    viewport,scale,_=expected_geometry(width,height,gui_scale)
    seen=set();times={};menus=set()
    for c in captures:
        require(type(c) is dict, 'Invalid mechanical capture')
        name=c.get('name')
        require(type(name) is str and name in MECHANICAL_CAPTURES and name not in seen, 'Unexpected or duplicate mechanical capture')
        seen.add(name);control,phase,logic=MECHANICAL_CAPTURES[name]
        stages=[3 if key==control and phase=='held' else 0 for key in BUTTONS]
        for key,value in {'control':control,'phase':phase,'button_stages':stages,'logic':logic,
                          'signal':0,'selected_slot':0,'width':width,'height':height,'screen_class':SCREEN_CLASS,
                          'input_method':'screen_events','release_outside':phase=='released'}.items():
            require(strict_equal(c.get(key),value), f'Mechanical capture contract differs: {key}')
        require(type(c.get('menu_id')) is int and c['menu_id']>0, 'Mechanical capture menu identity differs')
        menus.add(c['menu_id']);validate_viewport(c,viewport)
        require(type(c.get('view_scale')) in (int,float) and math.isfinite(c['view_scale'])
                and abs(c['view_scale']-scale)<.00001, 'Mechanical capture scale differs')
        stamp=c.get('monotonic_ms')
        require(type(stamp) is int and stamp>=0, 'Missing mechanical monotonic capture time')
        times[(control,phase)]=stamp
        png(folder/name,width,height,c.get('sha256'))
        pixels=decode_png(folder/name)[2]
        validate_source_pixels(pixels,width,height,gui_scale,source)
        validate_row_pixels(pixels,width,height,gui_scale,c['selected_slot']//6)
        changed=validate_button_pixels(pixels,width,height,gui_scale,stages)
        if phase=='held':
            index=list(BUTTONS).index(control)
            require(changed[index]>=3, 'Held button lacks observable mechanical recession')
    require(len(menus)==1, 'Mechanical captures crossed menus')
    for control in BUTTONS:
        require(times[(control,'held')]-times[(control,'rest')]>=75
                and times[(control,'released')]-times[(control,'held')]>=100,
                'Mechanical captures do not show held and settled release intervals')


def selection_rects(width,height,gui_scale,slot):
    """Independent framebuffer contract for the production selection overlay.

    Keep the legacy outline at >=1 physical pixel thickness. Below that,
    quantize a one-pixel ring outside the complete transformed item footprint.
    """
    sx,sy=transform(width,height,gui_scale)
    _,view_scale,_=expected_geometry(width,height,gui_scale)
    x,y=SLOT_ORIGINS[slot]
    if view_scale*gui_scale<1:
        l,t,r,b=math.floor(sx(x)),math.floor(sy(y)),math.ceil(sx(x+16)),math.ceil(sy(y+16))
        return ((l-1,t-1,r+1,t),(r,t,r+1,b),(l-1,b,r+1,b+1),(l-1,t,l,b))
    return tuple((sx(l),sy(t),sx(r),sy(b)) for l,t,r,b in
                 ((x-1,y-1,x+17,y),(x+16,y,x+17,y+16),(x-1,y+16,x+17,y+17),(x-1,y,x,y+16)))


def rasterized_edge(left,top,right,bottom):
    # OpenGL edge ownership is lower-left. PNG coordinates invert only Y,
    # so a pixel center exactly on a horizontal edge belongs to the lower row.
    return (range(math.ceil(left-.5),math.ceil(right-.5)),
            range(math.floor(top+.5),math.floor(bottom+.5)))


def outline_samples(width,height,gui_scale,slot):
    """One center sample from each of the four native edge strips."""
    samples=[]
    for rect in selection_rects(width,height,gui_scale,slot):
        xs,ys=rasterized_edge(*rect)
        if xs and ys:samples.append((xs[len(xs)//2],ys[len(ys)//2]))
    return samples


ROW_ACTIVE=bytes((217,172,85,255))
ACTIVE=bytes((142,214,170,255))
INACTIVE=bytes((65,70,75,255))

CONTROL_ROUTES=[{'control':name,'logic':logic,'selected_slot':slot,'server_confirmed':True}
 for name,logic,slot in ([('ROW_MIDDLE',0,6),('ROW_BOTTOM',0,12),('ROW_TOP',0,0)]*2
 +[('INVERSION',1,0),('INVERSION',4,0),('INVERSION',0,0)]*2+[('TRIGGER_MODE',2,0),('TRIGGER_MODE',0,0)]*2)]


DEFAULT_SOURCE = Path(__file__).resolve().parents[2]/'src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/textures/gui/gui11_v5c/04.png'


_SOURCE_CACHE=None


def load_source(source_path=None):
    global _SOURCE_CACHE
    path=DEFAULT_SOURCE if source_path is None else Path(source_path)
    require(path.is_file() and not path.is_symlink(),'Missing retained source artwork')
    require(hashlib.sha256(path.read_bytes()).hexdigest()==ACTIVE_ART_SHA,'Active source artwork hash differs')
    source=_SOURCE_CACHE if _SOURCE_CACHE is not None else decode_png(path)
    require(source[:2]==(SOURCE_EXTENT,SOURCE_EXTENT),'Retained source artwork dimensions differ')
    _SOURCE_CACHE=source
    return source


def source_samples(width,height,gui_scale):
    """Broad two-framebuffer-pixel grid, excluding only drawn overlays/items.

    Pixel centers map through the inverse uniform source transform. A one-texel
    neighborhood accounts for single-precision GPU matrix/interpolation rounding
    at texel boundaries. No mismatch quota or RGB tolerance is permitted.
    """
    sx,sy=transform(width,height,gui_scale)
    _,scale,_=expected_geometry(width,height,gui_scale)
    factor=scale*f32(CANVAS_SIZE/SOURCE_EXTENT)*gui_scale
    rects=row_regions()+INDICATORS[3:]+[(x-1,y-1,x+17,y+17) for x,y in SLOT_ORIGINS]
    rects=[(math.floor(sx(l))-2,math.floor(sy(t))-2,math.ceil(sx(r))+2,math.ceil(sy(b))+2) for l,t,r,b in rects]
    for y in range(math.ceil(sy(0))+2,math.floor(sy(CANVAS_SIZE))-2,2):
        for x in range(math.ceil(sx(0))+2,math.floor(sx(CANVAS_SIZE))-2,2):
            if not any(l<=x<=r and t<=y<=b for l,t,r,b in rects):
                yield x,y,math.floor((x+.5-sx(0))/factor),math.floor((y+.5-sy(0))/factor)


def validate_source_pixels(pixels,width,height,gui_scale,source):
    sw,sh,art=source
    count=0
    for x,y,tx,ty in source_samples(width,height,gui_scale):
        actual=pixels[(y*width+x)*4:(y*width+x+1)*4]
        candidates=[art[(yy*sw+xx)*4:(yy*sw+xx+1)*4]
                    for yy in range(max(0,ty-1),min(sh,ty+2))
                    for xx in range(max(0,tx-1),min(sw,tx+2))]
        # Only the approved alpha pass changes these exterior pixels. They
        # composite over the live world, so compare source RGB only for opaque
        # texels with fully opaque neighborhoods; the exact texture hash above
        # still pins the alpha mask.
        if any(candidate[3] != 255 for candidate in candidates):
            continue
        require(actual in candidates,
                f'Native exterior pixel differs from retained source at ({x},{y})')
        count+=1
    require(count>=100,'Insufficient retained-source pixel samples')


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



def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--language", choices=("en_us", "fr_fr", "fr_ca"), default="en_us")
    parser.add_argument("--presentation", choices=("v2", "default"), default="v2")
    parser.add_argument("--runtime-jar", type=Path,
                        help="Optional shared normal JAR; Gradle requires equality with the exact-source build")
    parser.add_argument("--width", type=int, default=1280)
    parser.add_argument("--height", type=int, default=720)
    parser.add_argument("--gui-scale", type=int, choices=(1, 2, 3), default=1)
    parser.add_argument("--prepare-timeout", type=int, default=600)
    parser.add_argument("--timeout", type=int, default=600)
    args = parser.parse_args()
    if sys.platform != "linux" or min(args.prepare_timeout, args.timeout) <= 0:
        parser.error("Requires Linux and positive bounded timeouts")
    try:
        expected_geometry(args.width, args.height, args.gui_scale)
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
    art = project / "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/textures/gui/factory_placer_v2_reference/background.png"
    if hashlib.sha256(art.read_bytes()).hexdigest() != ART_SHA:
        parser.error("Retained Factory Placer V2 art changed")
    load_source(art.parent.parent / "gui11_v5c/04.png")
    missing = [name for name in ("java", "Xvfb", "xvfb-run", "xauth") if not shutil.which(name)]
    if missing:
        parser.error("Missing native prerequisites: " + ", ".join(missing))
    (project / "build").mkdir(exist_ok=True)
    evidence = Path(tempfile.mkdtemp(prefix="factory-placer-v2-reference-native-", dir=project / "build"))
    game = evidence / "run"
    game.mkdir()
    nonce = secrets.token_hex(16)
    (game / ".iedctr-client-gameplay-nonce").write_text(nonce, encoding="utf-8")
    (game / "options.txt").write_text(
        "onboardAccessibility:false\ntutorialStep:none\nrenderDistance:2\nsimulationDistance:2\n"
        f"maxFps:60\npauseOnLostFocus:false\nsoundCategory_master:0.0\nguiScale:{args.gui_scale}\n"
        f"lang:{args.language}\n", encoding="utf-8")
    run_name = 'factoryPlacerPackagedClient' if args.presentation == 'v2' else 'factoryPlacerPackagedDefaultClient'
    task_suffix = run_name[0].upper() + run_name[1:]
    init = evidence / "factory_placer.init.gradle"
    init.write_text("""gradle.projectsEvaluated {
    rootProject.extensions.getByName('neoForge').runs.named(System.getenv('IEDCTR_PACKAGED_RUN')) {
        gameDirectory.set(rootProject.file(System.getenv('IEDCTR_GAMEPLAY_DIR')))
        systemProperty 'iedctr.clientGameplay', 'false'
        systemProperty 'iedctr.clientGameplayNonce', System.getenv('IEDCTR_GAMEPLAY_NONCE')
        systemProperty 'iedctr.clientGameplayDirectory', System.getenv('IEDCTR_GAMEPLAY_DIR')
        if (System.getenv('IEDCTR_PACKAGED_PRESENTATION') == 'v2') {
            systemProperty 'iedctr.factoryPlacerV2ReferenceNative', 'true'
        }
        systemProperty 'iedctr.expectedModJar', System.getenv('IEDCTR_EXPECTED_MOD_JAR')
        systemProperty 'iedctr.expectedModJarSha256', System.getenv('IEDCTR_EXPECTED_MOD_JAR_SHA256')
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
    env = dict(os.environ, IEDCTR_GAMEPLAY_DIR=str(game), IEDCTR_GAMEPLAY_NONCE=nonce,
               IEDCTR_EXECUTED_SOURCE_SHA=source_sha, IEDCTR_SCREEN_WIDTH=str(args.width),
               IEDCTR_SCREEN_HEIGHT=str(args.height), IEDCTR_GUI_SCALE=str(args.gui_scale),
               IEDCTR_PACKAGED_RUN=run_name, IEDCTR_PACKAGED_PRESENTATION=args.presentation,
               LIBGL_ALWAYS_SOFTWARE="1", ALSOFT_DRIVERS="null")
    base_gradle = ["bash", str(project / "gradlew"), "--no-daemon", "--stacktrace", "-Pinclude_factory_placer_native_validation=true"]
    if args.runtime_jar is not None:
        supplied = args.runtime_jar.resolve()
        if not supplied.is_file() or supplied.suffix != '.jar':
            parser.error('Supplied normal JAR does not exist')
        base_gradle.append('-Pfactory_placer_runtime_jar=' + str(supplied))
    gradle = base_gradle + ["--init-script", str(init)]
    # The marker is created inside this new xvfb-run session, never against a user's DISPLAY.
    display_guard = evidence / 'owned_display.py'
    display_guard.write_text('''import os, pathlib, re, sys
display = os.environ.get('DISPLAY', '')
assert re.fullmatch(r':\\d+(\\.\\d+)?', display), 'Expected isolated local Xvfb display'
game = pathlib.Path(os.environ['IEDCTR_GAMEPLAY_DIR']).resolve()
nonce = os.environ['IEDCTR_GAMEPLAY_NONCE']
assert re.fullmatch(r'[a-f0-9]{32}', nonce)
assert (game / '.iedctr-client-gameplay-nonce').read_text() == nonce
marker = game / '.iedctr-placer-xvfb'
assert not marker.exists()
marker.write_text(nonce + '\\n' + display)
os.execvpe(sys.argv[1], sys.argv[1:], os.environ)
''', encoding='utf-8')
    print(f"Factory Placer V2 isolated native evidence: {evidence} ({args.width}x{args.height}, GUI scale {args.gui_scale}, {args.language})", flush=True)
    try:
        code, expired = run_bounded(base_gradle + ['verifyFactoryPlacerPackagedRuntime'], project, env,
                                    evidence / 'package.log', args.prepare_timeout)
        require(not expired and code == 0, 'Exact-source packaged runtime preparation failed')
        classpath_path = project / 'build/reports/factory-placer-packaged-runtime.json'
        classpath_report = json.loads(classpath_path.read_text())
        jar = Path(classpath_report['jar_path'])
        require(jar.is_file() and jar.suffix == '.jar' and not jar.is_symlink(), 'Missing packaged runtime JAR')
        require(args.runtime_jar is None or jar.resolve() == args.runtime_jar.resolve(), 'Runtime did not select shared JAR')
        jar_sha = hashlib.sha256(jar.read_bytes()).hexdigest()
        require(jar_sha == classpath_report['jar_sha256'], 'Packaged runtime report SHA differs')
        (evidence / 'packaged-runtime-classpath.json').write_text(json.dumps(classpath_report, indent=2) + '\n')
        (evidence / 'runtime-jar-sha256.txt').write_text(jar_sha + '\n')
        env['IEDCTR_EXPECTED_MOD_JAR'] = str(jar.resolve())
        env['IEDCTR_EXPECTED_MOD_JAR_SHA256'] = jar_sha
        code, expired = run_bounded(gradle + ['prepare' + task_suffix + 'Run'], project, env,
                                    evidence / "prepare.log", args.prepare_timeout)
        if expired or code != 0:
            raise SmokeFailure(f"Factory Placer V2 client preparation failed (exit={code}, timeout={expired})")
        log = evidence / "client.log"
        code, expired = run_bounded(["xvfb-run", "-a", "-s", f"-screen 0 {args.width}x{args.height}x24",
                                    sys.executable, str(display_guard)]
                                    + gradle + ['run' + task_suffix], project, env, log, args.timeout)
        result_name = 'client-factory-placer-v2-reference-result.json' if args.presentation == 'v2' else 'client-factory-placer-packaged-default-result.json'
        proof = json.loads((game / result_name).read_text())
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
        require(hashlib.sha256(jar.read_bytes()).hexdigest() == jar_sha, 'Runtime JAR changed during execution')
        from factory_placer_delivery_evidence import validate_delivery_proof, validate_default_proof
        if args.presentation == 'v2':
            validate_delivery_proof(proof, nonce, source_sha, game, logs, code, expired,
                                    args.width, args.height, args.language, args.gui_scale, project, jar, classpath_report)
        else:
            validate_default_proof(proof, nonce, source_sha, game, logs, code, expired,
                                   args.width, args.height, args.language, jar, classpath_report)
        # The default profile does not take the 9 press captures, but must prove
        # the exact same active R1 code and resources as the full qualification.
        validate_mechanical_packaged_runtime(proof.get('packaged_runtime'), jar)
        print('PASS exact-JAR Factory Placer ' + args.presentation + ' qualification. No release or owner visual acceptance is claimed.')
        return 0
    except (SmokeFailure, OSError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
